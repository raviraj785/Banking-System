package com.sbibank.enterprise.service;

import com.sbibank.enterprise.dto.EmployeeDtos;
import com.sbibank.enterprise.dto.TransactionDtos;
import com.sbibank.enterprise.exception.AccountFrozenException;
import com.sbibank.enterprise.exception.BankingException;
import com.sbibank.enterprise.exception.InsufficientBalanceException;
import com.sbibank.enterprise.exception.ResourceNotFoundException;
import com.sbibank.enterprise.model.*;
import com.sbibank.enterprise.repository.AccountRepository;
import com.sbibank.enterprise.repository.CustomerRepository;
import com.sbibank.enterprise.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class EmployeeService {

    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;


    public EmployeeService(
            CustomerRepository customerRepository,
            AccountRepository accountRepository,
            TransactionRepository transactionRepository,
            AuditService auditService,
            NotificationService notificationService) {
        this.customerRepository = customerRepository;
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<Customer> getPendingKycApplications() {
        return customerRepository.findByKycStatus("PENDING");
    }

    @Transactional
    public Customer updateKycStatus(Long customerId, EmployeeDtos.KycVerificationRequest request, String employeeUsername, String ipAddress) {
        Customer customer = customerRepository.findForKycUpdate(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found: " + customerId));

        if (!"PENDING".equals(customer.getKycStatus())) {
            throw new BankingException("KYC_DECIDED", "This application has already been reviewed.");
        }
        customer.setKycStatus(request.getStatus());
        customer = customerRepository.save(customer);

        auditService.log(employeeUsername, "KYC_UPDATE", "Customer " + customer.getCustomerId() + " KYC status set to " + request.getStatus(), ipAddress, "SUCCESS");
        notificationService.createNotification(customer.getUser(), "KYC Verification Update",
                "Your account KYC status has been updated to: " + request.getStatus() + ". " + (request.getRemarks() != null ? request.getRemarks() : ""),
                NotificationType.ACCOUNT);

        return customer;
    }

    @Transactional
    public TransactionDtos.TransferResponse processTellerCashTransaction(EmployeeDtos.CashTransactionRequest request, String employeeUsername, String ipAddress) {
        Account account = accountRepository.findByAccountNumberForUpdate(request.getAccountNumber())
                .orElseThrow(() -> new ResourceNotFoundException("Account not found: " + request.getAccountNumber()));

        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new AccountFrozenException("Account is " + account.getStatus() + ". Counter transactions are not allowed.");
        }

        BigDecimal amount = request.getAmount();
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BankingException("INVALID_AMOUNT", "Transaction amount must be positive.");
        }

        boolean isDeposit = "DEPOSIT".equalsIgnoreCase(request.getType());
        String transactionId = java.util.UUID.randomUUID().toString().replace("-", "");
        String utrNumber = java.util.UUID.randomUUID().toString().replace("-", "");

        Transaction txn = new Transaction();
        txn.setTransactionId(transactionId);
        txn.setReferenceNumber(utrNumber);

        if (isDeposit) {
            account.setBalance(account.getBalance().add(amount));
            txn.setDestinationAccount(account);
            txn.setType(TransactionType.DEPOSIT);
            txn.setCategory(TransactionCategory.CASH);
            txn.setDescription(request.getRemarks() != null && !request.getRemarks().isBlank()
                    ? request.getRemarks()
                    : "Cash Deposit at Branch Counter by " + employeeUsername);
            txn.setDestinationBalanceAfter(account.getBalance());
        } else {
            if (account.getBalance().compareTo(amount) < 0) {
                throw new InsufficientBalanceException(String.format(
                        "Insufficient funds for withdrawal. Available: ₹%.2f, Requested: ₹%.2f",
                        account.getBalance(), amount));
            }
            account.setBalance(account.getBalance().subtract(amount));
            txn.setSourceAccount(account);
            txn.setType(TransactionType.WITHDRAWAL);
            txn.setCategory(TransactionCategory.CASH);
            txn.setDescription(request.getRemarks() != null && !request.getRemarks().isBlank()
                    ? request.getRemarks()
                    : "Cash Withdrawal at Branch Counter by " + employeeUsername);
            txn.setSourceBalanceAfter(account.getBalance());
        }

        txn.setStatus(TransactionStatus.SUCCESS);
        txn.setAmount(amount);
        accountRepository.save(account);
        txn = transactionRepository.save(txn);

        auditService.log(employeeUsername, "CASH_" + (isDeposit ? "DEPOSIT" : "WITHDRAWAL"),
                "Processed ₹" + amount + " " + (isDeposit ? "deposit" : "withdrawal") + " for A/C: " + account.getAccountNumber(), ipAddress, "SUCCESS");

        notificationService.createNotification(account.getCustomer().getUser(),
                (isDeposit ? "Cash Deposited" : "Cash Withdrawn"),
                String.format("₹%.2f %s at branch counter. Balance: ₹%.2f. Txn: %s",
                        amount, (isDeposit ? "credited" : "debited"), account.getBalance(), transactionId),
                NotificationType.ACCOUNT);

        return new TransactionDtos.TransferResponse(
                transactionId,
                utrNumber,
                amount,
                "SUCCESS",
                txn.getCreatedAt(),
                isDeposit ? null : account.getAccountNumber(),
                isDeposit ? account.getAccountNumber() : null,
                account.getBalance(),
                "Cash transaction executed successfully."
        );
    }
}
