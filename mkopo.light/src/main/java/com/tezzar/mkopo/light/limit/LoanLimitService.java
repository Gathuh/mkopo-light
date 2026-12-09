package com.tezzar.mkopo.light.limit;

import com.tezzar.mkopo.light.limit.request.CreateLoanLimitRequest;
import com.tezzar.mkopo.light.limit.request.UpdateLoanLimitRequest;
import com.tezzar.mkopo.light.limit.response.LoanLimitResponse;

import java.math.BigDecimal;
import java.util.List;

public interface LoanLimitService {
    LoanLimitResponse createLimit(CreateLoanLimitRequest request);
    LoanLimitResponse findByCustomerId(String customerId);
    LoanLimitResponse updateLimit(String customerId, UpdateLoanLimitRequest request);
    List<LoanLimitResponse> findAll();
    void reserveExposure(String customerId, BigDecimal amount);
    void releaseReservedExposure(String customerId, BigDecimal amount);
    void convertReservedToUtilized(String customerId, BigDecimal amount);
    void reduceUtilizedExposure(String customerId, BigDecimal amount);
    void validateSufficientLimit(String customerId, BigDecimal requestedAmount);
}
