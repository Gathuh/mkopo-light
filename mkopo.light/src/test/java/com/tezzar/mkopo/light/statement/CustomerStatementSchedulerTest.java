package com.tezzar.mkopo.light.statement;

import com.tezzar.mkopo.light.client.CustomerStatementPreferenceClient;
import com.tezzar.mkopo.light.client.dto.ClientApiResponse;
import com.tezzar.mkopo.light.client.dto.CustomerStatementNotificationContact;
import com.tezzar.mkopo.light.loan.account.LoanAccount;
import com.tezzar.mkopo.light.loan.account.LoanAccountRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CustomerStatementSchedulerTest {
    @Test
    void generatesStatementOnlyOnCustomerConfiguredStatementDay() {
        LoanAccountRepository accounts = mock(LoanAccountRepository.class);
        CustomerStatementPreferenceClient preferences = mock(CustomerStatementPreferenceClient.class);
        CustomerStatementService statements = mock(CustomerStatementService.class);
        LoanAccount account = mock(LoanAccount.class);
        when(account.getCustomerId()).thenReturn("customer-001");
        when(accounts.findAll()).thenReturn(List.of(account));
        when(preferences.getNotificationContact("customer-001")).thenReturn(new ClientApiResponse<>(null, "ok", new CustomerStatementNotificationContact("customer-001", true, 1, "EMAIL"), null));
        Clock clock = Clock.fixed(Instant.parse("2026-02-01T10:00:00Z"), ZoneOffset.UTC);

        new CustomerStatementScheduler(accounts, preferences, statements, clock).generateScheduledStatements();

        verify(statements).generate("customer-001", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31));
    }
}
