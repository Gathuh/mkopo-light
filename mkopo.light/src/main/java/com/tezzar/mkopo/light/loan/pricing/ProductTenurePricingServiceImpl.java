package com.tezzar.mkopo.light.loan.pricing;

import com.tezzar.mkopo.light.exception.BusinessValidationException;
import com.tezzar.mkopo.light.fees.FeeEntity;
import com.tezzar.mkopo.light.fees.enums.CalculationType;
import com.tezzar.mkopo.light.fees.enums.FeeRecurrence;
import com.tezzar.mkopo.light.fees.enums.FeeStatus;
import com.tezzar.mkopo.light.fees.enums.FeeTiming;
import com.tezzar.mkopo.light.fees.enums.FeeType;
import com.tezzar.mkopo.light.jointables.FeeTiered;
import com.tezzar.mkopo.light.jointables.ProductFee;
import com.tezzar.mkopo.light.jointables.TenureFee;
import com.tezzar.mkopo.light.jointables.enums.FeeResolutionMode;
import com.tezzar.mkopo.light.loan.pricing.request.ProductTenurePricingRequest;
import com.tezzar.mkopo.light.loan.pricing.response.EffectiveLoanTermsResponse;
import com.tezzar.mkopo.light.loan.pricing.response.PricingInstallmentResponse;
import com.tezzar.mkopo.light.loan.pricing.response.ResolvedFeeResponse;
import com.tezzar.mkopo.light.product.ProductEntity;
import com.tezzar.mkopo.light.product.ProductService;
import com.tezzar.mkopo.light.product.enums.ProductStatus;
import com.tezzar.mkopo.light.tenure.TenureEntity;
import com.tezzar.mkopo.light.tenure.TenureService;
import com.tezzar.mkopo.light.tenure.enums.RepaymentStructure;
import com.tezzar.mkopo.light.tenure.enums.TenureStatus;
import com.tezzar.mkopo.light.tenure.enums.TenureType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ProductTenurePricingServiceImpl implements ProductTenurePricingService {

    private static final int MONEY_SCALE = 2;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_UP;

    private final ProductService productService;
    private final TenureService tenureService;

    @Override
    @Transactional(readOnly = true)
    public EffectiveLoanTermsResponse resolve(ProductTenurePricingRequest request) {
        ProductEntity product = productService.findEntityById(request.productId());
        TenureEntity tenure = tenureService.findEntityById(request.tenureId());

        validateProductAndTenure(product, tenure);

        AmountRange range = resolveAmountRange(product, tenure);
        validateRequestedPrincipal(request.requestedPrincipal(), range);
        validateBilling(request);

        boolean defaultCapitalized = tenure.getCapitalized() != null
                ? tenure.getCapitalized()
                : Boolean.TRUE.equals(product.getCapitalized());

        Map<FeeType, ResolvedFee> resolvedFees = resolveFees(product, tenure, defaultCapitalized);
        List<CalculatedFee> calculatedFees = calculateFees(
                resolvedFees.values(),
                request.requestedPrincipal());

        BigDecimal upfrontFeeTotal = calculatedFees.stream()
                .filter(CalculatedFee::deductedUpfront)
                .map(CalculatedFee::calculatedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal capitalizedFeeTotal = calculatedFees.stream()
                .filter(CalculatedFee::capitalized)
                .filter(fee -> !fee.contingent())
                .map(CalculatedFee::calculatedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal deferredFeeTotal = calculatedFees.stream()
                .filter(fee -> !fee.contingent())
                .filter(fee -> !fee.deductedUpfront())
                .filter(fee -> !fee.capitalized())
                .map(CalculatedFee::calculatedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal netDisbursement = money(request.requestedPrincipal().subtract(upfrontFeeTotal));
        if (netDisbursement.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessValidationException(
                    "Upfront fees exceed the requested principal amount");
        }

        BigDecimal totalRepayable = money(request.requestedPrincipal()
                .add(capitalizedFeeTotal)
                .add(deferredFeeTotal));

        LocalDate contractualMaturityDate = addTerm(
                request.pricingDate(),
                tenure.getTenureValue(),
                tenure.getTenureType());

        List<PricingInstallmentResponse> installments = buildRepaymentPlan(
                request,
                tenure,
                request.requestedPrincipal(),
                capitalizedFeeTotal.add(deferredFeeTotal),
                contractualMaturityDate);

        LocalDate maturityDate = installments.getLast().dueDate();

        List<ResolvedFeeResponse> feeResponses = calculatedFees.stream()
                .map(CalculatedFee::toResponse)
                .toList();

        return new EffectiveLoanTermsResponse(
                product.getId(),
                product.getProductName(),
                tenure.getId(),
                money(request.requestedPrincipal()),
                range.minimumAmount(),
                range.maximumAmount(),
                request.billingType(),
                request.consolidatedDueDay(),
                defaultCapitalized,
                feeResponses,
                money(upfrontFeeTotal),
                money(capitalizedFeeTotal),
                money(deferredFeeTotal),
                netDisbursement,
                totalRepayable,
                tenure.getRepaymentStructure(),
                contractualMaturityDate,
                maturityDate,
                installments
        );
    }

    private void validateProductAndTenure(ProductEntity product, TenureEntity tenure) {
        if (product.getProductStatus() != ProductStatus.ACTIVE) {
            throw new BusinessValidationException("Product is not active");
        }
        if (tenure.getStatus() != TenureStatus.ACTIVE) {
            throw new BusinessValidationException("Tenure is not active");
        }

        boolean attachedToProduct = product.getTenureOptions().stream()
                .anyMatch(option -> option.getTenure().getId().equals(tenure.getId()));

        if (!attachedToProduct) {
            throw new BusinessValidationException(
                    "Selected tenure does not belong to the selected product");
        }
    }

    private AmountRange resolveAmountRange(ProductEntity product, TenureEntity tenure) {
        BigDecimal productMinimum = requiredAmount(product.getMinimumProductAmount(), "Product minimum amount");
        BigDecimal productMaximum = requiredAmount(product.getMaximumProductAmount(), "Product maximum amount");
        BigDecimal tenureMinimum = requiredAmount(tenure.getMinimumProductAmount(), "Tenure minimum amount");
        BigDecimal tenureMaximum = requiredAmount(tenure.getMaximumProductAmount(), "Tenure maximum amount");

        BigDecimal effectiveMinimum = productMinimum.max(tenureMinimum);
        BigDecimal effectiveMaximum = productMaximum.min(tenureMaximum);

        if (effectiveMinimum.compareTo(effectiveMaximum) > 0) {
            throw new BusinessValidationException(
                    "Product and tenure amount ranges do not overlap");
        }

        return new AmountRange(money(effectiveMinimum), money(effectiveMaximum));
    }

    private void validateRequestedPrincipal(BigDecimal requestedPrincipal, AmountRange range) {
        if (requestedPrincipal.compareTo(range.minimumAmount()) < 0
                || requestedPrincipal.compareTo(range.maximumAmount()) > 0) {
            throw new BusinessValidationException(
                    "Requested principal must be between "
                            + range.minimumAmount() + " and " + range.maximumAmount());
        }
    }

    private void validateBilling(ProductTenurePricingRequest request) {
        if (request.billingType() == BillingType.CONSOLIDATED
                && request.consolidatedDueDay() == null) {
            throw new BusinessValidationException(
                    "Consolidated due day is required for consolidated billing");
        }
    }

    private Map<FeeType, ResolvedFee> resolveFees(
            ProductEntity product,
            TenureEntity tenure,
            boolean defaultCapitalized) {

        Map<FeeType, ResolvedFee> resolved = new EnumMap<>(FeeType.class);

        for (ProductFee productFee : product.getProductFees()) {
            FeeEntity fee = productFee.getFee();
            if (fee.getStatus() != FeeStatus.ACTIVE) {
                continue;
            }

            ResolvedFee previous = resolved.putIfAbsent(
                    fee.getFeeType(),
                    fromProductFee(productFee, defaultCapitalized));

            if (previous != null) {
                throw new BusinessValidationException(
                        "Product has more than one active fee for type: " + fee.getFeeType());
            }
        }

        for (TenureFee tenureFee : tenure.getTenureFees()) {
            FeeEntity fee = tenureFee.getFee();
            if (fee.getStatus() != FeeStatus.ACTIVE) {
                continue;
            }

            FeeResolutionMode mode = tenureFee.getFeeResolutionMode();
            switch (mode) {
                case ADDITIVE -> {
                    if (resolved.containsKey(fee.getFeeType())) {
                        throw new BusinessValidationException(
                                "ADDITIVE tenure fee conflicts with an existing fee type: "
                                        + fee.getFeeType());
                    }
                    resolved.put(fee.getFeeType(), fromTenureFee(tenureFee, defaultCapitalized));
                }
                case OVERRIDE -> {
                    if (!resolved.containsKey(fee.getFeeType())) {
                        throw new BusinessValidationException(
                                "OVERRIDE tenure fee has no matching product fee type: "
                                        + fee.getFeeType());
                    }
                    resolved.put(fee.getFeeType(), fromTenureFee(tenureFee, defaultCapitalized));
                }
                case EXCLUDE -> {
                    if (resolved.remove(fee.getFeeType()) == null) {
                        throw new BusinessValidationException(
                                "EXCLUDE tenure fee has no matching product fee type: "
                                        + fee.getFeeType());
                    }
                }
            }
        }

        return resolved;
    }

    private ResolvedFee fromProductFee(ProductFee productFee, boolean defaultCapitalized) {
        FeeEntity fee = productFee.getFee();
        BigDecimal configuredValue = switch (fee.getCalculationType()) {
            case FIXED -> productFee.getOverrideAmount() != null
                    ? productFee.getOverrideAmount()
                    : fee.getValue();
            case PERCENTAGE -> productFee.getOverrideRate() != null
                    ? productFee.getOverrideRate()
                    : fee.getValue();
            default -> fee.getValue();
        };

        boolean capitalized = productFee.getOverrideCapitalized() != null
                ? productFee.getOverrideCapitalized()
                : defaultCapitalized;

        return new ResolvedFee(fee, configuredValue, capitalized, "PRODUCT", null);
    }

    private ResolvedFee fromTenureFee(TenureFee tenureFee, boolean defaultCapitalized) {
        return new ResolvedFee(
                tenureFee.getFee(),
                tenureFee.getFee().getValue(),
                defaultCapitalized,
                "TENURE_" + tenureFee.getFeeResolutionMode(),
                tenureFee.getFeeResolutionMode());
    }

    private List<CalculatedFee> calculateFees(
            Iterable<ResolvedFee> resolvedFees,
            BigDecimal principal) {

        List<CalculatedFee> calculatedFees = new ArrayList<>();
        for (ResolvedFee resolvedFee : resolvedFees) {
            BigDecimal amount = calculateFeeAmount(resolvedFee, principal);
            boolean contingent = resolvedFee.fee().getFeeType() == FeeType.DAILY_FEE
                    || resolvedFee.fee().getFeeType() == FeeType.LATE_FEE;
            boolean deductedUpfront = !contingent
                    && resolvedFee.fee().getTiming() == FeeTiming.UPFRONT
                    && !resolvedFee.capitalized();
            boolean includedInTotalRepayable = !contingent && !deductedUpfront;

            calculatedFees.add(new CalculatedFee(
                    resolvedFee,
                    amount,
                    contingent,
                    deductedUpfront,
                    includedInTotalRepayable));
        }
        return calculatedFees;
    }

    private BigDecimal calculateFeeAmount(ResolvedFee resolvedFee, BigDecimal principal) {
        FeeEntity fee = resolvedFee.fee();

        return switch (fee.getCalculationType()) {
            case FIXED -> money(requiredAmount(resolvedFee.configuredValue(), "Fee value"));
            case PERCENTAGE -> money(principal.multiply(
                    requiredAmount(resolvedFee.configuredValue(), "Fee rate")));
            case TIERED -> calculateTieredFee(fee, principal);
            case HYBRID -> throw new BusinessValidationException(
                    "HYBRID fee calculation requires a defined hybrid formula");
        };
    }

    private BigDecimal calculateTieredFee(FeeEntity fee, BigDecimal principal) {
        List<FeeTiered> matchingTiers = fee.getTiers().stream()
                .filter(tier -> appliesTo(tier, principal))
                .sorted(Comparator.comparing(FeeTiered::getMinimumAmount))
                .toList();

        if (matchingTiers.size() != 1) {
            throw new BusinessValidationException(
                    "Expected exactly one matching tier for fee: " + fee.getId());
        }

        FeeTiered tier = matchingTiers.getFirst();
        return switch (tier.getTierCalculationType()) {
            case FIXED -> money(requiredAmount(tier.getTierAmount(), "Tier amount"));
            case PERCENTAGE -> money(principal.multiply(
                    requiredAmount(tier.getTierRate(), "Tier rate")));
            case HYBRID -> money(requiredAmount(tier.getTierAmount(), "Tier amount")
                    .add(principal.multiply(requiredAmount(tier.getTierRate(), "Tier rate"))));
            case TIERED -> throw new BusinessValidationException(
                    "A fee tier cannot use TIERED as its calculation type");
        };
    }

    private boolean appliesTo(FeeTiered tier, BigDecimal principal) {
        BigDecimal minimum = tier.getMinimumAmount() != null
                ? tier.getMinimumAmount()
                : BigDecimal.ZERO;
        boolean meetsMinimum = principal.compareTo(minimum) >= 0;
        boolean meetsMaximum = tier.getMaximumAmount() == null
                || principal.compareTo(tier.getMaximumAmount()) <= 0;
        return meetsMinimum && meetsMaximum;
    }

    private List<PricingInstallmentResponse> buildRepaymentPlan(
            ProductTenurePricingRequest request,
            TenureEntity tenure,
            BigDecimal principal,
            BigDecimal payableFees,
            LocalDate contractualMaturityDate) {

        if (tenure.getRepaymentStructure() == RepaymentStructure.BULLET) {
            LocalDate dueDate = resolveBillingDueDate(
                    contractualMaturityDate,
                    request.billingType(),
                    request.consolidatedDueDay());

            return List.of(new PricingInstallmentResponse(
                    1,
                    contractualMaturityDate,
                    dueDate,
                    money(principal),
                    money(payableFees),
                    money(principal.add(payableFees))));
        }

        int installmentCount = requiredInstallmentCount(tenure);
        int intervalValue = resolveInstallmentInterval(tenure, installmentCount);
        List<PricingInstallmentResponse> installments = new ArrayList<>();

        BigDecimal principalAllocated = BigDecimal.ZERO;
        BigDecimal feesAllocated = BigDecimal.ZERO;

        for (int installmentNumber = 1; installmentNumber <= installmentCount; installmentNumber++) {
            BigDecimal principalDue = installmentNumber == installmentCount
                    ? money(principal.subtract(principalAllocated))
                    : splitAmount(principal, installmentCount);
            BigDecimal feeDue = installmentNumber == installmentCount
                    ? money(payableFees.subtract(feesAllocated))
                    : splitAmount(payableFees, installmentCount);

            LocalDate contractualDueDate = addTerm(
                    request.pricingDate(),
                    intervalValue * installmentNumber,
                    tenure.getTenureType());
            LocalDate dueDate = resolveBillingDueDate(
                    contractualDueDate,
                    request.billingType(),
                    request.consolidatedDueDay());

            installments.add(new PricingInstallmentResponse(
                    installmentNumber,
                    contractualDueDate,
                    dueDate,
                    principalDue,
                    feeDue,
                    money(principalDue.add(feeDue))));

            principalAllocated = principalAllocated.add(principalDue);
            feesAllocated = feesAllocated.add(feeDue);
        }

        return installments;
    }

    private int requiredInstallmentCount(TenureEntity tenure) {
        if (tenure.getInstallmentCount() == null || tenure.getInstallmentCount() < 2) {
            throw new BusinessValidationException(
                    "INSTALLMENT repayment structure requires at least two installments");
        }
        return tenure.getInstallmentCount();
    }

    private int resolveInstallmentInterval(TenureEntity tenure, int installmentCount) {
        if (tenure.getTenureValue() % installmentCount != 0) {
            throw new BusinessValidationException(
                    "Tenure value must divide evenly by installment count");
        }
        return tenure.getTenureValue() / installmentCount;
    }

    private LocalDate resolveBillingDueDate(
            LocalDate contractualDueDate,
            BillingType billingType,
            Integer consolidatedDueDay) {

        if (billingType == BillingType.INDIVIDUAL) {
            return contractualDueDate;
        }

        YearMonth month = YearMonth.from(contractualDueDate);
        LocalDate candidate = billingDateInMonth(month, consolidatedDueDay);

        if (candidate.isBefore(contractualDueDate)) {
            candidate = billingDateInMonth(month.plusMonths(1), consolidatedDueDay);
        }

        return candidate;
    }

    private LocalDate billingDateInMonth(YearMonth month, int consolidatedDueDay) {
        return month.atDay(Math.min(consolidatedDueDay, month.lengthOfMonth()));
    }

    private LocalDate addTerm(LocalDate date, int value, TenureType tenureType) {
        return switch (tenureType) {
            case DAYS -> date.plusDays(value);
            case WEEKS -> date.plusWeeks(value);
            case MONTHS -> date.plusMonths(value);
            case YEARS -> date.plusYears(value);
            case DECADES -> date.plusYears(Math.multiplyExact(value, 10));
            case HOURS -> throw new BusinessValidationException(
                    "HOURS tenure is not supported by date-based pricing");
        };
    }

    private BigDecimal splitAmount(BigDecimal amount, int count) {
        return amount.divide(BigDecimal.valueOf(count), MONEY_SCALE, ROUNDING);
    }

    private BigDecimal requiredAmount(BigDecimal value, String fieldName) {
        if (value == null || value.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessValidationException(fieldName + " must be zero or greater");
        }
        return value;
    }

    private BigDecimal money(BigDecimal value) {
        return value.setScale(MONEY_SCALE, ROUNDING);
    }

    private static FeeRecurrence resolveRecurrence(FeeEntity fee) {
        if (fee.getRecurrence() != null) {
            return fee.getRecurrence();
        }
        return fee.getFeeType() == FeeType.DAILY_FEE
                ? FeeRecurrence.DAILY
                : FeeRecurrence.ONCE;
    }

    private record AmountRange(BigDecimal minimumAmount, BigDecimal maximumAmount) {
    }

    private record ResolvedFee(
            FeeEntity fee,
            BigDecimal configuredValue,
            boolean capitalized,
            String source,
            FeeResolutionMode resolutionMode) {
    }

    private record CalculatedFee(
            ResolvedFee resolvedFee,
            BigDecimal calculatedAmount,
            boolean contingent,
            boolean deductedUpfront,
            boolean includedInTotalRepayable) {

        private boolean capitalized() {
            return resolvedFee.capitalized()
                    && !contingent
                    && !deductedUpfront;
        }

        private ResolvedFeeResponse toResponse() {
            FeeEntity fee = resolvedFee.fee();
            return new ResolvedFeeResponse(
                    fee.getId(),
                    fee.getFeeType(),
                    fee.getCalculationType(),
                    fee.getTiming(),
                    resolvedFee.configuredValue(),
                    calculatedAmount,
                    fee.getTriggerDays(),
                    resolveRecurrence(fee),
                    capitalized(),
                    contingent,
                    includedInTotalRepayable,
                    resolvedFee.source(),
                    resolvedFee.resolutionMode());
        }
    }
}
