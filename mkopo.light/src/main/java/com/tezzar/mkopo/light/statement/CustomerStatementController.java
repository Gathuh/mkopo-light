package com.tezzar.mkopo.light.statement;

import com.tezzar.mkopo.light.controllerresponse.MessageAndResultResponse;
import com.tezzar.mkopo.light.statement.response.CustomerStatementResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/mkopo/customer-statements")
@RequiredArgsConstructor
public class CustomerStatementController {
    private final CustomerStatementService statementService;
    @GetMapping("/customer/{customerId}")
    public ResponseEntity<MessageAndResultResponse<List<CustomerStatementResponse>>> findByCustomer(@PathVariable String customerId) {
        return ResponseEntity.ok(MessageAndResultResponse.success(statementService.findByCustomerId(customerId), "Customer statements retrieved successfully"));
    }
    @GetMapping("/customer/{customerId}/cycle")
    public ResponseEntity<MessageAndResultResponse<CustomerStatementResponse>> findByCycle(@PathVariable String customerId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate cycleStart,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate cycleEnd) {
        return ResponseEntity.ok(MessageAndResultResponse.success(statementService.findByCustomerIdAndCycle(customerId, cycleStart, cycleEnd), "Customer statement retrieved successfully"));
    }
}
