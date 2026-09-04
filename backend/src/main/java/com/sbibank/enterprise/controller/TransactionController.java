package com.sbibank.enterprise.controller;

import com.sbibank.enterprise.dto.TransactionDtos;
import com.sbibank.enterprise.service.TransactionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping("/transfer")
    public ResponseEntity<TransactionDtos.TransferResponse> transfer(
            @Valid @RequestBody TransactionDtos.TransferRequest request,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest httpRequest) {
        String ip = httpRequest.getRemoteAddr();
        return ResponseEntity.ok(transactionService.executeTransfer(request, userDetails.getUsername(), ip));
    }

    @GetMapping("/recent")
    public ResponseEntity<List<TransactionDtos.TransactionDto>> getRecentTransactions(
            @RequestParam(defaultValue = "10") int limit,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(transactionService.getRecentTransactions(userDetails.getUsername(), limit));
    }

    @GetMapping("/account/{accountId}")
    public ResponseEntity<Page<TransactionDtos.TransactionDto>> getAccountTransactions(
            @PathVariable Long accountId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(transactionService.getAccountTransactions(accountId, page, size, userDetails.getUsername()));
    }
}
