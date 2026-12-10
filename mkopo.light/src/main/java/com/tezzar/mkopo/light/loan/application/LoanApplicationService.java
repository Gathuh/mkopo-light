package com.tezzar.mkopo.light.loan.application;

import com.tezzar.mkopo.light.loan.application.request.ApprovalRequest;
import com.tezzar.mkopo.light.loan.application.request.CancellationRequest;
import com.tezzar.mkopo.light.loan.application.request.RejectionRequest;
import com.tezzar.mkopo.light.loan.application.request.SubmitLoanApplicationRequest;
import com.tezzar.mkopo.light.loan.application.response.LoanApplicationPageResponse;
import com.tezzar.mkopo.light.loan.application.response.LoanApplicationResponse;

import java.util.List;

public interface LoanApplicationService {
    LoanApplicationResponse submit(SubmitLoanApplicationRequest request, String customerUserId);
    LoanApplicationResponse findById(String id);
    LoanApplicationPageResponse findAll(int pageNumber, int size, String sort, String direction);
    List<LoanApplicationResponse> findByCustomerId(String customerId);
    LoanApplicationResponse approve(String id, String approvedByUserId);
    LoanApplicationResponse reject(String id, RejectionRequest request, String rejectedByUserId);
    LoanApplicationResponse cancel(String id, CancellationRequest request, String cancelledByUserId, boolean staffActor);
}
