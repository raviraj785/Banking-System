package com.sbibank.enterprise.service;

import com.sbibank.enterprise.dto.AccountDtos;
import com.sbibank.enterprise.exception.ResourceNotFoundException;
import com.sbibank.enterprise.exception.UnauthorizedOperationException;
import com.sbibank.enterprise.model.*;
import com.sbibank.enterprise.repository.AccountRepository;
import com.sbibank.enterprise.repository.CustomerRepository;
import com.sbibank.enterprise.repository.TransactionRepository;
import com.sbibank.enterprise.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;

    public AccountService(
            AccountRepository accountRepository,
            CustomerRepository customerRepository,
            UserRepository userRepository,
            TransactionRepository transactionRepository) {
        this.accountRepository = accountRepository;
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional(readOnly = true)
    public List<AccountDtos.AccountDto> getMyAccounts(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        Customer customer = customerRepository.findByUser(user)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found for user: " + username));

        return accountRepository.findByCustomer(customer).stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public AccountDtos.AccountSummaryDto getAccountSummary(String username) {
        List<AccountDtos.AccountDto> accounts = getMyAccounts(username);
        AccountDtos.AccountSummaryDto summary = new AccountDtos.AccountSummaryDto();
        summary.setAccounts(accounts);
        summary.setTotalAccounts(accounts.size());

        BigDecimal total = BigDecimal.ZERO;
        BigDecimal savings = BigDecimal.ZERO;
        BigDecimal current = BigDecimal.ZERO;

        for (AccountDtos.AccountDto acc : accounts) {
            total = total.add(acc.getBalance());
            if ("SAVINGS".equalsIgnoreCase(acc.getAccountType())) {
                savings = savings.add(acc.getBalance());
            } else if ("CURRENT".equalsIgnoreCase(acc.getAccountType())) {
                current = current.add(acc.getBalance());
            }
        }

        summary.setTotalBalance(total);
        summary.setTotalSavings(savings);
        summary.setTotalCurrent(current);

        // Compute 30-day monthly inflow & outflow
        List<Long> accountIds = accounts.stream().map(AccountDtos.AccountDto::getId).collect(Collectors.toList());
        if (!accountIds.isEmpty()) {
            LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);
            BigDecimal inflow = transactionRepository.getTotalCreditsSince(accountIds, thirtyDaysAgo);
            BigDecimal outflow = transactionRepository.getTotalDebitsSince(accountIds, thirtyDaysAgo);
            summary.setMonthlyInflow(inflow != null ? inflow : BigDecimal.ZERO);
            summary.setMonthlyOutflow(outflow != null ? outflow : BigDecimal.ZERO);
        } else {
            summary.setMonthlyInflow(BigDecimal.ZERO);
            summary.setMonthlyOutflow(BigDecimal.ZERO);
        }

        return summary;
    }

    @Transactional(readOnly = true)
    public AccountDtos.AccountDto getAccountByNumber(String accountNumber, String username) {
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found with number: " + accountNumber));

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        // Allow owner or bank staff/admin
        if (user.getRole() == Role.ROLE_CUSTOMER) {
            Customer customer = customerRepository.findByUser(user)
                    .orElseThrow(() -> new UnauthorizedOperationException("Unauthorized customer access"));
            if (!account.getCustomer().getId().equals(customer.getId())) {
                throw new UnauthorizedOperationException("Access denied: You do not own this account.");
            }
        }

        return mapToDto(account);
    }

    public AccountDtos.AccountDto mapToDto(Account a) {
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
