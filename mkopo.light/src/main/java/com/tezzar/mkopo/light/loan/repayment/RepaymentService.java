package com.tezzar.mkopo.light.loan.repayment;

import com.tezzar.mkopo.light.loan.repayment.request.PostRepaymentRequest;
import com.tezzar.mkopo.light.loan.repayment.response.RepaymentResponse;

import java.util.List;

public interface RepaymentService {
    /** Returns a RepaymentResponse for individual mode or ProviderPaymentResponse for consolidated mode. */
    Object post(PostRepaymentRequest request);
    List<RepaymentResponse> findByLoanAccountId(String loanAccountId);
}
