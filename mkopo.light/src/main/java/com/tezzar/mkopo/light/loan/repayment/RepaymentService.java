package com.tezzar.mkopo.light.loan.repayment;

import com.tezzar.mkopo.light.loan.repayment.request.PostRepaymentRequest;
import com.tezzar.mkopo.light.loan.repayment.response.RepaymentResponse;

import java.util.List;

public interface RepaymentService {
    RepaymentResponse post(PostRepaymentRequest request);
    List<RepaymentResponse> findByLoanAccountId(String loanAccountId);
}
