package com.tezzar.mkopo.light.loan.account;

import com.tezzar.mkopo.light.exception.ResourceNotFoundException;
import com.tezzar.mkopo.light.limit.LoanLimitService;
import com.tezzar.mkopo.light.loan.application.LoanApplication;
import com.tezzar.mkopo.light.loan.application.LoanApplicationFeeSnapshot;
import com.tezzar.mkopo.light.loan.application.LoanApplicationInstallmentSnapshot;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DisbursementServiceImpl implements DisbursementService {

    private final LoanAccountRepository loanAccountRepository;
    private final DisbursementRepository disbursementRepository;
    private final LoanLimitService loanLimitService;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public LoanAccount disburseApprovedApplication(LoanApplication application) {
        if (loanAccountRepository.existsByApplicationId(application.getId())) {
            return loanAccountRepository.findByApplicationId(application.getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Loan account for application", application.getId()));
        }

        LoanAccount account = LoanAccount.builder()
                .accountNumber(generateAccountNumber())
                .applicationId(application.getId())
                .customerId(application.getCustomerId())
                .customerNumber(application.getCustomerNumber())
                .productId(application.getProductId())
                .productName(application.getProductName())
                .tenureId(application.getTenureId())
                .principalAmount(application.getRequestedPrincipal())
                .netDisbursement(application.getNetDisbursement())
                .totalRepayable(application.getTotalRepayable())
                .outstandingBalance(application.getTotalRepayable())
                .totalRepaid(BigDecimal.ZERO)
                .billingType(application.getBillingType())
                .consolidatedDueDay(application.getConsolidatedDueDay())
                .repaymentStructure(application.getRepaymentStructure())
                .contractualMaturityDate(application.getContractualMaturityDate())
                .maturityDate(application.getMaturityDate())
                .status(LoanAccountStatus.ACTIVE)
                .disbursedAt(LocalDateTime.now())
                .disbursedByUserId(application.getApprovedByUserId())
                .build();

        for (LoanApplicationFeeSnapshot snapshot : application.getFeeSnapshots()) {
            account.getFeeSnapshots().add(LoanAccountFeeSnapshot.builder()
                    .loanAccount(account)
                    .sourceFeeId(snapshot.getFeeId())
                    .feeType(snapshot.getFeeType())
                    .calculationType(snapshot.getCalculationType())
                    .timing(snapshot.getTiming())
                    .configuredValue(snapshot.getConfiguredValue())
                    .calculatedAmount(snapshot.getCalculatedAmount())
                    .triggerDays(snapshot.getTriggerDays())
                    .recurrence(snapshot.getRecurrence())
                    .capitalized(snapshot.getCapitalized())
                    .contingent(snapshot.getContingent())
                    .includedInTotalRepayable(snapshot.getIncludedInTotalRepayable())
                    .source(snapshot.getSource())
                    .resolutionMode(snapshot.getResolutionMode())
                    .build());
        }

        for (LoanApplicationInstallmentSnapshot snapshot : application.getInstallmentSnapshots()) {
            account.getInstallments().add(LoanAccountInstallment.builder()
                    .loanAccount(account)
                    .installmentNumber(snapshot.getInstallmentNumber())
                    .contractualDueDate(snapshot.getContractualDueDate())
                    .dueDate(snapshot.getDueDate())
                    .principalDue(snapshot.getPrincipalDue())
                    .feeDue(snapshot.getFeeDue())
                    .totalDue(snapshot.getTotalDue())
                    .principalPaid(BigDecimal.ZERO)
                    .feePaid(BigDecimal.ZERO)
                    .totalPaid(BigDecimal.ZERO)
                    .outstandingAmount(snapshot.getTotalDue())
                    .status(InstallmentStatus.PENDING)
                    .build());
        }

        LoanAccount savedAccount = loanAccountRepository.save(account);

        Disbursement disbursement = Disbursement.builder()
                .applicationId(application.getId())
                .loanAccountId(savedAccount.getId())
                .amount(application.getNetDisbursement())
                .provider(DisbursementProvider.INTERNAL)
                .destinationReference(application.getCustomerNumber())
                .providerReference(generateProviderReference())
                .status(DisbursementStatus.SUCCESSFUL)
                .disbursedByUserId(application.getApprovedByUserId())
                .requestedAt(LocalDateTime.now())
                .completedAt(LocalDateTime.now())
                .build();
        disbursementRepository.save(disbursement);

        loanLimitService.convertReservedToUtilized(
                application.getCustomerId(),
                application.getReservedAmount());

        return savedAccount;
    }

    private String generateAccountNumber() {
        return "LON-" + UUID.randomUUID().toString()
                .replace("-", "")
                .substring(0, 12)
                .toUpperCase();
    }

    private String generateProviderReference() {
        return "INT-" + UUID.randomUUID().toString()
                .replace("-", "")
                .substring(0, 12)
                .toUpperCase();
    }
}
