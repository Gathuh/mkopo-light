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
import com.tezzar.mkopo.light.loan.application.request.ApprovalRequest;
import com.tezzar.mkopo.light.loan.application.request.CancellationRequest;
import com.tezzar.mkopo.light.loan.application.request.RejectionRequest;
import com.tezzar.mkopo.light.loan.application.request.SubmitLoanApplicationRequest;
import com.tezzar.mkopo.light.loan.application.response.LoanApplicationResponse;
import com.tezzar.mkopo.light.loan.pricing.ProductTenurePricingService;
import com.tezzar.mkopo.light.loan.pricing.request.ProductTenurePricingRequest;
import com.tezzar.mkopo.light.loan.pricing.response.EffectiveLoanTermsResponse;
import com.tezzar.mkopo.light.loan.pricing.response.PricingInstallmentResponse;
import com.tezzar.mkopo.light.loan.pricing.response.ResolvedFeeResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LoanApplicationServiceImpl implements LoanApplicationService {

    private final LoanApplicationRepository loanApplicationRepository;
    private final ProductTenurePricingService pricingService;
    private final LoanLimitService loanLimitService;
    private final CustomerProfileClient customerProfileClient;
    private final UserClient userClient;

    @Override
    @Transactional
    public LoanApplicationResponse submit(SubmitLoanApplicationRequest request) {
        CustomerProfileClientResponse profile = getVerifiedCustomerProfile(request.customerId());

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

        loanLimitService.reserveExposure(request.customerId(), terms.requestedPrincipal());

        LoanApplication application = LoanApplication.builder()
                .applicationNumber(generateApplicationNumber())
                .customerId(request.customerId())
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

        return LoanApplicationResponse.fromEntity(loanApplicationRepository.save(application));
    }

    @Override
    @Transactional(readOnly = true)
    public LoanApplicationResponse findById(String id) {
        return LoanApplicationResponse.fromEntity(getApplicationOrThrow(id));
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
    public LoanApplicationResponse approve(String id, ApprovalRequest request) {
        validateLoanOfficerOrAdmin(request.approvedByUserId());

        LoanApplication application = getApplicationOrThrow(id);
        requireStatus(application, LoanApplicationStatus.SUBMITTED, LoanApplicationStatus.UNDER_REVIEW);

        application.setStatus(LoanApplicationStatus.APPROVED);
        application.setApprovedByUserId(request.approvedByUserId());
        application.setApprovedAt(LocalDateTime.now());

        return LoanApplicationResponse.fromEntity(loanApplicationRepository.save(application));
    }

    @Override
    @Transactional
    public LoanApplicationResponse reject(String id, RejectionRequest request) {
        validateLoanOfficerOrAdmin(request.rejectedByUserId());

        LoanApplication application = getApplicationOrThrow(id);
        requireStatus(application, LoanApplicationStatus.SUBMITTED, LoanApplicationStatus.UNDER_REVIEW);

        application.setStatus(LoanApplicationStatus.REJECTED);
        application.setRejectedByUserId(request.rejectedByUserId());
        application.setRejectedAt(LocalDateTime.now());
        application.setRejectionReason(request.rejectionReason());
        loanLimitService.releaseReservedExposure(
                application.getCustomerId(),
                application.getReservedAmount());

        return LoanApplicationResponse.fromEntity(loanApplicationRepository.save(application));
    }

    @Override
    @Transactional
    public LoanApplicationResponse cancel(String id, CancellationRequest request) {
        LoanApplication application = getApplicationOrThrow(id);
        validateCancellationActor(request.cancelledByUserId(), application.getCustomerId());
        requireStatus(
                application,
                LoanApplicationStatus.SUBMITTED,
                LoanApplicationStatus.UNDER_REVIEW,
                LoanApplicationStatus.APPROVED);

        application.setStatus(LoanApplicationStatus.CANCELLED);
        application.setCancelledByUserId(request.cancelledByUserId());
        application.setCancelledAt(LocalDateTime.now());
        application.setCancellationReason(request.cancellationReason());
        loanLimitService.releaseReservedExposure(
                application.getCustomerId(),
                application.getReservedAmount());

        return LoanApplicationResponse.fromEntity(loanApplicationRepository.save(application));
    }

    private CustomerProfileClientResponse getVerifiedCustomerProfile(String customerId) {
        ClientApiResponse<CustomerProfileClientResponse> response = customerProfileClient
                .getProfile(customerId);

        if (response == null || response.result() == null) {
            throw new ResourceNotFoundException("Customer profile", customerId);
        }

        if (!"VERIFIED".equals(response.result().kycStatus())) {
            throw new BusinessValidationException("Customer KYC must be VERIFIED before applying for a loan");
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

    private void validateCancellationActor(String userId, String customerId) {
        UserResponse user = getActiveUser(userId);
        boolean customerCancellingOwnApplication = user.role() == UserRole.CUSTOMER
                && customerId.equals(user.id());
        boolean staffCancellingApplication = user.role() == UserRole.LOAN_OFFICER
                || user.role() == UserRole.ADMIN;

        if (!customerCancellingOwnApplication && !staffCancellingApplication) {
            throw new BusinessValidationException(
                    "Only the customer, a loan officer, or an administrator can cancel an application");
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

    private String generateApplicationNumber() {
        return "APP-" + UUID.randomUUID().toString()
                .replace("-", "")
                .substring(0, 12)
                .toUpperCase();
    }
}
