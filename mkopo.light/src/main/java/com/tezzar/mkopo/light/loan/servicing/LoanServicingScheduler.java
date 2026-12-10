package com.tezzar.mkopo.light.loan.servicing;

import com.tezzar.mkopo.light.loan.account.LoanAccountRepository;
import com.tezzar.mkopo.light.loan.account.LoanAccountStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class LoanServicingScheduler {

    private final LoanAccountRepository loanAccountRepository;
    private final AccountServicingService accountServicingService;
    private final Clock clock;

    @Scheduled(cron = "${loan.servicing.cron}")
    public void serviceAccounts() {
        LocalDate asOfDate = LocalDate.now(clock);
        List<String> accountIds = loanAccountRepository
                .findByStatusIn(List.of(LoanAccountStatus.ACTIVE, LoanAccountStatus.OVERDUE))
                .stream()
                .map(account -> account.getId())
                .toList();

        for (String accountId : accountIds) {
            try {
                accountServicingService.processAccount(accountId, asOfDate);
            } catch (Exception exception) {
                log.error("Servicing failed for account {} on {}", accountId, asOfDate, exception);
            }
        }
    }
}
