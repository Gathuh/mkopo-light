package com.tezzar.mkopo.light.loan.servicing;

import com.tezzar.mkopo.light.exception.ResourceNotFoundException;
import com.tezzar.mkopo.light.fees.enums.FeeRecurrence;
import com.tezzar.mkopo.light.fees.enums.FeeType;
import com.tezzar.mkopo.light.loan.account.AccountChargeStatus;
import com.tezzar.mkopo.light.loan.account.AccountChargeType;
import com.tezzar.mkopo.light.loan.account.InstallmentStatus;
import com.tezzar.mkopo.light.loan.account.LoanAccount;
import com.tezzar.mkopo.light.loan.account.LoanAccountCharge;
import com.tezzar.mkopo.light.loan.account.LoanAccountChargeRepository;
import com.tezzar.mkopo.light.loan.account.LoanAccountFeeSnapshot;
import com.tezzar.mkopo.light.loan.account.LoanAccountInstallment;
import com.tezzar.mkopo.light.loan.account.LoanAccountRepository;
import com.tezzar.mkopo.light.loan.account.LoanAccountStatus;
import com.tezzar.mkopo.light.outbox.LifecycleOutboxWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AccountServicingServiceImpl implements AccountServicingService {

    private static final int SCALE = 4;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_UP;
    private static final int WRITE_OFF_DAYS = 90;

    private final LoanAccountRepository loanAccountRepository;
    private final LoanAccountChargeRepository loanAccountChargeRepository;
    private final LifecycleOutboxWriter outboxWriter;

    @Value("${loan.reminders.days-before-due:1}")
    private int reminderDaysBeforeDue;

    @Override
    @Transactional
    public void processAccount(String accountId, LocalDate asOfDate) {
        LoanAccount account = loanAccountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan account", accountId));

        if (account.getStatus() == LoanAccountStatus.CLOSED
                || account.getStatus() == LoanAccountStatus.WRITTEN_OFF
                || account.getStatus() == LoanAccountStatus.CANCELLED) {
            return;
        }

        LoanAccountStatus statusBeforeServicing = account.getStatus();
        LocalDate oldestOverdueDueDate = markOverdueInstallments(account, asOfDate);
        if (oldestOverdueDueDate != null) {
            account.setStatus(LoanAccountStatus.OVERDUE);
            if (statusBeforeServicing != LoanAccountStatus.OVERDUE) {
                outboxWriter.enqueue(
                        "loan.account.overdue",
                        "LOAN_ACCOUNT",
                        account.getId(),
                        account.getApplicationId(),
                        null,
                        Map.of("loanAccountId", account.getId(), "customerId", account.getCustomerId(),
                                "productId", account.getProductId(), "productName", account.getProductName(),
                                "fromStatus", statusBeforeServicing.name(), "toStatus", "OVERDUE",
                                "asOfDate", asOfDate.toString(), "oldestOverdueDueDate", oldestOverdueDueDate.toString(),
                                "outstandingBalance", account.getOutstandingBalance().toPlainString()),
                        account.getId() + ":overdue:" + oldestOverdueDueDate);
            }
        }

        if (oldestOverdueDueDate != null
                && !oldestOverdueDueDate.plusDays(WRITE_OFF_DAYS).isAfter(asOfDate)) {
            account.setStatus(LoanAccountStatus.WRITTEN_OFF);
            outboxWriter.enqueue(
                    "loan.account.written-off",
                    "LOAN_ACCOUNT",
                    account.getId(),
                    account.getApplicationId(),
                    null,
                    Map.of("loanAccountId", account.getId(), "customerId", account.getCustomerId(),
                            "productId", account.getProductId(), "productName", account.getProductName(),
                            "fromStatus", statusBeforeServicing.name(), "toStatus", "WRITTEN_OFF",
                            "asOfDate", asOfDate.toString(), "oldestOverdueDueDate", oldestOverdueDueDate.toString(),
                            "outstandingBalance", account.getOutstandingBalance().toPlainString()),
                    account.getId() + ":written-off:" + asOfDate);
            loanAccountRepository.save(account);
            return;
        }

        emitDueReminders(account, asOfDate);
        applyDailyCharges(account, asOfDate);
        applyLateCharges(account, asOfDate);

        loanAccountRepository.save(account);
    }

    private LocalDate markOverdueInstallments(LoanAccount account, LocalDate asOfDate) {
        LocalDate oldestOverdueDueDate = null;

        for (LoanAccountInstallment installment : account.getInstallments()) {
            if (installment.getOutstandingAmount().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            if (installment.getDueDate().isBefore(asOfDate)) {
                installment.setStatus(InstallmentStatus.OVERDUE);
                if (oldestOverdueDueDate == null
                        || installment.getDueDate().isBefore(oldestOverdueDueDate)) {
                    oldestOverdueDueDate = installment.getDueDate();
                }
            }
        }

        return oldestOverdueDueDate;
    }

    private void emitDueReminders(LoanAccount account, LocalDate asOfDate) {
        LocalDate reminderDate = asOfDate.plusDays(reminderDaysBeforeDue);
        for (LoanAccountInstallment installment : account.getInstallments()) {
            if (installment.getOutstandingAmount().compareTo(BigDecimal.ZERO) <= 0
                    || !installment.getDueDate().equals(reminderDate)) {
                continue;
            }
            outboxWriter.enqueue(
                    "loan.due-reminder",
                    "LOAN_ACCOUNT_INSTALLMENT",
                    installment.getId(),
                    account.getApplicationId(),
                    null,
                    Map.of("loanAccountId", account.getId(), "installmentId", installment.getId(),
                            "customerId", account.getCustomerId(), "productId", account.getProductId(),
                            "productName", account.getProductName(), "dueDate", installment.getDueDate().toString(),
                            "outstandingAmount", installment.getOutstandingAmount().toPlainString(),
                            "reminderDaysBeforeDue", reminderDaysBeforeDue),
                    account.getId() + ":due-reminder:" + installment.getId() + ":" + installment.getDueDate());
        }
    }

    private void applyDailyCharges(LoanAccount account, LocalDate asOfDate) {
        for (LoanAccountFeeSnapshot feeSnapshot : account.getFeeSnapshots()) {
            if (feeSnapshot.getFeeType() != FeeType.DAILY_FEE) {
                continue;
            }

            int triggerDays = triggerDays(feeSnapshot);
            LocalDate firstEligibleDate = account.getDisbursedAt().toLocalDate()
                    .plusDays(triggerDays);
            if (firstEligibleDate.isAfter(asOfDate)) {
                continue;
            }

            if (recurrence(feeSnapshot) == FeeRecurrence.ONCE) {
                createChargeIfAbsent(
                        account,
                        feeSnapshot,
                        AccountChargeType.DAILY_FEE,
                        null,
                        firstEligibleDate,
                        firstEligibleDate,
                        "DAILY:" + feeSnapshot.getId());
            } else {
                for (LocalDate chargeDate = firstEligibleDate;
                     !chargeDate.isAfter(asOfDate);
                     chargeDate = chargeDate.plusDays(1)) {
                    createChargeIfAbsent(
                            account,
                            feeSnapshot,
                            AccountChargeType.DAILY_FEE,
                            null,
                            chargeDate,
                            chargeDate,
                            "DAILY:" + feeSnapshot.getId() + ":" + chargeDate);
                }
            }
        }
    }

    private void applyLateCharges(LoanAccount account, LocalDate asOfDate) {
        for (LoanAccountFeeSnapshot feeSnapshot : account.getFeeSnapshots()) {
            if (feeSnapshot.getFeeType() != FeeType.LATE_FEE) {
                continue;
            }

            int triggerDays = triggerDays(feeSnapshot);
            for (LoanAccountInstallment installment : account.getInstallments()) {
                if (installment.getOutstandingAmount().compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }

                LocalDate firstEligibleDate = installment.getDueDate().plusDays(triggerDays);
                if (firstEligibleDate.isAfter(asOfDate)) {
                    continue;
                }

                if (recurrence(feeSnapshot) == FeeRecurrence.ONCE) {
                    createChargeIfAbsent(
                            account,
                            feeSnapshot,
                            AccountChargeType.LATE_FEE,
                            installment.getId(),
                            firstEligibleDate,
                            installment.getDueDate(),
                            "LATE:" + feeSnapshot.getId() + ":" + installment.getId());
                } else {
                    for (LocalDate chargeDate = firstEligibleDate;
                         !chargeDate.isAfter(asOfDate);
                         chargeDate = chargeDate.plusDays(1)) {
                        createChargeIfAbsent(
                                account,
                                feeSnapshot,
                                AccountChargeType.LATE_FEE,
                                installment.getId(),
                                chargeDate,
                                installment.getDueDate(),
                                "LATE:" + feeSnapshot.getId() + ":" + installment.getId()
                                        + ":" + chargeDate);
                    }
                }
            }
        }
    }

    private void createChargeIfAbsent(
            LoanAccount account,
            LoanAccountFeeSnapshot feeSnapshot,
            AccountChargeType chargeType,
            String installmentId,
            LocalDate chargeDate,
            LocalDate dueDate,
            String idempotencyKey) {

        if (loanAccountChargeRepository.existsByLoanAccountIdAndIdempotencyKey(
                account.getId(), idempotencyKey)) {
            return;
        }

        BigDecimal amount = money(feeSnapshot.getCalculatedAmount());
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        BigDecimal outstandingBalanceBefore = account.getOutstandingBalance();

        LoanAccountCharge charge = LoanAccountCharge.builder()
                .loanAccount(account)
                .feeSnapshot(feeSnapshot)
                .installmentId(installmentId)
                .chargeType(chargeType)
                .feeType(feeSnapshot.getFeeType())
                .chargeDate(chargeDate)
                .dueDate(dueDate)
                .amount(amount)
                .paidAmount(BigDecimal.ZERO)
                .outstandingAmount(amount)
                .status(AccountChargeStatus.OUTSTANDING)
                .idempotencyKey(idempotencyKey)
                .build();

        LoanAccountCharge savedCharge = loanAccountChargeRepository.save(charge);
        account.setOutstandingBalance(money(account.getOutstandingBalance().add(amount)));
        outboxWriter.enqueue(
                "loan.account.charge-assessed",
                "LOAN_ACCOUNT_CHARGE",
                savedCharge.getId(),
                account.getApplicationId(),
                null,
                Map.of("chargeId", savedCharge.getId(), "loanAccountId", account.getId(),
                        "customerId", account.getCustomerId(), "productId", account.getProductId(),
                        "chargeType", savedCharge.getChargeType().name(),
                        "feeType", savedCharge.getFeeType().name(), "chargeDate", savedCharge.getChargeDate().toString(),
                        "amount", savedCharge.getAmount().toPlainString(),
                        "outstandingBalanceBefore", outstandingBalanceBefore.toPlainString(),
                        "outstandingBalanceAfter", account.getOutstandingBalance().toPlainString()),
                savedCharge.getId() + ":assessed");
    }

    private int triggerDays(LoanAccountFeeSnapshot feeSnapshot) {
        return feeSnapshot.getTriggerDays() != null ? feeSnapshot.getTriggerDays() : 0;
    }

    private FeeRecurrence recurrence(LoanAccountFeeSnapshot feeSnapshot) {
        if (feeSnapshot.getRecurrence() != null) {
            return feeSnapshot.getRecurrence();
        }
        return feeSnapshot.getFeeType() == FeeType.DAILY_FEE
                ? FeeRecurrence.DAILY
                : FeeRecurrence.ONCE;
    }

    private BigDecimal money(BigDecimal value) {
        return value.setScale(SCALE, ROUNDING);
    }
}
