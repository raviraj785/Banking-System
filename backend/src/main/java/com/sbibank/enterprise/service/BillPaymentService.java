package com.sbibank.enterprise.service;

import com.sbibank.enterprise.dto.BillDtos;
import com.sbibank.enterprise.exception.AccountFrozenException;
import com.sbibank.enterprise.exception.BankingException;
import com.sbibank.enterprise.exception.InsufficientBalanceException;
import com.sbibank.enterprise.exception.ResourceNotFoundException;
import com.sbibank.enterprise.exception.UnauthorizedOperationException;
import com.sbibank.enterprise.model.*;
import com.sbibank.enterprise.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class BillPaymentService {

    private final BillPaymentRepository billPaymentRepository;
    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;


    public BillPaymentService(
            BillPaymentRepository billPaymentRepository,
            AccountRepository accountRepository,
            CustomerRepository customerRepository,
            UserRepository userRepository,
            TransactionRepository transactionRepository,
            AuditService auditService,
            NotificationService notificationService) {
        this.billPaymentRepository = billPaymentRepository;
        this.accountRepository = accountRepository;
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    @Transactional
    public BillDtos.BillPaymentDto payBill(BillDtos.BillPaymentRequest request, String username, String ipAddress) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        Customer customer = customerRepository.findByUser(user)
                .orElseThrow(() -> new UnauthorizedOperationException("Customer profile not found"));

        Account account = accountRepository.findByAccountNumberForUpdate(request.getSourceAccountNumber())
                .orElseThrow(() -> new ResourceNotFoundException("Source account not found: " + request.getSourceAccountNumber()));

        if (!account.getCustomer().getId().equals(customer.getId())) {
            throw new UnauthorizedOperationException("You do not own account " + request.getSourceAccountNumber());
        }

        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new AccountFrozenException("Account is " + account.getStatus() + ". Bill payments are not permitted.");
        }

        BigDecimal amount = request.getAmount();
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BankingException("INVALID_AMOUNT", "Payment amount must be greater than zero.");
        }

        if (account.getBalance().compareTo(amount) < 0) {
            throw new InsufficientBalanceException(String.format(
                    "Insufficient balance. Available: ₹%.2f, Bill Amount: ₹%.2f", account.getBalance(), amount));
        }

        // Debit account
        account.setBalance(account.getBalance().subtract(amount));
        accountRepository.save(account);

        // Create transaction
        String transactionId = java.util.UUID.randomUUID().toString().replace("-", "");
        String utrNumber = java.util.UUID.randomUUID().toString().replace("-", "");
        String bbpsRef = java.util.UUID.randomUUID().toString().replace("-", "");

        Transaction txn = new Transaction();
        txn.setTransactionId(transactionId);
        txn.setReferenceNumber(utrNumber);
        txn.setSourceAccount(account);
        txn.setAmount(amount);
        txn.setType(TransactionType.BILL_PAY);
        txn.setCategory(TransactionCategory.UTILITIES);
        txn.setStatus(TransactionStatus.SUCCESS);
        txn.setDescription(request.getCategory() + " payment to " + request.getBillerName() + " (Consumer: " + request.getConsumerNumber() + ")");
        txn.setSourceBalanceAfter(account.getBalance());
        txn = transactionRepository.save(txn);

        // Create BillPayment record
        BillCategory billCategory;
        try {
            billCategory = BillCategory.valueOf(request.getCategory());
        } catch (IllegalArgumentException ex) {
            throw new BankingException("INVALID_CATEGORY", "Choose a supported simulated bill category.");
        }

        BillPayment payment = new BillPayment(
                customer,
                account,
                billCategory,
                request.getBillerName(),
                request.getConsumerNumber(),
                amount,
                txn,
                bbpsRef
        );
        payment = billPaymentRepository.save(payment);

        // Audit & Notification
        auditService.log(username, "BILL_PAYMENT", "Paid ₹" + amount + " for " + request.getCategory() + " (" + request.getBillerName() + ") Ref: " + bbpsRef, ipAddress, "SUCCESS");
        notificationService.createNotification(user, "Simulated Bill Payment Successful",
                String.format("₹%.2f debited for %s payment to %s. Simulation reference: %s", amount, request.getCategory(), request.getBillerName(), bbpsRef),
                NotificationType.BILL_PAY);

        return mapToDto(payment);
    }

    @Transactional(readOnly = true)
    public List<BillDtos.BillPaymentDto> getMyBillPayments(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        Customer customer = customerRepository.findByUser(user)
                .orElseThrow(() -> new UnauthorizedOperationException("Customer profile not found"));

        return billPaymentRepository.findByCustomerOrderByPaymentDateDesc(customer).stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    private BillDtos.BillPaymentDto mapToDto(BillPayment p) {
        BillDtos.BillPaymentDto dto = new BillDtos.BillPaymentDto();
        dto.setId(p.getId());
        dto.setCategory(p.getCategory().name());
        dto.setBillerName(p.getBillerName());
        dto.setConsumerNumber(p.getConsumerNumber());
        dto.setAmount(p.getAmount());
        dto.setStatus(p.getStatus());
        dto.setReferenceId(p.getReferenceId());
        if (p.getTransaction() != null) {
            dto.setTransactionId(p.getTransaction().getTransactionId());
        }
        if (p.getAccount() != null) {
            dto.setSourceAccountNumber(p.getAccount().getAccountNumber());
        }
        dto.setPaymentDate(p.getPaymentDate());
        return dto;
    }
}
