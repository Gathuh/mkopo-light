package com.tezzar.mkopo.light.statement;

import com.tezzar.mkopo.light.exception.ResourceNotFoundException;
import com.tezzar.mkopo.light.loan.account.LoanAccount;
import com.tezzar.mkopo.light.loan.account.LoanAccountCharge;
import com.tezzar.mkopo.light.loan.account.LoanAccountRepository;
import com.tezzar.mkopo.light.loan.account.LoanAccountInstallment;
import com.tezzar.mkopo.light.loan.repayment.Repayment;
import com.tezzar.mkopo.light.loan.repayment.RepaymentRepository;
import com.tezzar.mkopo.light.outbox.LifecycleOutboxWriter;
import com.tezzar.mkopo.light.statement.response.CustomerStatementResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CustomerStatementServiceImpl implements CustomerStatementService {
    private static final int SCALE = 4;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_UP;
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(SCALE, ROUNDING);
    private final CustomerStatementRepository statementRepository;
    private final LoanAccountRepository loanAccountRepository;
    private final RepaymentRepository repaymentRepository;
    private final LifecycleOutboxWriter outboxWriter;
    private final Clock clock;

    @Override
    @Transactional
    public CustomerStatementResponse generate(String customerId, LocalDate cycleStart, LocalDate cycleEnd) {
        return statementRepository.findByCustomerIdAndCycleStartAndCycleEnd(customerId, cycleStart, cycleEnd)
                .map(CustomerStatementResponse::fromEntity)
                .orElseGet(() -> create(customerId, cycleStart, cycleEnd));
    }

    private CustomerStatementResponse create(String customerId, LocalDate cycleStart, LocalDate cycleEnd) {
        List<LoanAccount> accounts = loanAccountRepository.findByCustomerIdOrderByDisbursedAtDesc(customerId);
        CustomerStatement statement = CustomerStatement.builder().customerId(customerId).cycleStart(cycleStart).cycleEnd(cycleEnd)
                .generatedAt(java.time.LocalDateTime.now(clock)).totalDue(ZERO).totalCharges(ZERO).totalPayments(ZERO).totalOutstanding(ZERO).build();
        BigDecimal due = ZERO; BigDecimal charges = ZERO; BigDecimal payments = ZERO; BigDecimal outstanding = ZERO;
        List<CustomerStatementLine> lines = new ArrayList<>();
        for (LoanAccount account : accounts) {
            outstanding = money(outstanding.add(account.getOutstandingBalance()));
            for (LoanAccountInstallment installment : account.getInstallments()) {
                if (inCycle(installment.getDueDate(), cycleStart, cycleEnd)) {
                    due = money(due.add(installment.getTotalDue()));
                    lines.add(line(statement, account.getId(), CustomerStatementLineType.INSTALLMENT_DUE, installment.getDueDate(), installment.getTotalDue(), installment.getId(), "Installment " + installment.getInstallmentNumber() + " due"));
                }
            }
            for (LoanAccountCharge charge : account.getCharges()) {
                if (inCycle(charge.getChargeDate(), cycleStart, cycleEnd)) {
                    charges = money(charges.add(charge.getAmount()));
                    lines.add(line(statement, account.getId(), CustomerStatementLineType.CHARGE_ASSESSED, charge.getChargeDate(), charge.getAmount(), charge.getId(), "Charge assessed: " + charge.getChargeType()));
                }
            }
            for (Repayment repayment : repaymentRepository.findByLoanAccountIdOrderByPaidAtDesc(account.getId())) {
                LocalDate paidOn = repayment.getPaidAt().toLocalDate();
                if (inCycle(paidOn, cycleStart, cycleEnd)) {
                    payments = money(payments.add(repayment.getAmount()));
                    lines.add(line(statement, account.getId(), CustomerStatementLineType.PAYMENT, paidOn, repayment.getAmount(), repayment.getId(), "Payment: " + repayment.getProviderReference()));
                }
            }
        }
        statement.setTotalDue(due); statement.setTotalCharges(charges); statement.setTotalPayments(payments); statement.setTotalOutstanding(outstanding);
        statement.getLines().addAll(lines);
        CustomerStatement saved = statementRepository.save(statement);
        outboxWriter.enqueue("loan.customer-statement.generated", "CUSTOMER_STATEMENT", saved.getId(), saved.getId(), null,
                Map.of("statementId", saved.getId(), "customerId", customerId, "cycleStart", cycleStart.toString(), "cycleEnd", cycleEnd.toString(),
                        "totalDue", due.toPlainString(), "totalCharges", charges.toPlainString(), "totalPayments", payments.toPlainString(),
                        "totalOutstanding", outstanding.toPlainString()), saved.getId() + ":generated");
        return CustomerStatementResponse.fromEntity(saved);
    }

    @Override @Transactional(readOnly = true)
    public List<CustomerStatementResponse> findByCustomerId(String customerId) {
        return statementRepository.findByCustomerIdOrderByCycleEndDesc(customerId).stream().map(CustomerStatementResponse::fromEntity).toList();
    }
    @Override @Transactional(readOnly = true)
    public CustomerStatementResponse findByCustomerIdAndCycle(String customerId, LocalDate cycleStart, LocalDate cycleEnd) {
        return CustomerStatementResponse.fromEntity(statementRepository.findByCustomerIdAndCycleStartAndCycleEnd(customerId, cycleStart, cycleEnd)
                .orElseThrow(() -> new ResourceNotFoundException("Customer statement", customerId + " " + cycleStart + " to " + cycleEnd)));
    }
    private CustomerStatementLine line(CustomerStatement statement, String accountId, CustomerStatementLineType type, LocalDate date, BigDecimal amount, String reference, String description) {
        return CustomerStatementLine.builder().statement(statement).loanAccountId(accountId).lineType(type).occurredOn(date).amount(money(amount)).referenceId(reference).description(description).build();
    }
    private boolean inCycle(LocalDate value, LocalDate start, LocalDate end) { return !value.isBefore(start) && !value.isAfter(end); }
    private BigDecimal money(BigDecimal value) { return value.setScale(SCALE, ROUNDING); }
}
