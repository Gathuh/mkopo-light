package com.tezzar.mkopo.light.loan.application;

import com.tezzar.mkopo.light.controllerresponse.MessageAndResultResponse;
import com.tezzar.mkopo.light.loan.application.request.ApprovalRequest;
import com.tezzar.mkopo.light.loan.application.request.CancellationRequest;
import com.tezzar.mkopo.light.loan.application.request.RejectionRequest;
import com.tezzar.mkopo.light.loan.application.request.SubmitLoanApplicationRequest;
import com.tezzar.mkopo.light.loan.application.response.LoanApplicationPageResponse;
import com.tezzar.mkopo.light.loan.application.response.LoanApplicationResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/mkopo/loan-applications")
@RequiredArgsConstructor
@Tag(name = "Loan Applications", description = "Submit, review and cancel loan applications")
public class LoanApplicationController {

    private final LoanApplicationService loanApplicationService;

    @PostMapping
    @Operation(
            summary = "Submit a loan application",
            description = "Validates a verified customer profile, snapshots calculated terms and reserves the requested principal"
    )
    public ResponseEntity<MessageAndResultResponse<LoanApplicationResponse>> submit(
            @Valid @RequestBody SubmitLoanApplicationRequest request,
            @org.springframework.security.core.annotation.AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(MessageAndResultResponse.success(
                        loanApplicationService.submit(request, jwt.getSubject()),
                        "Loan application submitted successfully"));
    }
    @GetMapping
    @Operation(summary = "Get all loan applications with pagination")
    public ResponseEntity<MessageAndResultResponse<LoanApplicationPageResponse>> getAll(
            @RequestParam(defaultValue = "0") @Min(0) int pageNumber,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "submittedAt") String sort,
            @RequestParam(defaultValue = "DESC") String direction) {
        return ResponseEntity.ok(MessageAndResultResponse.success(
                loanApplicationService.findAll(pageNumber, size, sort, direction),
                "Loan applications retrieved successfully"));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get loan application by ID")
    public ResponseEntity<MessageAndResultResponse<LoanApplicationResponse>> getById(
            @PathVariable String id) {
        return ResponseEntity.ok(MessageAndResultResponse.success(
                loanApplicationService.findById(id),
                "Loan application retrieved successfully"));
    }

    @GetMapping("/customer/{customerId}")
    @Operation(summary = "Get loan applications for a customer")
    public ResponseEntity<MessageAndResultResponse<List<LoanApplicationResponse>>> getByCustomer(
            @PathVariable String customerId) {
        return ResponseEntity.ok(MessageAndResultResponse.success(
                loanApplicationService.findByCustomerId(customerId),
                "Customer loan applications retrieved successfully"));
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Approve a submitted loan application")
    public ResponseEntity<MessageAndResultResponse<LoanApplicationResponse>> approve(
            @PathVariable String id,
            @Valid @RequestBody ApprovalRequest request,
            @org.springframework.security.core.annotation.AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(MessageAndResultResponse.success(
                loanApplicationService.approve(id, jwt.getSubject()),
                "Loan application approved successfully"));
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Reject a submitted loan application and release its reservation")
    public ResponseEntity<MessageAndResultResponse<LoanApplicationResponse>> reject(
            @PathVariable String id,
            @Valid @RequestBody RejectionRequest request,
            @org.springframework.security.core.annotation.AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(MessageAndResultResponse.success(
                loanApplicationService.reject(id, request, jwt.getSubject()),
                "Loan application rejected successfully"));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel a pre-disbursement application and release its reservation")
    public ResponseEntity<MessageAndResultResponse<LoanApplicationResponse>> cancel(
            @PathVariable String id,
            @Valid @RequestBody CancellationRequest request,
            @org.springframework.security.core.annotation.AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(MessageAndResultResponse.success(
                loanApplicationService.cancel(id, request, jwt.getSubject(), isStaff(jwt)),
                "Loan application cancelled successfully"));
    }

    private boolean isStaff(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        return roles != null && (roles.contains("ROLE_ADMIN") || roles.contains("ROLE_LOAN_OFFICER"));
    }
}
