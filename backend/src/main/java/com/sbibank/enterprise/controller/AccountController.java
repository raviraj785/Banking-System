package com.sbibank.enterprise.controller;

import com.sbibank.enterprise.dto.AccountDtos;
import com.sbibank.enterprise.service.AccountService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/my-accounts")
    public ResponseEntity<List<AccountDtos.AccountDto>> getMyAccounts(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(accountService.getMyAccounts(userDetails.getUsername()));
    }

    @GetMapping("/summary")
    public ResponseEntity<AccountDtos.AccountSummaryDto> getAccountSummary(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(accountService.getAccountSummary(userDetails.getUsername()));
    }

    @GetMapping("/{accountNumber}")
    public ResponseEntity<AccountDtos.AccountDto> getAccountByNumber(
            @PathVariable String accountNumber,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(accountService.getAccountByNumber(accountNumber, userDetails.getUsername()));
    }
}
