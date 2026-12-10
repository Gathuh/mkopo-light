package com.tezzar.mkopo.light.loan.repayment.response;

import com.tezzar.mkopo.light.loan.repayment.RepaymentAllocation;
import com.tezzar.mkopo.light.loan.repayment.enums.RepaymentAllocationType;

import java.math.BigDecimal;

public record RepaymentAllocationResponse(
        String installmentId,
        RepaymentAllocationType allocationType,
        BigDecimal amount
) {
    public static RepaymentAllocationResponse fromEntity(RepaymentAllocation allocation) {
        return new RepaymentAllocationResponse(
                allocation.getInstallmentId(),
                allocation.getAllocationType(),
                allocation.getAmount()
        );
    }
}
