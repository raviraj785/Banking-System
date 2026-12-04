package com.sbibank.enterprise.controller;

import com.sbibank.enterprise.dto.EmployeeDtos;
import com.sbibank.enterprise.dto.TransactionDtos;
import com.sbibank.enterprise.model.Customer;
import com.sbibank.enterprise.service.EmployeeService;
import com.sbibank.enterprise.service.FinancialRequests;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/employees")
@PreAuthorize("hasAnyRole('BANK_EMPLOYEE', 'ADMIN')")
public class EmployeeController {

    private final EmployeeService employeeService;

    private final FinancialRequests financialRequests;
    public EmployeeController(FinancialRequests financialRequests, EmployeeService employeeService) {
        this.financialRequests = financialRequests;
        this.employeeService = employeeService;
    }

    @GetMapping("/kyc/pending")
    public ResponseEntity<List<EmployeeDtos.KycApplication>> getPendingKyc() {
        return ResponseEntity.ok(employeeService.getPendingKycApplications().stream().map(EmployeeController::kycApplication).toList());
    }

    @PostMapping("/kyc/{id}/verify")
    public ResponseEntity<EmployeeDtos.KycApplication> verifyKyc(
            @PathVariable Long id,
            @Valid @RequestBody EmployeeDtos.KycVerificationRequest request,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(kycApplication(employeeService.updateKycStatus(id, request, userDetails.getUsername(), httpRequest.getRemoteAddr())));
    }

    private static EmployeeDtos.KycApplication kycApplication(Customer customer) {
        return new EmployeeDtos.KycApplication(customer.getId(), customer.getCustomerId(), customer.getFirstName(),
                customer.getLastName(), customer.getKycStatus());
    }

    @PostMapping("/cash/teller-process")
    public ResponseEntity<TransactionDtos.TransferResponse> processCash(
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            @Valid @RequestBody EmployeeDtos.CashTransactionRequest request,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(financialRequests.execute(userDetails.getUsername(), "teller", key, request, TransactionDtos.TransferResponse.class,
                () -> employeeService.processTellerCashTransaction(request, userDetails.getUsername(), httpRequest.getRemoteAddr())));
    }
}
