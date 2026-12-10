package com.tezzar.mkopo.light.loan.account;

import com.tezzar.mkopo.light.controllerresponse.MessageAndResultResponse;
import com.tezzar.mkopo.light.loan.account.response.LoanAccountChargeResponse;
import com.tezzar.mkopo.light.loan.account.response.LoanAccountResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/mkopo/loan-accounts")
@RequiredArgsConstructor
@Tag(name = "Loan Accounts", description = "Read active loan accounts created by internal disbursement")
public class LoanAccountController {

    private final LoanAccountService loanAccountService;
    private final LoanAccountChargeService loanAccountChargeService;

    @GetMapping("/{id}")
    @Operation(summary = "Get loan account by ID")
    public ResponseEntity<MessageAndResultResponse<LoanAccountResponse>> getById(
            @PathVariable String id) {
        return ResponseEntity.ok(MessageAndResultResponse.success(
                loanAccountService.findById(id),
                "Loan account retrieved successfully"));
    }

    @GetMapping("/{id}/charges")
    @Operation(summary = "Get servicing charges for a loan account")
    public ResponseEntity<MessageAndResultResponse<List<LoanAccountChargeResponse>>> getCharges(
            @PathVariable String id) {
        return ResponseEntity.ok(MessageAndResultResponse.success(
                loanAccountChargeService.findByLoanAccountId(id),
                "Loan account charges retrieved successfully"));
    }

    @GetMapping("/application/{applicationId}")
    @Operation(summary = "Get loan account created from an application")
    public ResponseEntity<MessageAndResultResponse<LoanAccountResponse>> getByApplicationId(
            @PathVariable String applicationId) {
        return ResponseEntity.ok(MessageAndResultResponse.success(
                loanAccountService.findByApplicationId(applicationId),
                "Loan account retrieved successfully"));
    }

    @GetMapping("/customer/{customerId}")
    @Operation(summary = "Get active loan accounts for a customer")
    public ResponseEntity<MessageAndResultResponse<List<LoanAccountResponse>>> getByCustomerId(
            @PathVariable String customerId) {
        return ResponseEntity.ok(MessageAndResultResponse.success(
                loanAccountService.findByCustomerId(customerId),
                "Customer loan accounts retrieved successfully"));
    }
}
