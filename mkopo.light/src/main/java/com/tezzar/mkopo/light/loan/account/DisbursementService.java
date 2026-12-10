package com.tezzar.mkopo.light.loan.account;

import com.tezzar.mkopo.light.loan.application.LoanApplication;

public interface DisbursementService {
    LoanAccount disburseApprovedApplication(LoanApplication application);
}
