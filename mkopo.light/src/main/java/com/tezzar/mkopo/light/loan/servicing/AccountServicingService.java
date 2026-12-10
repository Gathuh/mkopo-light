package com.tezzar.mkopo.light.loan.servicing;

import java.time.LocalDate;

public interface AccountServicingService {
    void processAccount(String accountId, LocalDate asOfDate);
}
