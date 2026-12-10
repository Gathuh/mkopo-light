package com.tezzar.mkopo.light.loan.account;

import com.tezzar.mkopo.light.loan.account.response.LoanAccountResponse;

import java.util.List;

public interface LoanAccountService {
    LoanAccountResponse findById(String id);
    LoanAccountResponse findByApplicationId(String applicationId);
    List<LoanAccountResponse> findByCustomerId(String customerId);
}
