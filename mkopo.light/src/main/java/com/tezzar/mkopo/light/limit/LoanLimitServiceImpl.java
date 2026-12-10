package com.tezzar.mkopo.light.limit;

import com.tezzar.mkopo.light.client.CustomerProfileClient;
import com.tezzar.mkopo.light.client.UserClient;
import com.tezzar.mkopo.light.client.dto.UserResponse;
import com.tezzar.mkopo.light.client.dto.UserRole;
import com.tezzar.mkopo.light.client.dto.UserStatus;
import com.tezzar.mkopo.light.exception.BusinessValidationException;
import com.tezzar.mkopo.light.exception.DuplicateResourceException;
import com.tezzar.mkopo.light.exception.ResourceNotFoundException;
import com.tezzar.mkopo.light.limit.request.CreateLoanLimitRequest;
import com.tezzar.mkopo.light.limit.request.UpdateLoanLimitRequest;
import com.tezzar.mkopo.light.limit.response.LoanLimitResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class LoanLimitServiceImpl implements LoanLimitService {

    private final LoanLimitRepository loanLimitRepository;
    private final CustomerProfileClient customerProfileClient;

    @Override
    @Transactional
    public LoanLimitResponse createLimit(CreateLoanLimitRequest request) {
        validateActiveCustomer(request.customerId());

        if (loanLimitRepository.existsByCustomerId(request.customerId())) {
            throw new DuplicateResourceException("Loan limit", "customerId", request.customerId());
        }

        LoanLimit limit = LoanLimit.builder()
                .customerId(request.customerId())
                .approvedLimit(request.approvedLimit())
                .notes(request.notes())
                .build();

        return LoanLimitResponse.fromEntity(loanLimitRepository.save(limit));
    }

    @Override
    @Transactional(readOnly = true)
    public LoanLimitResponse findByCustomerId(String customerId) {
        return LoanLimitResponse.fromEntity(getLimitOrThrow(customerId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<LoanLimitResponse> findAll() {
        return loanLimitRepository.findAll().stream()
                .map(LoanLimitResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional
    public LoanLimitResponse updateLimit(String customerId, UpdateLoanLimitRequest request) {
        LoanLimit limit = getLimitOrThrow(customerId);

        if (request.version() != null && !Objects.equals(request.version(), limit.getVersion())) {
            throw new BusinessValidationException(
                    "Loan limit version is stale. Refresh the limit and retry the update.");
        }

        limit.updateApprovedLimit(request.approvedLimit());
        limit.setNotes(request.notes());

        return LoanLimitResponse.fromEntity(loanLimitRepository.save(limit));
    }

    @Override
    @Transactional
    public void reserveExposure(String customerId, BigDecimal amount) {
        LoanLimit limit = getLimitForUpdateOrThrow(customerId);
        limit.reserve(amount);
        loanLimitRepository.save(limit);
    }

    @Override
    @Transactional
    public void releaseReservedExposure(String customerId, BigDecimal amount) {
        LoanLimit limit = getLimitForUpdateOrThrow(customerId);
        limit.releaseReservation(amount);
        loanLimitRepository.save(limit);
    }

    @Override
    @Transactional
    public void convertReservedToUtilized(String customerId, BigDecimal amount) {
        LoanLimit limit = getLimitForUpdateOrThrow(customerId);
        limit.utilizeReserved(amount);
        loanLimitRepository.save(limit);
    }

    @Override
    @Transactional
    public void reduceUtilizedExposure(String customerId, BigDecimal amount) {
        LoanLimit limit = getLimitForUpdateOrThrow(customerId);
        limit.reduceUtilized(amount);
        loanLimitRepository.save(limit);
    }

    @Override
    @Transactional(readOnly = true)
    public void validateSufficientLimit(String customerId, BigDecimal requestedAmount) {
        LoanLimit limit = getLimitOrThrow(customerId);

        if (requestedAmount == null || requestedAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessValidationException("Requested amount must be greater than zero");
        }
        if (requestedAmount.compareTo(limit.getAvailableLimit()) > 0) {
            throw new BusinessValidationException(
                    "Requested amount " + requestedAmount
                            + " exceeds available limit " + limit.getAvailableLimit());
        }
    }

    private void validateActiveCustomer(String customerId) {
        var customer = customerProfileClient.getProfile(customerId).result();
        if (customer == null) {
            throw new ResourceNotFoundException("User", customerId);
        }


    }

    private LoanLimit getLimitForUpdateOrThrow(String customerId) {
        return loanLimitRepository.findByCustomerIdForUpdate(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan limit", customerId));
    }

    private LoanLimit getLimitOrThrow(String customerId) {
        return loanLimitRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan limit", customerId));
    }
}
