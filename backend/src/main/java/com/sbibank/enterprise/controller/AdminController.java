package com.sbibank.enterprise.controller;

import com.sbibank.enterprise.dto.AccountDtos;
import com.sbibank.enterprise.dto.AdminDtos;
import com.sbibank.enterprise.dto.TransactionDtos;
import com.sbibank.enterprise.model.AuditLog;
import com.sbibank.enterprise.service.AdminService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/stats")
    public ResponseEntity<AdminDtos.AdminDashboardStatsDto> getStats() {
        return ResponseEntity.ok(adminService.getDashboardStats());
    }

    @GetMapping("/customers")
    public ResponseEntity<List<Map<String, Object>>> getCustomers(@RequestParam(required = false) String query) {
        return ResponseEntity.ok(adminService.searchCustomers(query));
    }

    @PatchMapping("/accounts/{id}/freeze")
    public ResponseEntity<AccountDtos.AccountDto> freezeAccount(
            @PathVariable Long id,
            @RequestBody(required = false) AdminDtos.AccountStatusUpdateRequest request,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest httpRequest) {
        String reason = request != null && request.getReason() != null ? request.getReason() : "Administrative Compliance Review";
        return ResponseEntity.ok(adminService.freezeAccount(id, reason, userDetails.getUsername(), httpRequest.getRemoteAddr()));
    }

    @PatchMapping("/accounts/{id}/unfreeze")
    public ResponseEntity<AccountDtos.AccountDto> unfreezeAccount(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(adminService.unfreezeAccount(id, userDetails.getUsername(), httpRequest.getRemoteAddr()));
    }

    @GetMapping("/transactions")
    public ResponseEntity<Page<TransactionDtos.TransactionDto>> getTransactions(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminService.searchTransactions(type, status, query, page, size));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<Page<AuditLog>> getAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return ResponseEntity.ok(adminService.getAuditLogs(page, size));
    }
}
