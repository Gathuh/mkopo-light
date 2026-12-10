package com.tezzar.mkopo.light.loan.account;

import com.tezzar.mkopo.light.loan.account.response.LoanAccountChargeResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class LoanAccountChargeServiceImpl implements LoanAccountChargeService {

    private final LoanAccountChargeRepository loanAccountChargeRepository;

    @Override
    @Transactional(readOnly = true)
    public List<LoanAccountChargeResponse> findByLoanAccountId(String loanAccountId) {
        return loanAccountChargeRepository.findByLoanAccountIdOrderByChargeDateAsc(loanAccountId).stream()
                .map(LoanAccountChargeResponse::fromEntity)
                .toList();
    }
}
