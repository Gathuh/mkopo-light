package com.tezzar.mkopo.light.statement;

import com.tezzar.mkopo.light.client.CustomerStatementPreferenceClient;
import com.tezzar.mkopo.light.client.dto.ClientApiResponse;
import com.tezzar.mkopo.light.client.dto.CustomerStatementNotificationContact;
import com.tezzar.mkopo.light.loan.account.LoanAccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class CustomerStatementScheduler {
    private final LoanAccountRepository loanAccountRepository;
    private final CustomerStatementPreferenceClient preferenceClient;
    private final CustomerStatementService statementService;
    private final Clock clock;

    @Scheduled(cron = "${loan.statements.cron:0 15 0 * * *}")
    public void generateScheduledStatements() {
        LocalDate today = LocalDate.now(clock);
        LocalDate cycleEnd = today.withDayOfMonth(1).minusDays(1);
        LocalDate cycleStart = cycleEnd.withDayOfMonth(1);
        Set<String> customerIds = new HashSet<>();
        loanAccountRepository.findAll().forEach(account -> customerIds.add(account.getCustomerId()));
        for (String customerId : customerIds) {
            try {
                ClientApiResponse<CustomerStatementNotificationContact> response = preferenceClient.getNotificationContact(customerId);
                CustomerStatementNotificationContact contact = response == null ? null : response.result();
                if (contact != null && contact.consolidatedStatementNotificationsEnabled()
                        && contact.statementNotificationDay() != null
                        && today.getDayOfMonth() == contact.statementNotificationDay()) {
                    statementService.generate(customerId, cycleStart, cycleEnd);
                }
            } catch (RuntimeException exception) {
                log.error("Could not generate scheduled statement for customer {}", customerId, exception);
            }
        }
    }
}
