package com.tezzar.mkopo.light.loan.application.response;

import com.tezzar.mkopo.light.loan.application.LoanApplication;
import org.springframework.data.domain.Page;

import java.util.List;

public record LoanApplicationPageResponse(
        List<LoanApplicationResponse> content,
        int pageNumber,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last,
        String sort,
        String direction
) {
    public static LoanApplicationPageResponse fromPage(
            Page<LoanApplication> page,
            String sort,
            String direction) {
        return new LoanApplicationPageResponse(
                page.getContent().stream()
                        .map(LoanApplicationResponse::fromEntity)
                        .toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast(),
                sort,
                direction
        );
    }
}
