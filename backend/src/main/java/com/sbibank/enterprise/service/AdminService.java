package com.sbibank.enterprise.service;

import com.sbibank.enterprise.dto.AccountDtos;
import com.sbibank.enterprise.dto.AdminDtos;
import com.sbibank.enterprise.dto.TransactionDtos;
import com.sbibank.enterprise.exception.ResourceNotFoundException;
import com.sbibank.enterprise.model.*;
import com.sbibank.enterprise.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AdminService {

    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final TransactionService transactionService;

    public AdminService(
            AccountRepository accountRepository,
            CustomerRepository customerRepository,
            UserRepository userRepository,
            TransactionRepository transactionRepository,
            AuditLogRepository auditLogRepository,
            AuditService auditService,
            NotificationService notificationService,
            TransactionService transactionService) {
        this.accountRepository = accountRepository;
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.auditLogRepository = auditLogRepository;
        this.auditService = auditService;
        this.notificationService = notificationService;
        this.transactionService = transactionService;
    }

    @Transactional(readOnly = true)
    public AdminDtos.AdminDashboardStatsDto getDashboardStats() {
        AdminDtos.AdminDashboardStatsDto stats = new AdminDtos.AdminDashboardStatsDto();

        BigDecimal totalDeposits = accountRepository.getTotalBankDeposits();
        stats.setTotalDeposits(totalDeposits != null ? totalDeposits : BigDecimal.ZERO);

        stats.setTotalCustomers(customerRepository.count());
        stats.setTotalAccounts(accountRepository.count());
        stats.setActiveAccounts(accountRepository.countByStatus(AccountStatus.ACTIVE));
        stats.setFrozenAccounts(accountRepository.countByStatus(AccountStatus.FROZEN));

        LocalDateTime startOfDay = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0);
        stats.setDailyTransactionsCount(transactionRepository.countTransactionsSince(startOfDay));
        stats.setDailyTransactionVolume(transactionRepository.getTotalVolumeSince(startOfDay));
        stats.setSystemStatus("HEALTHY / ALL SERVICES OPERATIONAL");

        // Flag transactions >= ₹50,000 for compliance monitoring
        List<Transaction> flagged = transactionRepository.findSuspiciousTransactions(
                new BigDecimal("50000.00"), PageRequest.of(0, 10));
        stats.setRecentFlaggedTransactions(
                flagged.stream().map(t -> transactionService.mapToTransactionDto(t, -1L)).collect(Collectors.toList())
        );

        return stats;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> searchCustomers(String query) {
        List<Customer> customers;
        if (query != null && !query.trim().isEmpty()) {
            customers = customerRepository.searchCustomers(query.trim());
        } else {
            customers = customerRepository.findAll();
        }

        return customers.stream().map(c -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", c.getId());
            map.put("customerId", c.getCustomerId());
            map.put("name", c.getFirstName() + " " + c.getLastName());
            map.put("email", c.getUser().getEmail());
            map.put("phone", c.getUser().getPhone());
            map.put("pan", c.getPanNumber());
            map.put("aadhaar", c.getAadhaarMasked());
            map.put("city", c.getCity());
            map.put("state", c.getState());
            map.put("kycStatus", c.getKycStatus());
            map.put("createdAt", c.getCreatedAt());

            List<Account> accounts = accountRepository.findByCustomer(c);
            BigDecimal balance = accounts.stream().map(Account::getBalance).reduce(BigDecimal.ZERO, BigDecimal::add);
            map.put("totalBalance", balance);
            map.put("accountsCount", accounts.size());
            map.put("accounts", accounts.stream().map(a -> {
                Map<String, Object> accMap = new HashMap<>();
                accMap.put("id", a.getId());
                accMap.put("accountNumber", a.getAccountNumber());
                accMap.put("accountType", a.getAccountType().name());
                accMap.put("balance", a.getBalance());
                accMap.put("status", a.getStatus().name());
                return accMap;
            }).collect(Collectors.toList()));

            return map;
        }).collect(Collectors.toList());
    }

    @Transactional
    public AccountDtos.AccountDto freezeAccount(Long accountId, String reason, String adminUsername, String ipAddress) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found: " + accountId));

        account.setStatus(AccountStatus.FROZEN);
        account = accountRepository.save(account);

        auditService.log(adminUsername, "FREEZE_ACCOUNT", "Account " + account.getAccountNumber() + " frozen by admin. Reason: " + reason, ipAddress, "SUCCESS");
        notificationService.createNotification(account.getCustomer().getUser(), "Account Frozen Notice",
                "Your account " + account.getAccountNumber() + " has been temporarily frozen for administrative review. Reason: " + reason,
                NotificationType.ACCOUNT);

        return mapToAccountDto(account);
    }

    @Transactional
    public AccountDtos.AccountDto unfreezeAccount(Long accountId, String adminUsername, String ipAddress) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found: " + accountId));

        account.setStatus(AccountStatus.ACTIVE);
        account = accountRepository.save(account);

        auditService.log(adminUsername, "UNFREEZE_ACCOUNT", "Account " + account.getAccountNumber() + " unfrozen by admin.", ipAddress, "SUCCESS");
        notificationService.createNotification(account.getCustomer().getUser(), "Account Reactivated",
                "Your account " + account.getAccountNumber() + " has been restored to ACTIVE status.",
                NotificationType.ACCOUNT);

        return mapToAccountDto(account);
    }

    @Transactional(readOnly = true)
    public Page<TransactionDtos.TransactionDto> searchTransactions(String typeStr, String statusStr, String query, int page, int size) {
        TransactionType type = null;
        if (typeStr != null && !typeStr.isBlank() && !"ALL".equalsIgnoreCase(typeStr)) {
            try { type = TransactionType.valueOf(typeStr.toUpperCase()); } catch (Exception ignored) {}
        }

        TransactionStatus status = null;
        if (statusStr != null && !statusStr.isBlank() && !"ALL".equalsIgnoreCase(statusStr)) {
            try { status = TransactionStatus.valueOf(statusStr.toUpperCase()); } catch (Exception ignored) {}
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return transactionRepository.searchAdminTransactions(type, status, query != null && !query.isBlank() ? query : null, pageable)
                .map(t -> transactionService.mapToTransactionDto(t, -1L));
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> getAuditLogs(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "timestamp"));
        return auditLogRepository.findAllByOrderByTimestampDesc(pageable);
    }

    private AccountDtos.AccountDto mapToAccountDto(Account a) {
        AccountDtos.AccountDto dto = new AccountDtos.AccountDto();
        dto.setId(a.getId());
        dto.setAccountNumber(a.getAccountNumber());
        dto.setAccountType(a.getAccountType().name());
        dto.setBalance(a.getBalance());
        dto.setCurrency(a.getCurrency());
        dto.setIfscCode(a.getIfscCode());
        dto.setBranchName(a.getBranchName());
        dto.setStatus(a.getStatus().name());
        dto.setDailyTransferLimit(a.getDailyTransferLimit());
        dto.setCreatedAt(a.getCreatedAt());
        if (a.getCustomer() != null) {
            dto.setCustomerName(a.getCustomer().getFirstName() + " " + a.getCustomer().getLastName());
            dto.setCustomerId(a.getCustomer().getCustomerId());
        }
        return dto;
    }
}
