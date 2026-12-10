package com.tezzar.mkopo.light.loan.repayment;

import com.tezzar.mkopo.light.controllerresponse.MessageAndResultResponse;
import com.tezzar.mkopo.light.loan.repayment.request.PostRepaymentRequest;
import com.tezzar.mkopo.light.loan.repayment.response.RepaymentResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/mkopo/repayments")
@RequiredArgsConstructor
@Tag(name = "Repayments", description = "Record and allocate account-linked repayments")
public class RepaymentController {

    private final RepaymentService repaymentService;

    @PostMapping
    @Operation(
            summary = "Post a repayment",
            description = "Posts either an individual payment to loanAccountId or a consolidated customerId payment with explicit accountAllocations"
    )
    public ResponseEntity<MessageAndResultResponse<Object>> post(
            @Valid @RequestBody PostRepaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(MessageAndResultResponse.success(
                        repaymentService.post(request),
                        "Repayment posted successfully"));
    }

    @GetMapping("/loan-account/{loanAccountId}")
    @Operation(summary = "Get repayments for a loan account")
    public ResponseEntity<MessageAndResultResponse<List<RepaymentResponse>>> getByLoanAccountId(
            @PathVariable String loanAccountId) {
        return ResponseEntity.ok(MessageAndResultResponse.success(
                repaymentService.findByLoanAccountId(loanAccountId),
                "Repayments retrieved successfully"));
    }
}
