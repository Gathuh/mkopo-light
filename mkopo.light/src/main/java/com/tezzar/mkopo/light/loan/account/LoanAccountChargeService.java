package com.tezzar.mkopo.light.loan.account;

import com.tezzar.mkopo.light.loan.account.response.LoanAccountChargeResponse;

import java.util.List;

public interface LoanAccountChargeService {
    List<LoanAccountChargeResponse> findByLoanAccountId(String loanAccountId);
}
