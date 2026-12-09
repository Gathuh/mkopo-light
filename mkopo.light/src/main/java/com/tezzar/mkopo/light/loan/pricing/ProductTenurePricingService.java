package com.tezzar.mkopo.light.loan.pricing;

import com.tezzar.mkopo.light.loan.pricing.request.ProductTenurePricingRequest;
import com.tezzar.mkopo.light.loan.pricing.response.EffectiveLoanTermsResponse;

public interface ProductTenurePricingService {
    EffectiveLoanTermsResponse resolve(ProductTenurePricingRequest request);
}
