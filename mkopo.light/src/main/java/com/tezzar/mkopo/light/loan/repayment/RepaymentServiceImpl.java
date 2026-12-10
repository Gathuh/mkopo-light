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
import com.tezzar.mkopo.light.loan.account.AccountChargeStatus;
import com.tezzar.mkopo.light.loan.account.InstallmentStatus;
import com.tezzar.mkopo.light.loan.account.LoanAccount;
import com.tezzar.mkopo.light.loan.account.LoanAccountCharge;
import com.tezzar.mkopo.light.loan.account.LoanAccountChargeRepository;
import com.tezzar.mkopo.light.loan.account.LoanAccountInstallment;
import com.tezzar.mkopo.light.loan.account.LoanAccountRepository;
import com.tezzar.mkopo.light.loan.account.LoanAccountStatus;
import com.tezzar.mkopo.light.loan.repayment.enums.RepaymentAllocationType;
import com.tezzar.mkopo.light.loan.repayment.enums.RepaymentChannel;
import com.tezzar.mkopo.light.loan.repayment.enums.RepaymentStatus;
import com.tezzar.mkopo.light.loan.repayment.request.PostRepaymentRequest;
import com.tezzar.mkopo.light.loan.repayment.response.RepaymentResponse;
import com.tezzar.mkopo.light.outbox.LifecycleOutboxWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RepaymentServiceImpl implements RepaymentService {

    private static final int SCALE = 4;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_UP;
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(SCALE, ROUNDING);

    private final RepaymentRepository repaymentRepository;
    private final LoanAccountRepository loanAccountRepository;
    private final LoanAccountChargeRepository loanAccountChargeRepository;
    private final LoanLimitService loanLimitService;
    private final UserClient userClient;
    private final Clock clock;
    private final LifecycleOutboxWriter outboxWriter;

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

        LoanAccountStatus accountStatusBefore = account.getStatus();
        BigDecimal balanceBeforePayment = account.getOutstandingBalance();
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

        LocalDate businessDate = LocalDate.now(clock);
        ChargeAllocationTotals chargeTotals = allocateToCharges(account, repayment, paymentAmount, request.paidAt());
        InstallmentAllocationTotals installmentTotals = allocateToInstallments(
                account,
                repayment,
                chargeTotals.remainingAmount(),
                request.paidAt(),
                businessDate);

        if (installmentTotals.unallocatedAmount().compareTo(ZERO) != 0) {
            throw new BusinessValidationException(
                    "Payment could not be fully allocated to the account balance");
        }

        account.setOutstandingBalance(money(
                account.getOutstandingBalance().subtract(paymentAmount)));
        account.setTotalRepaid(money(account.getTotalRepaid().add(paymentAmount)));

        if (account.getOutstandingBalance().compareTo(ZERO) == 0) {
            account.setStatus(LoanAccountStatus.CLOSED);
        } else if (hasOverdueInstallment(account, businessDate)) {
            account.setStatus(LoanAccountStatus.OVERDUE);
        } else {
            account.setStatus(LoanAccountStatus.ACTIVE);
        }

        if (installmentTotals.principalApplied().compareTo(ZERO) > 0) {
            loanLimitService.reduceUtilizedExposure(
                    account.getCustomerId(), installmentTotals.principalApplied());
        }

        repayment.setChargeAmountApplied(chargeTotals.chargeApplied());
        repayment.setFeeAmountApplied(installmentTotals.feeApplied());
        repayment.setPrincipalAmountApplied(installmentTotals.principalApplied());
        repayment.setBalanceAfterPayment(account.getOutstandingBalance());
        repayment.setAccountStatusAfterPayment(account.getStatus());

        loanAccountRepository.save(account);
        Repayment savedRepayment = repaymentRepository.save(repayment);
        outboxWriter.enqueue(
                "loan.repayment.posted",
                "REPAYMENT",
                savedRepayment.getId(),
                account.getApplicationId(),
                request.receivedByUserId(),
                Map.ofEntries(
                        Map.entry("repaymentId", savedRepayment.getId()),
                        Map.entry("loanAccountId", account.getId()),
                        Map.entry("customerId", account.getCustomerId()),
                        Map.entry("productId", account.getProductId()),
                        Map.entry("productName", account.getProductName()),
                        Map.entry("amount", savedRepayment.getAmount().toPlainString()),
                        Map.entry("channel", savedRepayment.getChannel().name()),
                        Map.entry("provider", savedRepayment.getProvider().name()),
                        Map.entry("providerReference", savedRepayment.getProviderReference()),
                        Map.entry("paidAt", savedRepayment.getPaidAt().toString()),
                        Map.entry("chargeAmountApplied", savedRepayment.getChargeAmountApplied().toPlainString()),
                        Map.entry("feeAmountApplied", savedRepayment.getFeeAmountApplied().toPlainString()),
                        Map.entry("principalAmountApplied", savedRepayment.getPrincipalAmountApplied().toPlainString()),
                        Map.entry("balanceBeforePayment", balanceBeforePayment.toPlainString()),
                        Map.entry("balanceAfterPayment", account.getOutstandingBalance().toPlainString()),
                        Map.entry("accountStatusAfter", account.getStatus().name())),
                savedRepayment.getId() + ":posted");
        if (account.getStatus() == LoanAccountStatus.CLOSED) {
            outboxWriter.enqueue(
                    "loan.account.closed",
                    "LOAN_ACCOUNT",
                    account.getId(),
                    account.getApplicationId(),
                    request.receivedByUserId(),
                    Map.of("loanAccountId", account.getId(), "customerId", account.getCustomerId(),
                            "productId", account.getProductId(), "productName", account.getProductName(),
                            "fromStatus", accountStatusBefore.name(), "toStatus", "CLOSED",
                            "outstandingBalance", account.getOutstandingBalance().toPlainString(),
                            "repaymentId", savedRepayment.getId()),
                    savedRepayment.getId() + ":closed");
        } else if (accountStatusBefore != account.getStatus()) {
            outboxWriter.enqueue(
                    "loan.account.status-changed",
                    "LOAN_ACCOUNT",
                    account.getId(),
                    account.getApplicationId(),
                    request.receivedByUserId(),
                    Map.of("loanAccountId", account.getId(), "customerId", account.getCustomerId(),
                            "productId", account.getProductId(), "productName", account.getProductName(),
                            "fromStatus", accountStatusBefore.name(), "toStatus", account.getStatus().name(),
                            "reason", "REPAYMENT", "repaymentId", savedRepayment.getId()),
                    savedRepayment.getId() + ":status:" + account.getStatus());
        }
        return RepaymentResponse.fromEntity(savedRepayment);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RepaymentResponse> findByLoanAccountId(String loanAccountId) {
        return repaymentRepository.findByLoanAccountIdOrderByPaidAtDesc(loanAccountId).stream()
                .map(RepaymentResponse::fromEntity)
                .toList();
    }

    private ChargeAllocationTotals allocateToCharges(
            LoanAccount account,
            Repayment repayment,
            BigDecimal paymentAmount,
            LocalDateTime paidAt) {

        BigDecimal remaining = paymentAmount;
        BigDecimal chargeApplied = ZERO;

        List<LoanAccountCharge> charges = loanAccountChargeRepository
                .findByLoanAccountIdAndStatusOrderByDueDateAscChargeDateAsc(
                        account.getId(), AccountChargeStatus.OUTSTANDING);

        for (LoanAccountCharge charge : charges) {
            if (remaining.compareTo(ZERO) <= 0) {
                break;
            }

            BigDecimal allocation = minimum(remaining, charge.getOutstandingAmount());
            if (allocation.compareTo(ZERO) <= 0) {
                continue;
            }

            charge.setPaidAmount(money(charge.getPaidAmount().add(allocation)));
            charge.setOutstandingAmount(money(charge.getOutstandingAmount().subtract(allocation)));
            if (charge.getOutstandingAmount().compareTo(ZERO) == 0) {
                charge.setStatus(AccountChargeStatus.PAID);
                charge.setPaidAt(paidAt);
            }

            remaining = money(remaining.subtract(allocation));
            chargeApplied = money(chargeApplied.add(allocation));
            repayment.getAllocations().add(RepaymentAllocation.builder()
                    .repayment(repayment)
                    .chargeId(charge.getId())
                    .allocationType(RepaymentAllocationType.CHARGE)
                    .amount(allocation)
                    .build());
        }

        return new ChargeAllocationTotals(chargeApplied, remaining);
    }

    private InstallmentAllocationTotals allocateToInstallments(
            LoanAccount account,
            Repayment repayment,
            BigDecimal paymentAmount,
            LocalDateTime paidAt,
            LocalDate businessDate) {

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

            updateInstallmentState(installment, paidAt, businessDate);
        }

        return new InstallmentAllocationTotals(feeApplied, principalApplied, remaining);
    }

    private void updateInstallmentState(
            LoanAccountInstallment installment,
            LocalDateTime paidAt,
            LocalDate businessDate) {

        BigDecimal totalPaid = money(
                installment.getFeePaid().add(installment.getPrincipalPaid()));
        BigDecimal outstanding = money(installment.getTotalDue().subtract(totalPaid));

        installment.setTotalPaid(totalPaid);
        installment.setOutstandingAmount(outstanding.compareTo(ZERO) < 0 ? ZERO : outstanding);
        installment.setLastPaymentAt(paidAt);

        if (installment.getOutstandingAmount().compareTo(ZERO) == 0) {
            installment.setStatus(InstallmentStatus.PAID);
            installment.setPaidAt(paidAt);
        } else if (installment.getDueDate().isBefore(businessDate)) {
            installment.setStatus(InstallmentStatus.OVERDUE);
        } else {
            installment.setStatus(InstallmentStatus.PARTIAL);
        }
    }

    private boolean hasOverdueInstallment(LoanAccount account, LocalDate businessDate) {
        return account.getInstallments().stream()
                .anyMatch(installment -> installment.getOutstandingAmount().compareTo(ZERO) > 0
                        && installment.getDueDate().isBefore(businessDate));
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

    private record ChargeAllocationTotals(
            BigDecimal chargeApplied,
            BigDecimal remainingAmount) {
    }

    private record InstallmentAllocationTotals(
            BigDecimal feeApplied,
            BigDecimal principalApplied,
            BigDecimal unallocatedAmount) {
    }
}
