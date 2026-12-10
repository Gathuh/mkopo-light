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
import com.tezzar.mkopo.light.loan.repayment.request.AccountAllocationRequest;
import com.tezzar.mkopo.light.loan.repayment.request.PostRepaymentRequest;
import com.tezzar.mkopo.light.loan.repayment.response.ProviderPaymentResponse;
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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class RepaymentServiceImpl implements RepaymentService {
    private static final int SCALE = 4;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_UP;
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(SCALE, ROUNDING);

    private final RepaymentRepository repaymentRepository;
    private final ProviderPaymentRepository providerPaymentRepository;
    private final LoanAccountRepository loanAccountRepository;
    private final LoanAccountChargeRepository loanAccountChargeRepository;
    private final LoanLimitService loanLimitService;
    private final UserClient userClient;
    private final Clock clock;
    private final LifecycleOutboxWriter outboxWriter;

    @Override
    @Transactional
    public Object post(PostRepaymentRequest request) {
        validateChannelAndReceiver(request);
        validateMode(request);
        if (providerPaymentRepository.existsByProviderReference(request.providerReference())) {
            throw new DuplicateResourceException("Provider payment", "providerReference", request.providerReference());
        }
        return isConsolidated(request) ? postConsolidated(request) : postIndividual(request);
    }

    private RepaymentResponse postIndividual(PostRepaymentRequest request) {
        LoanAccount account = lockAccount(request.loanAccountId());
        ProviderPayment payment = saveProviderPayment(account.getCustomerId(), request);
        Repayment repayment = postToLockedAccount(account, money(request.amount()), request, payment);
        return RepaymentResponse.fromEntity(repayment);
    }

    private ProviderPaymentResponse postConsolidated(PostRepaymentRequest request) {
        List<AccountAllocationRequest> allocations = new ArrayList<>(request.accountAllocations());
        allocations.sort(Comparator.comparing(AccountAllocationRequest::loanAccountId));
        validateAllocationPlan(request, allocations);

        List<LoanAccount> accounts = new ArrayList<>();
        for (AccountAllocationRequest allocation : allocations) {
            LoanAccount account = lockAccount(allocation.loanAccountId());
            if (!request.customerId().equals(account.getCustomerId())) {
                throw new BusinessValidationException("Every allocated loan account must belong to customerId");
            }
            accounts.add(account);
        }
        ProviderPayment payment = saveProviderPayment(request.customerId(), request);
        List<RepaymentResponse> children = new ArrayList<>();
        for (int index = 0; index < accounts.size(); index++) {
            Repayment repayment = postToLockedAccount(accounts.get(index), money(allocations.get(index).amount()), request, payment);
            children.add(RepaymentResponse.fromEntity(repayment));
        }
        outboxWriter.enqueue("loan.payment.consolidated-posted", "PROVIDER_PAYMENT", payment.getId(), payment.getId(),
                request.receivedByUserId(), Map.of("providerPaymentId", payment.getId(), "customerId", payment.getCustomerId(),
                        "amount", payment.getAmount().toPlainString(), "providerReference", payment.getProviderReference(),
                        "paidAt", payment.getPaidAt().toString(), "accountCount", children.size()), payment.getId() + ":posted");
        return ProviderPaymentResponse.fromEntity(payment, children);
    }

    private ProviderPayment saveProviderPayment(String customerId, PostRepaymentRequest request) {
        return providerPaymentRepository.saveAndFlush(ProviderPayment.builder().customerId(customerId).amount(money(request.amount()))
                .channel(request.channel()).provider(request.provider()).providerReference(request.providerReference())
                .receivedByUserId(request.receivedByUserId()).paidAt(request.paidAt()).build());
    }

    private Repayment postToLockedAccount(LoanAccount account, BigDecimal paymentAmount,
                                          PostRepaymentRequest request, ProviderPayment providerPayment) {
        validatePayable(account);
        if (paymentAmount.compareTo(account.getOutstandingBalance()) > 0) {
            throw new BusinessValidationException("Payment allocation exceeds outstanding balance " + account.getOutstandingBalance()
                    + " for loan account " + account.getId());
        }
        LoanAccountStatus statusBefore = account.getStatus();
        BigDecimal balanceBefore = account.getOutstandingBalance();
        Repayment repayment = Repayment.builder().loanAccountId(account.getId()).providerPaymentId(providerPayment.getId())
                .amount(paymentAmount).channel(request.channel()).provider(request.provider())
                .providerReference(request.providerReference()).receivedByUserId(request.receivedByUserId())
                .paidAt(request.paidAt()).status(RepaymentStatus.POSTED).build();
        LocalDate businessDate = LocalDate.now(clock);
        ChargeAllocationTotals charges = allocateToCharges(account, repayment, paymentAmount, request.paidAt());
        InstallmentAllocationTotals installments = allocateToInstallments(account, repayment, charges.remainingAmount(), request.paidAt(), businessDate);
        if (installments.unallocatedAmount().compareTo(ZERO) != 0) {
            throw new BusinessValidationException("Payment could not be fully allocated to the account balance");
        }
        account.setOutstandingBalance(money(account.getOutstandingBalance().subtract(paymentAmount)));
        account.setTotalRepaid(money(account.getTotalRepaid().add(paymentAmount)));
        account.setStatus(nextStatus(account, businessDate));
        if (installments.principalApplied().compareTo(ZERO) > 0) {
            loanLimitService.reduceUtilizedExposure(account.getCustomerId(), installments.principalApplied());
        }
        repayment.setChargeAmountApplied(charges.chargeApplied());
        repayment.setFeeAmountApplied(installments.feeApplied());
        repayment.setPrincipalAmountApplied(installments.principalApplied());
        repayment.setBalanceAfterPayment(account.getOutstandingBalance());
        repayment.setAccountStatusAfterPayment(account.getStatus());
        loanAccountRepository.save(account);
        Repayment saved = repaymentRepository.save(repayment);
        emitRepaymentEvents(saved, account, balanceBefore, statusBefore, request.receivedByUserId());
        return saved;
    }

    private void emitRepaymentEvents(Repayment repayment, LoanAccount account, BigDecimal balanceBefore,
                                     LoanAccountStatus statusBefore, String actorId) {
        outboxWriter.enqueue("loan.repayment.posted", "REPAYMENT", repayment.getId(), account.getApplicationId(), actorId,
                Map.ofEntries(
                        Map.entry("repaymentId", repayment.getId()), Map.entry("providerPaymentId", repayment.getProviderPaymentId()),
                        Map.entry("loanAccountId", account.getId()), Map.entry("customerId", account.getCustomerId()), Map.entry("productId", account.getProductId()),
                        Map.entry("productName", account.getProductName()), Map.entry("amount", repayment.getAmount().toPlainString()),
                        Map.entry("channel", repayment.getChannel().name()), Map.entry("provider", repayment.getProvider().name()),
                        Map.entry("providerReference", repayment.getProviderReference()), Map.entry("paidAt", repayment.getPaidAt().toString()),
                        Map.entry("chargeAmountApplied", repayment.getChargeAmountApplied().toPlainString()), Map.entry("feeAmountApplied", repayment.getFeeAmountApplied().toPlainString()),
                        Map.entry("principalAmountApplied", repayment.getPrincipalAmountApplied().toPlainString()), Map.entry("balanceBeforePayment", balanceBefore.toPlainString()),
                        Map.entry("balanceAfterPayment", account.getOutstandingBalance().toPlainString()), Map.entry("accountStatusAfter", account.getStatus().name())),
                repayment.getId() + ":posted");
        if (account.getStatus() == LoanAccountStatus.CLOSED || statusBefore != account.getStatus()) {
            String type = account.getStatus() == LoanAccountStatus.CLOSED ? "loan.account.closed" : "loan.account.status-changed";
            outboxWriter.enqueue(type, "LOAN_ACCOUNT", account.getId(), account.getApplicationId(), actorId,
                    Map.of("loanAccountId", account.getId(), "customerId", account.getCustomerId(), "productId", account.getProductId(),
                            "productName", account.getProductName(), "fromStatus", statusBefore.name(), "toStatus", account.getStatus().name(),
                            "reason", "REPAYMENT", "repaymentId", repayment.getId()), repayment.getId() + ":status:" + account.getStatus());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<RepaymentResponse> findByLoanAccountId(String loanAccountId) {
        return repaymentRepository.findByLoanAccountIdOrderByPaidAtDesc(loanAccountId).stream().map(RepaymentResponse::fromEntity).toList();
    }

    private void validateMode(PostRepaymentRequest request) {
        boolean individual = hasText(request.loanAccountId());
        boolean consolidated = hasText(request.customerId()) || (request.accountAllocations() != null && !request.accountAllocations().isEmpty());
        if (individual == consolidated) {
            throw new BusinessValidationException("Specify either loanAccountId or customerId with accountAllocations");
        }
        if (individual && request.accountAllocations() != null && !request.accountAllocations().isEmpty()) {
            throw new BusinessValidationException("Individual payment must not include accountAllocations");
        }
        if (!individual && (!hasText(request.customerId()) || request.accountAllocations() == null || request.accountAllocations().isEmpty())) {
            throw new BusinessValidationException("Consolidated payment requires customerId and accountAllocations");
        }
    }

    private void validateAllocationPlan(PostRepaymentRequest request, List<AccountAllocationRequest> allocations) {
        Set<String> accountIds = new HashSet<>();
        BigDecimal total = ZERO;
        for (AccountAllocationRequest allocation : allocations) {
            if (allocation == null || !hasText(allocation.loanAccountId()) || allocation.amount() == null || allocation.amount().compareTo(ZERO) <= 0) {
                throw new BusinessValidationException("Each account allocation requires a loanAccountId and positive amount");
            }
            if (!accountIds.add(allocation.loanAccountId())) {
                throw new BusinessValidationException("A consolidated payment cannot allocate an account more than once");
            }
            total = money(total.add(money(allocation.amount())));
        }
        if (total.compareTo(money(request.amount())) != 0) {
            throw new BusinessValidationException("Account allocations must exactly equal payment amount");
        }
    }

    private boolean isConsolidated(PostRepaymentRequest request) { return hasText(request.customerId()); }
    private LoanAccount lockAccount(String accountId) { return loanAccountRepository.findByIdForUpdate(accountId).orElseThrow(() -> new ResourceNotFoundException("Loan account", accountId)); }
    private void validatePayable(LoanAccount account) {
        if (account.getStatus() != LoanAccountStatus.ACTIVE && account.getStatus() != LoanAccountStatus.OVERDUE) {
            throw new InvalidLoanStateException("Repayments are not allowed for account state: " + account.getStatus());
        }
    }
    private LoanAccountStatus nextStatus(LoanAccount account, LocalDate businessDate) {
        if (account.getOutstandingBalance().compareTo(ZERO) == 0) return LoanAccountStatus.CLOSED;
        return hasOverdueInstallment(account, businessDate) ? LoanAccountStatus.OVERDUE : LoanAccountStatus.ACTIVE;
    }

    private ChargeAllocationTotals allocateToCharges(LoanAccount account, Repayment repayment, BigDecimal amount, LocalDateTime paidAt) {
        BigDecimal remaining = amount; BigDecimal applied = ZERO;
        for (LoanAccountCharge charge : loanAccountChargeRepository.findByLoanAccountIdAndStatusOrderByDueDateAscChargeDateAsc(account.getId(), AccountChargeStatus.OUTSTANDING)) {
            if (remaining.compareTo(ZERO) <= 0) break;
            BigDecimal allocation = minimum(remaining, charge.getOutstandingAmount());
            if (allocation.compareTo(ZERO) <= 0) continue;
            charge.setPaidAmount(money(charge.getPaidAmount().add(allocation)));
            charge.setOutstandingAmount(money(charge.getOutstandingAmount().subtract(allocation)));
            if (charge.getOutstandingAmount().compareTo(ZERO) == 0) { charge.setStatus(AccountChargeStatus.PAID); charge.setPaidAt(paidAt); }
            remaining = money(remaining.subtract(allocation)); applied = money(applied.add(allocation));
            repayment.getAllocations().add(RepaymentAllocation.builder().repayment(repayment).chargeId(charge.getId()).allocationType(RepaymentAllocationType.CHARGE).amount(allocation).build());
        }
        return new ChargeAllocationTotals(applied, remaining);
    }

    private InstallmentAllocationTotals allocateToInstallments(LoanAccount account, Repayment repayment, BigDecimal amount, LocalDateTime paidAt, LocalDate businessDate) {
        BigDecimal remaining = amount; BigDecimal fee = ZERO; BigDecimal principal = ZERO;
        List<LoanAccountInstallment> installments = new ArrayList<>(account.getInstallments());
        installments.sort(Comparator.comparing(LoanAccountInstallment::getDueDate).thenComparing(LoanAccountInstallment::getInstallmentNumber));
        for (LoanAccountInstallment installment : installments) {
            if (remaining.compareTo(ZERO) <= 0) break;
            if (installment.getOutstandingAmount().compareTo(ZERO) <= 0) continue;
            BigDecimal feeAllocation = minimum(remaining, money(installment.getFeeDue().subtract(installment.getFeePaid())));
            if (feeAllocation.compareTo(ZERO) > 0) {
                installment.setFeePaid(money(installment.getFeePaid().add(feeAllocation))); remaining = money(remaining.subtract(feeAllocation)); fee = money(fee.add(feeAllocation));
                repayment.getAllocations().add(RepaymentAllocation.builder().repayment(repayment).installmentId(installment.getId()).allocationType(RepaymentAllocationType.FEE).amount(feeAllocation).build());
            }
            BigDecimal principalAllocation = minimum(remaining, money(installment.getPrincipalDue().subtract(installment.getPrincipalPaid())));
            if (principalAllocation.compareTo(ZERO) > 0) {
                installment.setPrincipalPaid(money(installment.getPrincipalPaid().add(principalAllocation))); remaining = money(remaining.subtract(principalAllocation)); principal = money(principal.add(principalAllocation));
                repayment.getAllocations().add(RepaymentAllocation.builder().repayment(repayment).installmentId(installment.getId()).allocationType(RepaymentAllocationType.PRINCIPAL).amount(principalAllocation).build());
            }
            updateInstallmentState(installment, paidAt, businessDate);
        }
        return new InstallmentAllocationTotals(fee, principal, remaining);
    }

    private void updateInstallmentState(LoanAccountInstallment installment, LocalDateTime paidAt, LocalDate businessDate) {
        BigDecimal totalPaid = money(installment.getFeePaid().add(installment.getPrincipalPaid()));
        BigDecimal outstanding = money(installment.getTotalDue().subtract(totalPaid));
        installment.setTotalPaid(totalPaid); installment.setOutstandingAmount(outstanding.compareTo(ZERO) < 0 ? ZERO : outstanding); installment.setLastPaymentAt(paidAt);
        if (installment.getOutstandingAmount().compareTo(ZERO) == 0) { installment.setStatus(InstallmentStatus.PAID); installment.setPaidAt(paidAt); }
        else if (installment.getDueDate().isBefore(businessDate)) installment.setStatus(InstallmentStatus.OVERDUE);
        else installment.setStatus(InstallmentStatus.PARTIAL);
    }
    private boolean hasOverdueInstallment(LoanAccount account, LocalDate date) { return account.getInstallments().stream().anyMatch(i -> i.getOutstandingAmount().compareTo(ZERO) > 0 && i.getDueDate().isBefore(date)); }
    private void validateChannelAndReceiver(PostRepaymentRequest request) {
        if (request.channel() == RepaymentChannel.MANUAL) { if (!hasText(request.receivedByUserId())) throw new BusinessValidationException("Manual repayment requires receivedByUserId"); validateActiveStaffUser(request.receivedByUserId()); }
        if (request.channel() == RepaymentChannel.ONLINE && hasText(request.receivedByUserId())) throw new BusinessValidationException("Online repayment must not specify receivedByUserId");
    }
    private void validateActiveStaffUser(String userId) {
        ClientApiResponse<UserResponse> response = userClient.getUserById(userId);
        if (response == null || response.result() == null) throw new ResourceNotFoundException("User", userId);
        UserResponse user = response.result();
        if (user.status() != UserStatus.ACTIVE) throw new BusinessValidationException("Receiving user account must be ACTIVE");
        if (user.role() != UserRole.LOAN_OFFICER && user.role() != UserRole.ADMIN) throw new BusinessValidationException("Manual repayment must be received by LOAN_OFFICER or ADMIN");
    }
    private boolean hasText(String value) { return value != null && !value.isBlank(); }
    private BigDecimal minimum(BigDecimal first, BigDecimal second) { return second.compareTo(ZERO) <= 0 ? ZERO : first.min(second).setScale(SCALE, ROUNDING); }
    private BigDecimal money(BigDecimal value) { return value.setScale(SCALE, ROUNDING); }
    private record ChargeAllocationTotals(BigDecimal chargeApplied, BigDecimal remainingAmount) { }
    private record InstallmentAllocationTotals(BigDecimal feeApplied, BigDecimal principalApplied, BigDecimal unallocatedAmount) { }
}
