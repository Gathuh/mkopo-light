package com.tezzar.mkopo.light.loan.repayment.response;

import com.tezzar.mkopo.light.loan.repayment.RepaymentAllocation;
import com.tezzar.mkopo.light.loan.repayment.enums.RepaymentAllocationType;

import java.math.BigDecimal;

public record RepaymentAllocationResponse(
        String installmentId,
        String chargeId,
        RepaymentAllocationType allocationType,
        BigDecimal amount
) {
    public static RepaymentAllocationResponse fromEntity(RepaymentAllocation allocation) {
        return new RepaymentAllocationResponse(
                allocation.getInstallmentId(),
                allocation.getChargeId(),
                allocation.getAllocationType(),
                allocation.getAmount()
        );
    }
}
