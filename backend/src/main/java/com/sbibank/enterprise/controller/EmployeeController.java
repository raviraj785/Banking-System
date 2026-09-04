package com.sbibank.enterprise.controller;

import com.sbibank.enterprise.dto.EmployeeDtos;
import com.sbibank.enterprise.dto.TransactionDtos;
import com.sbibank.enterprise.model.Customer;
import com.sbibank.enterprise.service.EmployeeService;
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

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @GetMapping("/kyc/pending")
    public ResponseEntity<List<Customer>> getPendingKyc() {
        return ResponseEntity.ok(employeeService.getPendingKycApplications());
    }

    @PostMapping("/kyc/{id}/verify")
    public ResponseEntity<Customer> verifyKyc(
            @PathVariable Long id,
            @Valid @RequestBody EmployeeDtos.KycVerificationRequest request,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(employeeService.updateKycStatus(id, request, userDetails.getUsername(), httpRequest.getRemoteAddr()));
    }

    @PostMapping("/cash/teller-process")
    public ResponseEntity<TransactionDtos.TransferResponse> processCash(
            @Valid @RequestBody EmployeeDtos.CashTransactionRequest request,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(employeeService.processTellerCashTransaction(request, userDetails.getUsername(), httpRequest.getRemoteAddr()));
    }
}
