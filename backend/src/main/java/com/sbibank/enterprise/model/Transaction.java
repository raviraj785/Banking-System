package com.sbibank.enterprise.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transactions", indexes = {
    @Index(name = "idx_txn_txnid", columnList = "transaction_id"),
    @Index(name = "idx_txn_refno", columnList = "reference_number"),
    @Index(name = "idx_txn_source", columnList = "source_account_id"),
    @Index(name = "idx_txn_dest", columnList = "destination_account_id"),
    @Index(name = "idx_txn_created", columnList = "created_at")
})
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transaction_id", unique = true, nullable = false, length = 32)
    private String transactionId; // e.g. TXN2026090483920194

    @Column(name = "reference_number", unique = true, nullable = false, length = 32)
    private String referenceNumber; // e.g. UTR839201948291

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_account_id")
    private Account sourceAccount;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "destination_account_id")
    private Account destinationAccount;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TransactionCategory category = TransactionCategory.TRANSFER;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionStatus status = TransactionStatus.SUCCESS;

    @Column(length = 255)
    private String description;

    @Column(precision = 15, scale = 2)
    private BigDecimal sourceBalanceAfter;

    @Column(precision = 15, scale = 2)
    private BigDecimal destinationBalanceAfter;

    @Column(length = 255)
    private String failureReason;

    @Column(length = 100)
    private String beneficiaryName;

    @Column(length = 30)
    private String externalAccountNumber;

    @Column(length = 15)
    private String externalIfsc;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now(java.time.ZoneOffset.UTC);
        if (category == null) category = TransactionCategory.TRANSFER;
        if (status == null) status = TransactionStatus.SUCCESS;
    }

    public Transaction() {}

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

    public String getReferenceNumber() { return referenceNumber; }
    public void setReferenceNumber(String referenceNumber) { this.referenceNumber = referenceNumber; }

    public Account getSourceAccount() { return sourceAccount; }
    public void setSourceAccount(Account sourceAccount) { this.sourceAccount = sourceAccount; }

    public Account getDestinationAccount() { return destinationAccount; }
    public void setDestinationAccount(Account destinationAccount) { this.destinationAccount = destinationAccount; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public TransactionType getType() { return type; }
    public void setType(TransactionType type) { this.type = type; }

    public TransactionCategory getCategory() { return category; }
    public void setCategory(TransactionCategory category) { this.category = category; }

    public TransactionStatus getStatus() { return status; }
    public void setStatus(TransactionStatus status) { this.status = status; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public BigDecimal getSourceBalanceAfter() { return sourceBalanceAfter; }
    public void setSourceBalanceAfter(BigDecimal sourceBalanceAfter) { this.sourceBalanceAfter = sourceBalanceAfter; }

    public BigDecimal getDestinationBalanceAfter() { return destinationBalanceAfter; }
    public void setDestinationBalanceAfter(BigDecimal destinationBalanceAfter) { this.destinationBalanceAfter = destinationBalanceAfter; }

    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }

    public String getBeneficiaryName() { return beneficiaryName; }
    public void setBeneficiaryName(String beneficiaryName) { this.beneficiaryName = beneficiaryName; }

    public String getExternalAccountNumber() { return externalAccountNumber; }
    public void setExternalAccountNumber(String externalAccountNumber) { this.externalAccountNumber = externalAccountNumber; }

    public String getExternalIfsc() { return externalIfsc; }
    public void setExternalIfsc(String externalIfsc) { this.externalIfsc = externalIfsc; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
