package com.tezzar.mkopo.light.limit;

import com.tezzar.mkopo.light.controllerresponse.MessageAndResultResponse;
import com.tezzar.mkopo.light.limit.request.CreateLoanLimitRequest;
import com.tezzar.mkopo.light.limit.request.UpdateLoanLimitRequest;
import com.tezzar.mkopo.light.limit.response.LoanLimitResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/mkopo/loan-limits")
@RequiredArgsConstructor
@Tag(name = "Loan Limits", description = "Manage customer credit limits, reservations and utilized exposure")
public class LoanLimitController {

    private final LoanLimitService loanLimitService;

    @PostMapping
    @Operation(
            summary = "Create a loan limit for a customer",
            description = "Creates an approved credit limit for an ACTIVE CUSTOMER user"
    )
    public ResponseEntity<MessageAndResultResponse<LoanLimitResponse>> createLimit(
            @Valid @RequestBody CreateLoanLimitRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(MessageAndResultResponse.success(
                        loanLimitService.createLimit(request),
                        "Loan limit created successfully"));
    }

    @GetMapping("/customer/{customerId}")
    @Operation(summary = "Get loan limit for a customer")
    public ResponseEntity<MessageAndResultResponse<LoanLimitResponse>> getLimit(
            @PathVariable String customerId) {
        return ResponseEntity.ok(MessageAndResultResponse.success(
                loanLimitService.findByCustomerId(customerId),
                "Loan limit retrieved successfully"));
    }

    @GetMapping
    @Operation(summary = "Get all loan limits")
    public ResponseEntity<MessageAndResultResponse<List<LoanLimitResponse>>> getAllLimits() {
        return ResponseEntity.ok(MessageAndResultResponse.success(
                loanLimitService.findAll(),
                "Loan limits retrieved successfully"));
    }

    @PutMapping("/customer/{customerId}")
    @Operation(
            summary = "Update approved customer limit",
            description = "Updates the approved limit. Include the current version to detect stale updates."
    )
    public ResponseEntity<MessageAndResultResponse<LoanLimitResponse>> updateLimit(
            @PathVariable String customerId,
            @Valid @RequestBody UpdateLoanLimitRequest request) {
        return ResponseEntity.ok(MessageAndResultResponse.success(
                loanLimitService.updateLimit(customerId, request),
                "Loan limit updated successfully"));
    }
}
