package com.tezzar.mkopo.light.loan.repayment;

import com.tezzar.mkopo.light.client.UserClient;
import com.tezzar.mkopo.light.exception.BusinessValidationException;
import com.tezzar.mkopo.light.limit.LoanLimitService;
import com.tezzar.mkopo.light.loan.account.LoanAccountChargeRepository;
import com.tezzar.mkopo.light.loan.account.LoanAccountRepository;
import com.tezzar.mkopo.light.loan.repayment.enums.PaymentProvider;
import com.tezzar.mkopo.light.loan.repayment.enums.RepaymentChannel;
import com.tezzar.mkopo.light.loan.repayment.request.AccountAllocationRequest;
import com.tezzar.mkopo.light.loan.repayment.request.PostRepaymentRequest;
import com.tezzar.mkopo.light.outbox.LifecycleOutboxWriter;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RepaymentServiceImplTest {
    @Test
    void rejectsConsolidatedPaymentWhoseChildAmountsDoNotEqualPaymentAmount() {
        ProviderPaymentRepository providerPaymentRepository = mock(ProviderPaymentRepository.class);
        when(providerPaymentRepository.existsByProviderReference("provider-ref")).thenReturn(false);
        RepaymentServiceImpl service = new RepaymentServiceImpl(
                mock(RepaymentRepository.class), providerPaymentRepository, mock(LoanAccountRepository.class),
                mock(LoanAccountChargeRepository.class), mock(LoanLimitService.class), mock(UserClient.class),
                Clock.fixed(LocalDateTime.of(2026, 1, 1, 12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC),
                mock(LifecycleOutboxWriter.class));
        PostRepaymentRequest request = new PostRepaymentRequest(null, "customer-1",
                List.of(new AccountAllocationRequest("account-1", new BigDecimal("9.0000"))), new BigDecimal("10.0000"),
                RepaymentChannel.ONLINE, PaymentProvider.INTERNAL, "provider-ref", LocalDateTime.now(), null);

        assertThrows(BusinessValidationException.class, () -> service.post(request));
    }
}
