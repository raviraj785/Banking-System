package com.sbibank.enterprise.service;

import com.sbibank.enterprise.dto.TransactionDtos;
import com.sbibank.enterprise.exception.AccountFrozenException;
import com.sbibank.enterprise.exception.BankingException;
import com.sbibank.enterprise.exception.InsufficientBalanceException;
import com.sbibank.enterprise.exception.ResourceNotFoundException;
import com.sbibank.enterprise.exception.UnauthorizedOperationException;
import com.sbibank.enterprise.model.*;
import com.sbibank.enterprise.repository.AccountRepository;
import com.sbibank.enterprise.repository.CustomerRepository;
import com.sbibank.enterprise.repository.TransactionRepository;
import com.sbibank.enterprise.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class TransactionService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;


    public TransactionService(
            AccountRepository accountRepository,
            TransactionRepository transactionRepository,
            CustomerRepository customerRepository,
            UserRepository userRepository,
            AuditService auditService,
            NotificationService notificationService) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    /**
     * ACID Transactional Transfer Engine with Pessimistic Row Locking and Deadlock Avoidance
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public TransactionDtos.TransferResponse executeTransfer(TransactionDtos.TransferRequest request, String username, String ipAddress) {
        // 1. Authenticate user & verify customer profile
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found: " + username));
        Customer customer = customerRepository.findByUser(user)
                .orElseThrow(() -> new UnauthorizedOperationException("No customer profile associated with user: " + username));

        // 2. Validate Amount
        BigDecimal amount = request.getAmount();
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0 || amount.stripTrailingZeros().scale() > 2 || amount.precision() - amount.scale() > 13) {
            throw new BankingException("INVALID_AMOUNT", "Enter a positive amount with at most two decimal places.");
        }

        // Prevent transfer to the exact same account
        if (request.getSourceAccountNumber().equals(request.getDestinationAccountNumber())) {
            throw new BankingException("SAME_ACCOUNT", "Source and destination accounts cannot be identical.");
        }

        if (!"INTERNAL".equals(request.getTransferType())) {
            throw new BankingException("INTERNAL_ONLY", "Only transfers between simulator accounts are available.");
        }
        Long sourceId = findAccountId(request.getSourceAccountNumber());
        Long destinationId = findAccountId(request.getDestinationAccountNumber());
        Account first = lockedAccount(Math.min(sourceId, destinationId));
        Account second = lockedAccount(Math.max(sourceId, destinationId));
        Account sourceAccount = first.getId().equals(sourceId) ? first : second;
        Account destinationAccount = first.getId().equals(destinationId) ? first : second;
        if (!sourceAccount.getCustomer().getId().equals(customer.getId())) {
            throw new UnauthorizedOperationException("You do not own the source account.");
        }
        if (sourceAccount.getStatus() != AccountStatus.ACTIVE || destinationAccount.getStatus() != AccountStatus.ACTIVE) {
            throw new AccountFrozenException("Both simulator accounts must be active.");
        }

        // 4. Verify sufficient balance
        if (sourceAccount.getBalance().compareTo(amount) < 0) {
            throw new InsufficientBalanceException(String.format(
                    "Insufficient funds. Available balance: ₹%.2f, Requested transfer: ₹%.2f",
                    sourceAccount.getBalance(), amount));
        }

        // 5. Verify daily transfer limits
        LocalDateTime day = LocalDateTime.now(java.time.ZoneOffset.UTC).toLocalDate().atStartOfDay();
        BigDecimal spent = transactionRepository.sumOutgoingTransfers(sourceId, day, day.plusDays(1));
        if (spent.add(amount).compareTo(sourceAccount.getDailyTransferLimit()) > 0) {
            throw new BankingException("LIMIT_EXCEEDED", String.format(
                    "Transfer of ₹%.2f would exceed the daily limit of ₹%.2f",
                    amount, sourceAccount.getDailyTransferLimit()));
        }

        // 6. Debit sender
        sourceAccount.setBalance(sourceAccount.getBalance().subtract(amount));
        accountRepository.save(sourceAccount);

        destinationAccount.setBalance(destinationAccount.getBalance().add(amount));
        String transactionId = java.util.UUID.randomUUID().toString().replace("-", "");
        String utrNumber = java.util.UUID.randomUUID().toString().replace("-", "");
        TransactionType txnType = TransactionType.INTERNAL;

        // 10. Record Transaction
        Transaction txn = new Transaction();
        txn.setTransactionId(transactionId);
        txn.setReferenceNumber(utrNumber);
        txn.setSourceAccount(sourceAccount);
        txn.setDestinationAccount(destinationAccount);
        txn.setAmount(amount);
        txn.setType(txnType);
        txn.setCategory(TransactionCategory.TRANSFER);
        txn.setStatus(TransactionStatus.SUCCESS);
        txn.setDescription(request.getRemarks() != null && !request.getRemarks().isBlank()
                ? request.getRemarks()
                : "Transfer to " + (request.getBeneficiaryName() != null ? request.getBeneficiaryName() : request.getDestinationAccountNumber()));
        txn.setSourceBalanceAfter(sourceAccount.getBalance());
        txn.setDestinationBalanceAfter(destinationAccount.getBalance());
        txn.setBeneficiaryName(request.getBeneficiaryName());

        txn = transactionRepository.save(txn);

        // 11. Audit log
        String auditDetails = String.format("Transfer of ₹%.2f from %s to %s via %s (UTR: %s)",
                amount, sourceAccount.getAccountNumber(), request.getDestinationAccountNumber(), txnType, utrNumber);
        auditService.log(user.getUsername(), "MONEY_TRANSFER", auditDetails, ipAddress, "SUCCESS");

        // 12. Send notifications
        notificationService.createNotification(
                user,
                "Transfer Successful",
                String.format("₹%.2f debited from A/C %s to %s. UTR: %s. Available Bal: ₹%.2f",
                        amount, sourceAccount.getAccountNumber(), request.getDestinationAccountNumber(), utrNumber, sourceAccount.getBalance()),
                NotificationType.TRANSFER
        );

        if (!destinationAccount.getCustomer().getId().equals(customer.getId())) {
            notificationService.createNotification(
                    destinationAccount.getCustomer().getUser(),
                    "Money Received",
                    String.format("₹%.2f credited to A/C %s from %s. UTR: %s. Available Bal: ₹%.2f",
                            amount, destinationAccount.getAccountNumber(), sourceAccount.getCustomer().getFirstName(), utrNumber, destinationAccount.getBalance()),
                    NotificationType.TRANSFER
            );
        }

        // 13. Publish event to Kafka / Event Publisher

        return new TransactionDtos.TransferResponse(
                transactionId,
                utrNumber,
                amount,
                "SUCCESS",
                txn.getCreatedAt(),
                sourceAccount.getAccountNumber(),
                request.getDestinationAccountNumber(),
                sourceAccount.getBalance(),
                "Funds transferred successfully."
        );
    }

    private Long findAccountId(String number) {
        return accountRepository.findIdByNumber(number)
                .orElseThrow(() -> new ResourceNotFoundException("Simulator account not found."));
    }

    private Account lockedAccount(Long id) {
        return accountRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Simulator account not found."));
    }

    @Transactional(readOnly = true)
    public List<TransactionDtos.TransactionDto> getRecentTransactions(String username, int limit) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        Customer customer = customerRepository.findByUser(user)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found for user: " + username));

        Pageable pageable = PageRequest.of(0, Math.max(1, Math.min(limit, 100)), Sort.by(Sort.Direction.DESC, "createdAt"));
        return transactionRepository.findByCustomerIdRecent(customer.getId(), pageable).stream()
                .map(t -> mapToTransactionDto(t, customer.getId()))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Page<TransactionDtos.TransactionDto> getAccountTransactions(Long accountId, int page, int size, String username) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found with ID: " + accountId));

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        if (user.getRole() == Role.ROLE_CUSTOMER) {
            Customer customer = customerRepository.findByUser(user)
                    .orElseThrow(() -> new UnauthorizedOperationException("Unauthorized access"));
            if (!account.getCustomer().getId().equals(customer.getId())) {
                throw new UnauthorizedOperationException("Unauthorized: You do not own this account.");
            }
        }

        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 100)), Sort.by(Sort.Direction.DESC, "createdAt"));
        return transactionRepository.findByAccountId(accountId, pageable)
                .map(t -> mapToTransactionDto(t, account.getCustomer().getId()));
    }

    public TransactionDtos.TransactionDto mapToTransactionDto(Transaction t, Long currentCustomerId) {
        TransactionDtos.TransactionDto dto = new TransactionDtos.TransactionDto();
        dto.setId(t.getId());
        dto.setTransactionId(t.getTransactionId());
        dto.setReferenceNumber(t.getReferenceNumber());
        dto.setAmount(t.getAmount());
        dto.setType(t.getType() != null ? t.getType().name() : "IMPS");
        dto.setCategory(t.getCategory() != null ? t.getCategory().name() : "TRANSFER");
        dto.setStatus(t.getStatus() != null ? t.getStatus().name() : "SUCCESS");
        dto.setDescription(t.getDescription());
        dto.setBeneficiaryName(t.getBeneficiaryName());
        dto.setCreatedAt(t.getCreatedAt());

        if (t.getSourceAccount() != null) {
            dto.setSourceAccountNumber(t.getSourceAccount().getAccountNumber());
            if (currentCustomerId != null && t.getSourceAccount().getCustomer().getId().equals(currentCustomerId)) dto.setSourceBalanceAfter(t.getSourceBalanceAfter());
        }

        if (t.getDestinationAccount() != null) {
            dto.setDestinationAccountNumber(t.getDestinationAccount().getAccountNumber());
            if (currentCustomerId != null && t.getDestinationAccount().getCustomer().getId().equals(currentCustomerId)) dto.setDestinationBalanceAfter(t.getDestinationBalanceAfter());
        } else if (t.getExternalAccountNumber() != null) {
            dto.setDestinationAccountNumber(t.getExternalAccountNumber());
        }

        // Determine if this transaction is a credit for the current viewer
        boolean isCredit = false;
        if (t.getDestinationAccount() != null && t.getDestinationAccount().getCustomer() != null
                && t.getDestinationAccount().getCustomer().getId().equals(currentCustomerId)) {
            isCredit = true;
        } else if (t.getType() == TransactionType.DEPOSIT) {
            isCredit = true;
        }
        dto.setCredit(isCredit);

        return dto;
    }
}
