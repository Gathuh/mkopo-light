package com.tezzar.mkopo.light.loan.pricing;

import com.tezzar.mkopo.light.controllerresponse.MessageAndResultResponse;
import com.tezzar.mkopo.light.loan.pricing.request.ProductTenurePricingRequest;
import com.tezzar.mkopo.light.loan.pricing.response.EffectiveLoanTermsResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/mkopo/pricing")
@RequiredArgsConstructor
@Tag(name = "Product Tenure Pricing", description = "Calculate effective lending terms without creating a loan")
public class ProductTenurePricingController {

    private final ProductTenurePricingService pricingService;

    @PostMapping("/quotes")
    @Operation(
            summary = "Calculate product and tenure terms",
            description = "Resolves amount limits, fees, net disbursement, total repayable amount and repayment dates without persisting a loan"
    )
    public ResponseEntity<MessageAndResultResponse<EffectiveLoanTermsResponse>> resolveTerms(
            @Valid @RequestBody ProductTenurePricingRequest request) {
        return ResponseEntity.ok(MessageAndResultResponse.success(
                pricingService.resolve(request),
                "Pricing terms calculated successfully"));
    }
}
