package com.tezzar.mkopo.light.loan.application;

import com.tezzar.mkopo.light.client.CustomerProfileClient;
import com.tezzar.mkopo.light.client.UserClient;
import com.tezzar.mkopo.light.client.dto.ClientApiResponse;
import com.tezzar.mkopo.light.client.dto.CustomerProfileClientResponse;
import com.tezzar.mkopo.light.client.dto.UserResponse;
import com.tezzar.mkopo.light.client.dto.UserRole;
import com.tezzar.mkopo.light.client.dto.UserStatus;
import com.tezzar.mkopo.light.exception.BusinessValidationException;
import com.tezzar.mkopo.light.exception.ResourceNotFoundException;
import com.tezzar.mkopo.light.limit.LoanLimitService;
import com.tezzar.mkopo.light.loan.account.DisbursementService;
import com.tezzar.mkopo.light.loan.account.LoanAccount;
import com.tezzar.mkopo.light.loan.application.request.CancellationRequest;
import com.tezzar.mkopo.light.loan.application.request.RejectionRequest;
import com.tezzar.mkopo.light.loan.application.request.SubmitLoanApplicationRequest;
import com.tezzar.mkopo.light.loan.application.response.LoanApplicationPageResponse;
import com.tezzar.mkopo.light.loan.application.response.LoanApplicationResponse;
import com.tezzar.mkopo.light.loan.pricing.ProductTenurePricingService;
import com.tezzar.mkopo.light.loan.pricing.request.ProductTenurePricingRequest;
import com.tezzar.mkopo.light.loan.pricing.response.EffectiveLoanTermsResponse;
import com.tezzar.mkopo.light.loan.pricing.response.PricingInstallmentResponse;
import com.tezzar.mkopo.light.loan.pricing.response.ResolvedFeeResponse;
import com.tezzar.mkopo.light.outbox.LifecycleOutboxWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LoanApplicationServiceImpl implements LoanApplicationService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "applicationNumber",
            "status",
            "submittedAt",
            "approvedAt",
            "disbursedAt",
            "customerId",
            "requestedPrincipal",
            "totalRepayable",
            "maturityDate"
    );

    private final LoanApplicationRepository loanApplicationRepository;
    private final ProductTenurePricingService pricingService;
    private final LoanLimitService loanLimitService;
    private final DisbursementService disbursementService;
    private final CustomerProfileClient customerProfileClient;
    private final UserClient userClient;
    private final LifecycleOutboxWriter outboxWriter;

    @Override
    @Transactional
    public LoanApplicationResponse submit(SubmitLoanApplicationRequest request, String customerUserId) {
        CustomerProfileClientResponse profile = getVerifiedCustomerProfileByUserId(customerUserId);
        String customerId = profile.id();

        LocalDate pricingDate = LocalDate.now();
        EffectiveLoanTermsResponse terms = pricingService.resolve(
                new ProductTenurePricingRequest(
                        request.productId(),
                        request.tenureId(),
                        request.requestedPrincipal(),
                        pricingDate,
                        request.billingType(),
                        request.consolidatedDueDay()
                ));

        loanLimitService.reserveExposure(customerId, terms.requestedPrincipal());

        LoanApplication application = LoanApplication.builder()
                .applicationNumber(generateApplicationNumber())
                .customerId(customerId)
                .customerNumber(profile.customerNumber())
                .customerKycStatus(profile.kycStatus())
                .customerSegment(profile.customerSegment())
                .customerRiskGrade(profile.riskGrade())
                .productId(terms.productId())
                .productName(terms.productName())
                .tenureId(terms.tenureId())
                .requestedPrincipal(terms.requestedPrincipal())
                .reservedAmount(terms.requestedPrincipal())
                .effectiveMinimumAmount(terms.effectiveMinimumAmount())
                .effectiveMaximumAmount(terms.effectiveMaximumAmount())
                .billingType(terms.billingType())
                .consolidatedDueDay(terms.consolidatedDueDay())
                .capitalized(terms.capitalized())
                .upfrontFeeTotal(terms.upfrontFeeTotal())
                .capitalizedFeeTotal(terms.capitalizedFeeTotal())
                .deferredFeeTotal(terms.deferredFeeTotal())
                .netDisbursement(terms.netDisbursement())
                .totalRepayable(terms.totalRepayable())
                .repaymentStructure(terms.repaymentStructure())
                .pricingDate(pricingDate)
                .contractualMaturityDate(terms.contractualMaturityDate())
                .maturityDate(terms.maturityDate())
                .status(LoanApplicationStatus.SUBMITTED)
                .submittedAt(LocalDateTime.now())
                .build();

        snapshotTerms(application, terms);

        LoanApplication savedApplication = loanApplicationRepository.save(application);
        outboxWriter.enqueue(
                "loan.application.submitted",
                "LOAN_APPLICATION",
                savedApplication.getId(),
                savedApplication.getId(),
                null,
                Map.of(
                        "applicationId", savedApplication.getId(),
                        "customerId", savedApplication.getCustomerId(),
                        "productId", savedApplication.getProductId(),
                        "productName", savedApplication.getProductName(),
                        "requestedPrincipal", savedApplication.getRequestedPrincipal().toPlainString(),
                        "netDisbursement", savedApplication.getNetDisbursement().toPlainString(),
                        "totalRepayable", savedApplication.getTotalRepayable().toPlainString(),
                        "maturityDate", savedApplication.getMaturityDate().toString(),
                        "fromStatus", "DRAFT",
                        "toStatus", savedApplication.getStatus().name()),
                savedApplication.getId() + ":submitted");
        return LoanApplicationResponse.fromEntity(savedApplication);
    }

    @Override
    @Transactional(readOnly = true)
    public LoanApplicationResponse findById(String id) {
        return LoanApplicationResponse.fromEntity(getApplicationOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public LoanApplicationPageResponse findAll(
            int pageNumber,
            int size,
            String sort,
            String direction) {

        if (!ALLOWED_SORT_FIELDS.contains(sort)) {
            throw new BusinessValidationException(
                    "Unsupported sort field: " + sort);
        }

        Sort.Direction sortDirection;
        try {
            sortDirection = Sort.Direction.fromString(direction);
        } catch (IllegalArgumentException exception) {
            throw new BusinessValidationException(
                    "Direction must be ASC or DESC");
        }

        Page<LoanApplication> page = loanApplicationRepository.findAll(
                PageRequest.of(pageNumber, size, Sort.by(sortDirection, sort)));

        return LoanApplicationPageResponse.fromPage(
                page,
                sort,
                sortDirection.name());
    }

    @Override
    @Transactional(readOnly = true)
    public List<LoanApplicationResponse> findByCustomerId(String customerId) {
        return loanApplicationRepository.findByCustomerIdOrderBySubmittedAtDesc(customerId).stream()
                .map(LoanApplicationResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional
    public LoanApplicationResponse approve(String id, String approvedByUserId) {
        LoanApplication application = getApplicationForUpdateOrThrow(id);
        LoanApplicationStatus statusBeforeApproval = application.getStatus();

        if (application.getStatus() == LoanApplicationStatus.DISBURSED) {
            if (!approvedByUserId.equals(application.getApprovedByUserId())) {
                throw new BusinessValidationException(
                        "Application has already been disbursed by a different approver");
            }
            return LoanApplicationResponse.fromEntity(application);
        }

        if (application.getStatus() == LoanApplicationStatus.APPROVED) {
            if (!approvedByUserId.equals(application.getApprovedByUserId())) {
                throw new BusinessValidationException(
                        "Application was already approved by a different user");
            }
        } else {
            requireStatus(application, LoanApplicationStatus.SUBMITTED, LoanApplicationStatus.UNDER_REVIEW);
            application.setStatus(LoanApplicationStatus.APPROVED);
            application.setApprovedByUserId(approvedByUserId);
            application.setApprovedAt(LocalDateTime.now());
        }

        LoanAccount account = disbursementService.disburseApprovedApplication(application);
        application.setLoanAccountId(account.getId());
        application.setDisbursedAt(account.getDisbursedAt());
        application.setStatus(LoanApplicationStatus.DISBURSED);

        LoanApplication savedApplication = loanApplicationRepository.save(application);
        outboxWriter.enqueue(
                "loan.application.approved",
                "LOAN_APPLICATION",
                savedApplication.getId(),
                savedApplication.getId(),
                savedApplication.getApprovedByUserId(),
                Map.of(
                        "applicationId", savedApplication.getId(),
                        "applicationNumber", savedApplication.getApplicationNumber(),
                        "customerId", savedApplication.getCustomerId(),
                        "productId", savedApplication.getProductId(),
                        "productName", savedApplication.getProductName(),
                        "fromStatus", statusBeforeApproval.name(),
                        "toStatus", "APPROVED",
                        "approvedAt", savedApplication.getApprovedAt().toString(),
                        "netDisbursement", savedApplication.getNetDisbursement().toPlainString(),
                        "totalRepayable", savedApplication.getTotalRepayable().toPlainString()),
                savedApplication.getId() + ":approved");
        outboxWriter.enqueue(
                "loan.disbursed",
                "LOAN_ACCOUNT",
                account.getId(),
                savedApplication.getId(),
                savedApplication.getApprovedByUserId(),
                Map.of(
                        "applicationId", savedApplication.getId(),
                        "loanAccountId", account.getId(),
                        "accountNumber", account.getAccountNumber(),
                        "customerId", account.getCustomerId(),
                        "productId", account.getProductId(),
                        "productName", account.getProductName(),
                        "principalAmount", account.getPrincipalAmount().toPlainString(),
                        "netDisbursement", account.getNetDisbursement().toPlainString(),
                        "totalRepayable", account.getTotalRepayable().toPlainString(),
                        "disbursedAt", account.getDisbursedAt().toString()),
                savedApplication.getId() + ":disbursed");
        return LoanApplicationResponse.fromEntity(savedApplication);
    }

    @Override
    @Transactional
    public LoanApplicationResponse reject(String id, RejectionRequest request, String rejectedByUserId) {
        LoanApplication application = getApplicationForUpdateOrThrow(id);
        requireStatus(application, LoanApplicationStatus.SUBMITTED, LoanApplicationStatus.UNDER_REVIEW);

        application.setStatus(LoanApplicationStatus.REJECTED);
        application.setRejectedByUserId(rejectedByUserId);
        application.setRejectedAt(LocalDateTime.now());
        application.setRejectionReason(request.rejectionReason());
        loanLimitService.releaseReservedExposure(
                application.getCustomerId(),
                application.getReservedAmount());

        LoanApplication savedApplication = loanApplicationRepository.save(application);
        outboxWriter.enqueue(
                "loan.application.rejected",
                "LOAN_APPLICATION",
                savedApplication.getId(),
                savedApplication.getId(),
                savedApplication.getRejectedByUserId(),
                Map.of(
                        "applicationId", savedApplication.getId(),
                        "customerId", savedApplication.getCustomerId(),
                        "productId", savedApplication.getProductId(),
                        "productName", savedApplication.getProductName(),
                        "toStatus", savedApplication.getStatus().name(),
                        "rejectionReason", savedApplication.getRejectionReason()),
                savedApplication.getId() + ":rejected");
        return LoanApplicationResponse.fromEntity(savedApplication);
    }

    @Override
    @Transactional
    public LoanApplicationResponse cancel(String id, CancellationRequest request, String cancelledByUserId, boolean staffActor) {
        LoanApplication application = getApplicationForUpdateOrThrow(id);
        validateCancellationActor(cancelledByUserId, application.getCustomerId(), staffActor);
        requireStatus(
                application,
                LoanApplicationStatus.SUBMITTED,
                LoanApplicationStatus.UNDER_REVIEW);

        application.setStatus(LoanApplicationStatus.CANCELLED);
        application.setCancelledByUserId(cancelledByUserId);
        application.setCancelledAt(LocalDateTime.now());
        application.setCancellationReason(request.cancellationReason());
        loanLimitService.releaseReservedExposure(
                application.getCustomerId(),
                application.getReservedAmount());

        LoanApplication savedApplication = loanApplicationRepository.save(application);
        outboxWriter.enqueue(
                "loan.application.cancelled",
                "LOAN_APPLICATION",
                savedApplication.getId(),
                savedApplication.getId(),
                savedApplication.getCancelledByUserId(),
                Map.of(
                        "applicationId", savedApplication.getId(),
                        "customerId", savedApplication.getCustomerId(),
                        "productId", savedApplication.getProductId(),
                        "productName", savedApplication.getProductName(),
                        "toStatus", savedApplication.getStatus().name(),
                        "cancellationReason", savedApplication.getCancellationReason()),
                savedApplication.getId() + ":cancelled");
        return LoanApplicationResponse.fromEntity(savedApplication);
    }

    private CustomerProfileClientResponse getVerifiedCustomerProfileByUserId(String userId) {
        ClientApiResponse<CustomerProfileClientResponse> response = customerProfileClient.getProfileByUserId(userId);
        if (response == null || response.result() == null) {
            throw new ResourceNotFoundException("Customer profile for user", userId);
        }
        CustomerProfileClientResponse profile = response.result();
        if (!"VERIFIED".equals(profile.kycStatus())) {
            throw new BusinessValidationException("Customer KYC must be VERIFIED before applying for a loan");
        }
        return profile;
    }

    private CustomerProfileClientResponse getVerifiedCustomerProfile(String customerId) {
        CustomerProfileClientResponse profile = getCustomerProfile(customerId);

        if (!"VERIFIED".equals(profile.kycStatus())) {
            throw new BusinessValidationException("Customer KYC must be VERIFIED before applying for a loan");
        }

        return profile;
    }

    private CustomerProfileClientResponse getCustomerProfile(String customerId) {
        ClientApiResponse<CustomerProfileClientResponse> response = customerProfileClient
                .getProfile(customerId);

        if (response == null || response.result() == null) {
            throw new ResourceNotFoundException("Customer profile", customerId);
        }
        return response.result();
    }

    private void validateLoanOfficerOrAdmin(String userId) {
        UserResponse user = getActiveUser(userId);
        if (user.role() != UserRole.LOAN_OFFICER && user.role() != UserRole.ADMIN) {
            throw new BusinessValidationException(
                    "User must have LOAN_OFFICER or ADMIN role for this action");
        }
    }

    private void validateCancellationActor(String userId, String customerId, boolean staffActor) {
        CustomerProfileClientResponse profile = getCustomerProfile(customerId);
        if (!staffActor && !profile.userId().equals(userId)) {
            throw new BusinessValidationException("A customer can cancel only their own application");
        }
    }

    private UserResponse getActiveUser(String userId) {
        ClientApiResponse<UserResponse> response = userClient.getUserById(userId);
        if (response == null || response.result() == null) {
            throw new ResourceNotFoundException("User", userId);
        }
        if (response.result().status() != UserStatus.ACTIVE) {
            throw new BusinessValidationException("User account must be ACTIVE");
        }
        return response.result();
    }

    private void requireStatus(LoanApplication application, LoanApplicationStatus... allowedStatuses) {
        for (LoanApplicationStatus allowedStatus : allowedStatuses) {
            if (application.getStatus() == allowedStatus) {
                return;
            }
        }
        throw new BusinessValidationException(
                "Application in state " + application.getStatus()
                        + " cannot perform this operation");
    }

    private void snapshotTerms(LoanApplication application, EffectiveLoanTermsResponse terms) {
        for (ResolvedFeeResponse fee : terms.resolvedFees()) {
            application.getFeeSnapshots().add(LoanApplicationFeeSnapshot.builder()
                    .application(application)
                    .feeId(fee.feeId())
                    .feeType(fee.feeType())
                    .calculationType(fee.calculationType())
                    .timing(fee.timing())
                    .configuredValue(fee.configuredValue())
                    .calculatedAmount(fee.calculatedAmount())
                    .triggerDays(fee.triggerDays())
                    .recurrence(fee.recurrence())
                    .capitalized(fee.capitalized())
                    .contingent(fee.contingent())
                    .includedInTotalRepayable(fee.includedInTotalRepayable())
                    .source(fee.source())
                    .resolutionMode(fee.resolutionMode())
                    .build());
        }

        for (PricingInstallmentResponse installment : terms.installments()) {
            application.getInstallmentSnapshots().add(LoanApplicationInstallmentSnapshot.builder()
                    .application(application)
                    .installmentNumber(installment.installmentNumber())
                    .contractualDueDate(installment.contractualDueDate())
                    .dueDate(installment.dueDate())
                    .principalDue(installment.principalDue())
                    .feeDue(installment.feeDue())
                    .totalDue(installment.totalDue())
                    .build());
        }
    }

    private LoanApplication getApplicationOrThrow(String id) {
        return loanApplicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Loan application", id));
    }

    private LoanApplication getApplicationForUpdateOrThrow(String id) {
        return loanApplicationRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Loan application", id));
    }

    private String generateApplicationNumber() {
        return "APP-" + UUID.randomUUID().toString()
                .replace("-", "")
                .substring(0, 12)
                .toUpperCase();
    }
}
