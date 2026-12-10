package com.tezzar.mkopo.light.loan.repayment;

import com.tezzar.mkopo.light.client.UserClient;
import com.tezzar.mkopo.light.client.dto.ClientApiResponse;
import com.tezzar.mkopo.light.client.dto.UserResponse;
import com.tezzar.mkopo.light.client.dto.UserRole;
import com.tezzar.mkopo.light.client.dto.UserStatus;
import com.tezzar.mkopo.light.exception.BusinessValidationException;
import com.tezzar.mkopo.light.exception.DuplicateResourceException;
import com.tezzar.mkopo.light.exception.InvalidLoanStateException;
import com.tezzar.mkopo.light.exception.ResourceNotFoundException;
import com.tezzar.mkopo.light.limit.LoanLimitService;
import com.tezzar.mkopo.light.loan.account.InstallmentStatus;
import com.tezzar.mkopo.light.loan.account.LoanAccount;
import com.tezzar.mkopo.light.loan.account.LoanAccountInstallment;
import com.tezzar.mkopo.light.loan.account.LoanAccountRepository;
import com.tezzar.mkopo.light.loan.account.LoanAccountStatus;
import com.tezzar.mkopo.light.loan.repayment.enums.RepaymentAllocationType;
import com.tezzar.mkopo.light.loan.repayment.enums.RepaymentChannel;
import com.tezzar.mkopo.light.loan.repayment.enums.RepaymentStatus;
import com.tezzar.mkopo.light.loan.repayment.request.PostRepaymentRequest;
import com.tezzar.mkopo.light.loan.repayment.response.RepaymentResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RepaymentServiceImpl implements RepaymentService {

    private static final int SCALE = 4;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_UP;
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(SCALE, ROUNDING);

    private final RepaymentRepository repaymentRepository;
    private final LoanAccountRepository loanAccountRepository;
    private final LoanLimitService loanLimitService;
    private final UserClient userClient;

    @Override
    @Transactional
    public RepaymentResponse post(PostRepaymentRequest request) {
        validateChannelAndReceiver(request);

        if (repaymentRepository.existsByProviderReference(request.providerReference())) {
            throw new DuplicateResourceException(
                    "Repayment", "providerReference", request.providerReference());
        }

        LoanAccount account = loanAccountRepository.findByIdForUpdate(request.loanAccountId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Loan account", request.loanAccountId()));

        if (account.getStatus() != LoanAccountStatus.ACTIVE
                && account.getStatus() != LoanAccountStatus.OVERDUE) {
            throw new InvalidLoanStateException(
                    "Repayments are not allowed for account state: " + account.getStatus());
        }

        BigDecimal paymentAmount = money(request.amount());
        if (paymentAmount.compareTo(account.getOutstandingBalance()) > 0) {
            throw new BusinessValidationException(
                    "Payment amount exceeds outstanding balance " + account.getOutstandingBalance());
        }

        Repayment repayment = Repayment.builder()
                .loanAccountId(account.getId())
                .amount(paymentAmount)
                .channel(request.channel())
                .provider(request.provider())
                .providerReference(request.providerReference())
                .receivedByUserId(request.receivedByUserId())
                .paidAt(request.paidAt())
                .status(RepaymentStatus.POSTED)
                .build();

        AllocationTotals totals = allocateToInstallments(account, repayment, paymentAmount, request.paidAt());

        if (totals.unallocatedAmount().compareTo(ZERO) != 0) {
            throw new BusinessValidationException(
                    "Payment could not be fully allocated to the account schedule");
        }

        account.setOutstandingBalance(money(
                account.getOutstandingBalance().subtract(paymentAmount)));
        account.setTotalRepaid(money(account.getTotalRepaid().add(paymentAmount)));

        if (account.getOutstandingBalance().compareTo(ZERO) == 0) {
            account.setStatus(LoanAccountStatus.CLOSED);
        }

        if (totals.principalApplied().compareTo(ZERO) > 0) {
            loanLimitService.reduceUtilizedExposure(
                    account.getCustomerId(), totals.principalApplied());
        }

        repayment.setFeeAmountApplied(totals.feeApplied());
        repayment.setPrincipalAmountApplied(totals.principalApplied());
        repayment.setBalanceAfterPayment(account.getOutstandingBalance());
        repayment.setAccountStatusAfterPayment(account.getStatus());

        loanAccountRepository.save(account);
        Repayment savedRepayment = repaymentRepository.save(repayment);

        return RepaymentResponse.fromEntity(savedRepayment);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RepaymentResponse> findByLoanAccountId(String loanAccountId) {
        return repaymentRepository.findByLoanAccountIdOrderByPaidAtDesc(loanAccountId).stream()
                .map(RepaymentResponse::fromEntity)
                .toList();
    }

    private AllocationTotals allocateToInstallments(
            LoanAccount account,
            Repayment repayment,
            BigDecimal paymentAmount,
            LocalDateTime paidAt) {

        BigDecimal remaining = paymentAmount;
        BigDecimal feeApplied = ZERO;
        BigDecimal principalApplied = ZERO;

        List<LoanAccountInstallment> installments = new ArrayList<>(account.getInstallments());
        installments.sort(Comparator
                .comparing(LoanAccountInstallment::getDueDate)
                .thenComparing(LoanAccountInstallment::getInstallmentNumber));

        for (LoanAccountInstallment installment : installments) {
            if (remaining.compareTo(ZERO) <= 0) {
                break;
            }
            if (installment.getOutstandingAmount().compareTo(ZERO) <= 0) {
                continue;
            }

            BigDecimal feeRemaining = money(
                    installment.getFeeDue().subtract(installment.getFeePaid()));
            BigDecimal feeAllocation = minimum(remaining, feeRemaining);
            if (feeAllocation.compareTo(ZERO) > 0) {
                installment.setFeePaid(money(installment.getFeePaid().add(feeAllocation)));
                remaining = money(remaining.subtract(feeAllocation));
                feeApplied = money(feeApplied.add(feeAllocation));
                repayment.getAllocations().add(RepaymentAllocation.builder()
                        .repayment(repayment)
                        .installmentId(installment.getId())
                        .allocationType(RepaymentAllocationType.FEE)
                        .amount(feeAllocation)
                        .build());
            }

            BigDecimal principalRemaining = money(
                    installment.getPrincipalDue().subtract(installment.getPrincipalPaid()));
            BigDecimal principalAllocation = minimum(remaining, principalRemaining);
            if (principalAllocation.compareTo(ZERO) > 0) {
                installment.setPrincipalPaid(money(
                        installment.getPrincipalPaid().add(principalAllocation)));
                remaining = money(remaining.subtract(principalAllocation));
                principalApplied = money(principalApplied.add(principalAllocation));
                repayment.getAllocations().add(RepaymentAllocation.builder()
                        .repayment(repayment)
                        .installmentId(installment.getId())
                        .allocationType(RepaymentAllocationType.PRINCIPAL)
                        .amount(principalAllocation)
                        .build());
            }

            updateInstallmentState(installment, paidAt);
        }

        return new AllocationTotals(feeApplied, principalApplied, remaining);
    }

    private void updateInstallmentState(
            LoanAccountInstallment installment,
            LocalDateTime paidAt) {

        BigDecimal totalPaid = money(
                installment.getFeePaid().add(installment.getPrincipalPaid()));
        BigDecimal outstanding = money(installment.getTotalDue().subtract(totalPaid));

        installment.setTotalPaid(totalPaid);
        installment.setOutstandingAmount(outstanding.compareTo(ZERO) < 0 ? ZERO : outstanding);
        installment.setLastPaymentAt(paidAt);

        if (installment.getOutstandingAmount().compareTo(ZERO) == 0) {
            installment.setStatus(InstallmentStatus.PAID);
            installment.setPaidAt(paidAt);
        } else {
            installment.setStatus(InstallmentStatus.PARTIAL);
        }
    }

    private void validateChannelAndReceiver(PostRepaymentRequest request) {
        if (request.channel() == RepaymentChannel.MANUAL) {
            if (request.receivedByUserId() == null || request.receivedByUserId().isBlank()) {
                throw new BusinessValidationException(
                        "Manual repayment requires receivedByUserId");
            }
            validateActiveStaffUser(request.receivedByUserId());
        }

        if (request.channel() == RepaymentChannel.ONLINE
                && request.receivedByUserId() != null
                && !request.receivedByUserId().isBlank()) {
            throw new BusinessValidationException(
                    "Online repayment must not specify receivedByUserId");
        }
    }

    private void validateActiveStaffUser(String userId) {
        ClientApiResponse<UserResponse> response = userClient.getUserById(userId);
        if (response == null || response.result() == null) {
            throw new ResourceNotFoundException("User", userId);
        }

        UserResponse user = response.result();
        if (user.status() != UserStatus.ACTIVE) {
            throw new BusinessValidationException("Receiving user account must be ACTIVE");
        }
        if (user.role() != UserRole.LOAN_OFFICER && user.role() != UserRole.ADMIN) {
            throw new BusinessValidationException(
                    "Manual repayment must be received by LOAN_OFFICER or ADMIN");
        }
    }

    private BigDecimal minimum(BigDecimal first, BigDecimal second) {
        if (second.compareTo(ZERO) <= 0) {
            return ZERO;
        }
        return first.min(second).setScale(SCALE, ROUNDING);
    }

    private BigDecimal money(BigDecimal value) {
        return value.setScale(SCALE, ROUNDING);
    }

    private record AllocationTotals(
            BigDecimal feeApplied,
            BigDecimal principalApplied,
            BigDecimal unallocatedAmount) {
    }
}
