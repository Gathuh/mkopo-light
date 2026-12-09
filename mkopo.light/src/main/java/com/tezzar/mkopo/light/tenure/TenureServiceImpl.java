package com.tezzar.mkopo.light.tenure;

import com.tezzar.mkopo.light.exception.BusinessValidationException;
import com.tezzar.mkopo.light.exception.ResourceNotFoundException;
import com.tezzar.mkopo.light.fees.FeeEntity;
import com.tezzar.mkopo.light.fees.FeeService;
import com.tezzar.mkopo.light.fees.enums.FeeStatus;
import com.tezzar.mkopo.light.jointables.TenureFee;
import com.tezzar.mkopo.light.jointables.request.FeeAssignments;
import com.tezzar.mkopo.light.tenure.enums.TenureStatus;
import com.tezzar.mkopo.light.tenure.request.TenureRequest;
import com.tezzar.mkopo.light.tenure.request.UpdateTenureRequest;
import com.tezzar.mkopo.light.tenure.response.TenureFeeResponse;
import com.tezzar.mkopo.light.tenure.response.TenureResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TenureServiceImpl implements TenureService {

    private final TenureRepository tenureRepository;
    private final FeeService feeService;

    @Override
    @Transactional
    public TenureResponse createTenure(TenureRequest request) {
        TenureEntity tenure = TenureRequest.fromRequestToEntity(request);
        tenure.setTenureFees(buildTenureFees(tenure, request.feeAssignments()));

        return TenureResponse.fromEntity(tenureRepository.save(tenure));
    }

    @Override
    @Transactional(readOnly = true)
    public TenureResponse findById(String id) {
        return TenureResponse.fromEntity(getTenureOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TenureResponse> findAll() {
        return tenureRepository.findByStatusNot(TenureStatus.DELETED)
                .stream()
                .map(TenureResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional
    public TenureResponse updateTenure(String id, UpdateTenureRequest request) {
        TenureEntity tenure = getTenureOrThrow(id);

        tenure.setTenureValue(request.tenureValue());
        tenure.setTenureType(request.tenureType());
        tenure.setRepaymentStructure(request.repaymentStructure());
        tenure.setInstallmentCount(request.installmentCount());
        tenure.setCapitalized(request.capitalized());
        tenure.setMinimumProductAmount(request.minimumProductAmount());
        tenure.setMaximumProductAmount(request.maximumProductAmount());

        if (request.feeAssignments() != null) {
            synchronizeTenureFees(tenure, request.feeAssignments());
        }

        return TenureResponse.fromEntity(tenureRepository.save(tenure));
    }

    @Override
    @Transactional
    public void softDelete(String id) {
        TenureEntity tenure = getTenureOrThrow(id);
        tenure.setStatus(TenureStatus.DELETED);
        tenureRepository.save(tenure);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TenureEntity> findAllByIds(List<String> ids) {
        return tenureRepository.findAllByIdIn(ids);
    }

    @Override
    @Transactional(readOnly = true)
    public TenureEntity findEntityById(String id) {
        return getTenureOrThrow(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TenureFeeResponse> getFeesByTenure(String tenureId) {
        return getTenureOrThrow(tenureId).getTenureFees()
                .stream()
                .map(TenureFeeResponse::fromEntity)
                .toList();
    }

    private List<TenureFee> buildTenureFees(
            TenureEntity tenure,
            List<FeeAssignments> feeAssignments) {

        List<TenureFee> tenureFees = new ArrayList<>();

        if (feeAssignments == null || feeAssignments.isEmpty()) {
            return tenureFees;
        }

        List<String> requestedFeeIds = feeAssignments.stream()
                .map(FeeAssignments::feeId)
                .toList();

        Set<String> uniqueFeeIds = new LinkedHashSet<>(requestedFeeIds);
        if (uniqueFeeIds.size() != requestedFeeIds.size()) {
            throw new BusinessValidationException(
                    "A fee can only be assigned once to a tenure");
        }

        Map<String, FeeEntity> feesById = feeService
                .findAllByIds(new ArrayList<>(uniqueFeeIds))
                .stream()
                .collect(Collectors.toMap(FeeEntity::getId, Function.identity()));

        Set<String> missingFeeIds = new LinkedHashSet<>(uniqueFeeIds);
        missingFeeIds.removeAll(feesById.keySet());
        if (!missingFeeIds.isEmpty()) {
            throw new ResourceNotFoundException(
                    "Fee",
                    String.join(", ", missingFeeIds));
        }

        for (FeeAssignments assignment : feeAssignments) {
            FeeEntity fee = feesById.get(assignment.feeId());

            if (fee.getStatus() == FeeStatus.DELETED) {
                throw new BusinessValidationException(
                        "Deleted fee cannot be assigned to a tenure: " + fee.getId());
            }

            tenureFees.add(TenureFee.builder()
                    .tenure(tenure)
                    .fee(fee)
                    .feeResolutionMode(assignment.feeResolutionMode())
                    .build());
        }

        return tenureFees;
    }

    private void synchronizeTenureFees(
            TenureEntity tenure,
            List<FeeAssignments> feeAssignments) {

        List<TenureFee> requestedMappings = buildTenureFees(tenure, feeAssignments);

        Map<String, TenureFee> existingByFeeId = tenure.getTenureFees().stream()
                .collect(Collectors.toMap(
                        tenureFee -> tenureFee.getFee().getId(),
                        Function.identity()));

        Set<String> requestedFeeIds = requestedMappings.stream()
                .map(tenureFee -> tenureFee.getFee().getId())
                .collect(Collectors.toSet());

        tenure.getTenureFees().removeIf(
                tenureFee -> !requestedFeeIds.contains(tenureFee.getFee().getId()));

        for (TenureFee requestedMapping : requestedMappings) {
            String feeId = requestedMapping.getFee().getId();
            TenureFee existingMapping = existingByFeeId.get(feeId);

            if (existingMapping == null) {
                tenure.getTenureFees().add(requestedMapping);
            } else {
                existingMapping.setFeeResolutionMode(
                        requestedMapping.getFeeResolutionMode());
            }
        }
    }

    private TenureEntity getTenureOrThrow(String id) {
        return tenureRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tenure", id));
    }
}
