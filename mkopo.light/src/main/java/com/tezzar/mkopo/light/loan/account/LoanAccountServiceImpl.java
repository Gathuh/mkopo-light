package com.tezzar.mkopo.light.loan.account;

import com.tezzar.mkopo.light.exception.ResourceNotFoundException;
import com.tezzar.mkopo.light.loan.account.response.DisbursementResponse;
import com.tezzar.mkopo.light.loan.account.response.LoanAccountResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class LoanAccountServiceImpl implements LoanAccountService {

    private final LoanAccountRepository loanAccountRepository;
    private final DisbursementRepository disbursementRepository;

    @Override
    @Transactional(readOnly = true)
    public LoanAccountResponse findById(String id) {
        return toResponse(getAccountOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public LoanAccountResponse findByApplicationId(String applicationId) {
        LoanAccount account = loanAccountRepository.findByApplicationId(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Loan account for application", applicationId));
        return toResponse(account);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LoanAccountResponse> findByCustomerId(String customerId) {
        return loanAccountRepository.findByCustomerIdOrderByDisbursedAtDesc(customerId).stream()
                .map(this::toResponse)
                .toList();
    }

    private LoanAccountResponse toResponse(LoanAccount account) {
        DisbursementResponse disbursement = disbursementRepository
                .findByLoanAccountId(account.getId())
                .map(DisbursementResponse::fromEntity)
                .orElse(null);
        return LoanAccountResponse.fromEntity(account, disbursement);
    }

    private LoanAccount getAccountOrThrow(String id) {
        return loanAccountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Loan account", id));
    }
}
