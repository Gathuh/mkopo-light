package com.tezzar.mkopo.light.loan.repayment.response;

import com.tezzar.mkopo.light.loan.repayment.ProviderPayment;
import com.tezzar.mkopo.light.loan.repayment.enums.PaymentProvider;
import com.tezzar.mkopo.light.loan.repayment.enums.RepaymentChannel;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ProviderPaymentResponse(
        String id, String customerId, BigDecimal amount, RepaymentChannel channel,
        PaymentProvider provider, String providerReference, String receivedByUserId,
        LocalDateTime paidAt, LocalDateTime recordedAt, List<RepaymentResponse> repayments) {
    public static ProviderPaymentResponse fromEntity(ProviderPayment payment, List<RepaymentResponse> repayments) {
        return new ProviderPaymentResponse(payment.getId(), payment.getCustomerId(), payment.getAmount(),
                payment.getChannel(), payment.getProvider(), payment.getProviderReference(),
                payment.getReceivedByUserId(), payment.getPaidAt(), payment.getRecordedAt(), repayments);
    }
}
