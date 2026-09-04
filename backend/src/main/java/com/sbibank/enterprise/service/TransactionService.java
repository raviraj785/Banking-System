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
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class TransactionService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final BankingEventPublisher eventPublisher;

    private final SecureRandom random = new SecureRandom();

    public TransactionService(
            AccountRepository accountRepository,
            TransactionRepository transactionRepository,
            CustomerRepository customerRepository,
            UserRepository userRepository,
            AuditService auditService,
            NotificationService notificationService,
            BankingEventPublisher eventPublisher) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.notificationService = notificationService;
        this.eventPublisher = eventPublisher;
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
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BankingException("INVALID_AMOUNT", "Transfer amount must be greater than zero.");
        }

        // Prevent transfer to the exact same account
        if (request.getSourceAccountNumber().equals(request.getDestinationAccountNumber())) {
            throw new BankingException("SAME_ACCOUNT", "Source and destination accounts cannot be identical.");
        }

        // 3. Find source account and check ownership
        Account sourceAccountPreliminary = accountRepository.findByAccountNumber(request.getSourceAccountNumber())
                .orElseThrow(() -> new ResourceNotFoundException("Source account not found: " + request.getSourceAccountNumber()));

        if (!sourceAccountPreliminary.getCustomer().getId().equals(customer.getId())) {
            throw new UnauthorizedOperationException("Unauthorized: You do not have ownership of account " + request.getSourceAccountNumber());
        }

        // Check source account status
        if (sourceAccountPreliminary.getStatus() != AccountStatus.ACTIVE) {
            throw new AccountFrozenException("Source account is " + sourceAccountPreliminary.getStatus() + ". Outgoing transfers are prohibited.");
        }

        // Check if destination is internal to our bank
        Optional<Account> destAccountOpt = accountRepository.findByAccountNumber(request.getDestinationAccountNumber());

        Account sourceAccount;
        Account destinationAccount = null;

        if (destAccountOpt.isPresent()) {
            // Internal transfer within this bank:
            // Acquire locks in deterministic order of primary key IDs to prevent deadlocks!
            Account destPrelim = destAccountOpt.get();

            if (destPrelim.getStatus() != AccountStatus.ACTIVE) {
                throw new AccountFrozenException("Destination account is " + destPrelim.getStatus() + ". Incoming transfers cannot be accepted.");
            }

            Long firstId = Math.min(sourceAccountPreliminary.getId(), destPrelim.getId());
            Long secondId = Math.max(sourceAccountPreliminary.getId(), destPrelim.getId());

            Account firstLocked = accountRepository.findByIdForUpdate(firstId)
                    .orElseThrow(() -> new ResourceNotFoundException("Account lock acquisition failed for ID: " + firstId));
            Account secondLocked = accountRepository.findByIdForUpdate(secondId)
                    .orElseThrow(() -> new ResourceNotFoundException("Account lock acquisition failed for ID: " + secondId));

            if (firstLocked.getId().equals(sourceAccountPreliminary.getId())) {
                sourceAccount = firstLocked;
                destinationAccount = secondLocked;
            } else {
                sourceAccount = secondLocked;
                destinationAccount = firstLocked;
            }
        } else {
            // Interbank transfer (IMPS / NEFT / RTGS to another bank)
            sourceAccount = accountRepository.findByIdForUpdate(sourceAccountPreliminary.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Account lock failed for source account."));
        }

        // 4. Verify sufficient balance
        if (sourceAccount.getBalance().compareTo(amount) < 0) {
            throw new InsufficientBalanceException(String.format(
                    "Insufficient funds. Available balance: ₹%.2f, Requested transfer: ₹%.2f",
                    sourceAccount.getBalance(), amount));
        }

        // 5. Verify daily transfer limits
        if (amount.compareTo(sourceAccount.getDailyTransferLimit()) > 0) {
            throw new BankingException("LIMIT_EXCEEDED", String.format(
                    "Transfer amount ₹%.2f exceeds the daily limit of ₹%.2f",
                    amount, sourceAccount.getDailyTransferLimit()));
        }

        // 6. Debit sender
        sourceAccount.setBalance(sourceAccount.getBalance().subtract(amount));
        accountRepository.save(sourceAccount);

        // 7. Credit receiver if internal
        if (destinationAccount != null) {
            destinationAccount.setBalance(destinationAccount.getBalance().add(amount));
            accountRepository.save(destinationAccount);
        }

        // 8. Generate unique Transaction ID & UTR
        String transactionId = "TXN" + System.currentTimeMillis() + (1000 + random.nextInt(9000));
        String utrNumber = "UTR" + (1000000000L + (long)(random.nextDouble() * 9000000000L));

        // 9. Parse transaction type
        TransactionType txnType = TransactionType.IMPS;
        try {
            if (request.getTransferType() != null) {
                txnType = TransactionType.valueOf(request.getTransferType().toUpperCase());
            }
        } catch (IllegalArgumentException e) {
            txnType = destinationAccount != null ? TransactionType.INTERNAL : TransactionType.IMPS;
        }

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
        txn.setDestinationBalanceAfter(destinationAccount != null ? destinationAccount.getBalance() : null);
        txn.setBeneficiaryName(request.getBeneficiaryName());
        txn.setExternalAccountNumber(destinationAccount == null ? request.getDestinationAccountNumber() : null);
        txn.setExternalIfsc(destinationAccount == null ? request.getIfscCode() : null);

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

        if (destinationAccount != null && destinationAccount.getCustomer() != null && destinationAccount.getCustomer().getUser() != null) {
            notificationService.createNotification(
                    destinationAccount.getCustomer().getUser(),
                    "Money Received",
                    String.format("₹%.2f credited to A/C %s from %s. UTR: %s. Available Bal: ₹%.2f",
                            amount, destinationAccount.getAccountNumber(), sourceAccount.getCustomer().getFirstName(), utrNumber, destinationAccount.getBalance()),
                    NotificationType.TRANSFER
            );
        }

        // 13. Publish event to Kafka / Event Publisher
        eventPublisher.publishEvent("sbi.banking.transfers", transactionId, auditDetails);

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

    @Transactional(readOnly = true)
    public List<TransactionDtos.TransactionDto> getRecentTransactions(String username, int limit) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        Customer customer = customerRepository.findByUser(user)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found for user: " + username));

        Pageable pageable = PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "createdAt"));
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

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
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
            dto.setSourceBalanceAfter(t.getSourceBalanceAfter());
        }

        if (t.getDestinationAccount() != null) {
            dto.setDestinationAccountNumber(t.getDestinationAccount().getAccountNumber());
            dto.setDestinationBalanceAfter(t.getDestinationBalanceAfter());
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
