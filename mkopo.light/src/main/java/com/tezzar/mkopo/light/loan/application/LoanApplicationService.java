package com.tezzar.mkopo.light.loan.application;

import com.tezzar.mkopo.light.loan.application.request.ApprovalRequest;
import com.tezzar.mkopo.light.loan.application.request.CancellationRequest;
import com.tezzar.mkopo.light.loan.application.request.RejectionRequest;
import com.tezzar.mkopo.light.loan.application.request.SubmitLoanApplicationRequest;
import com.tezzar.mkopo.light.loan.application.response.LoanApplicationResponse;

import java.util.List;

public interface LoanApplicationService {
    LoanApplicationResponse submit(SubmitLoanApplicationRequest request);
    LoanApplicationResponse findById(String id);
    List<LoanApplicationResponse> findByCustomerId(String customerId);
    LoanApplicationResponse approve(String id, ApprovalRequest request);
    LoanApplicationResponse reject(String id, RejectionRequest request);
    LoanApplicationResponse cancel(String id, CancellationRequest request);
}
