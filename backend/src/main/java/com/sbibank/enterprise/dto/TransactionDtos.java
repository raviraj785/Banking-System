package com.sbibank.enterprise.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class TransactionDtos {

    public static class TransferRequest {
        @NotBlank(message = "Source account number is required")
        private String sourceAccountNumber;

        @NotBlank(message = "Destination account number is required")
        private String destinationAccountNumber;

        @NotNull(message = "Transfer amount is required")
        @DecimalMin(value = "0.01", message = "Minimum transfer amount is ₹0.01")
        @jakarta.validation.constraints.Digits(integer = 13, fraction = 2)
        private BigDecimal amount;

        @NotBlank(message = "Transfer type is required")
        private String transferType = "INTERNAL";

        private String beneficiaryName;
        private String ifscCode;
        private String remarks;
        private String tpin;

        public TransferRequest() {}

        public String getSourceAccountNumber() { return sourceAccountNumber; }
        public void setSourceAccountNumber(String sourceAccountNumber) { this.sourceAccountNumber = sourceAccountNumber; }

        public String getDestinationAccountNumber() { return destinationAccountNumber; }
        public void setDestinationAccountNumber(String destinationAccountNumber) { this.destinationAccountNumber = destinationAccountNumber; }

        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal amount) { this.amount = amount; }

        public String getTransferType() { return transferType; }
        public void setTransferType(String transferType) { this.transferType = transferType; }

        public String getBeneficiaryName() { return beneficiaryName; }
        public void setBeneficiaryName(String beneficiaryName) { this.beneficiaryName = beneficiaryName; }

        public String getIfscCode() { return ifscCode; }
        public void setIfscCode(String ifscCode) { this.ifscCode = ifscCode; }

        public String getRemarks() { return remarks; }
        public void setRemarks(String remarks) { this.remarks = remarks; }

        public String getTpin() { return tpin; }
        public void setTpin(String tpin) { this.tpin = tpin; }
    }

    public static class TransferResponse {
        private String transactionId;
        private String referenceNumber; // UTR
        @jakarta.validation.constraints.Digits(integer = 13, fraction = 2)
        private BigDecimal amount;
        private String status;
        private LocalDateTime timestamp;
        private String sourceAccountNumber;
        private String destinationAccountNumber;
        private BigDecimal newBalance;
        private String message;

        public TransferResponse() {}

        public TransferResponse(String transactionId, String referenceNumber, BigDecimal amount, String status, LocalDateTime timestamp, String sourceAccountNumber, String destinationAccountNumber, BigDecimal newBalance, String message) {
            this.transactionId = transactionId;
            this.referenceNumber = referenceNumber;
            this.amount = amount;
            this.status = status;
            this.timestamp = timestamp;
            this.sourceAccountNumber = sourceAccountNumber;
            this.destinationAccountNumber = destinationAccountNumber;
            this.newBalance = newBalance;
            this.message = message;
        }

        public String getTransactionId() { return transactionId; }
        public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

        public String getReferenceNumber() { return referenceNumber; }
        public void setReferenceNumber(String referenceNumber) { this.referenceNumber = referenceNumber; }

        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal amount) { this.amount = amount; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public LocalDateTime getTimestamp() { return timestamp; }
        public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

        public String getSourceAccountNumber() { return sourceAccountNumber; }
        public void setSourceAccountNumber(String sourceAccountNumber) { this.sourceAccountNumber = sourceAccountNumber; }

        public String getDestinationAccountNumber() { return destinationAccountNumber; }
        public void setDestinationAccountNumber(String destinationAccountNumber) { this.destinationAccountNumber = destinationAccountNumber; }

        public BigDecimal getNewBalance() { return newBalance; }
        public void setNewBalance(BigDecimal newBalance) { this.newBalance = newBalance; }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }

    public static class TransactionDto {
        private Long id;
        private String transactionId;
        private String referenceNumber;
        @jakarta.validation.constraints.Digits(integer = 13, fraction = 2)
        private BigDecimal amount;
        private String type;
        private String category;
        private String status;
        private String description;
        private String sourceAccountNumber;
        private String destinationAccountNumber;
        private String beneficiaryName;
        private BigDecimal sourceBalanceAfter;
        private BigDecimal destinationBalanceAfter;
        private boolean isCredit;
        private LocalDateTime createdAt;

        public TransactionDto() {}

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public String getTransactionId() { return transactionId; }
        public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

        public String getReferenceNumber() { return referenceNumber; }
        public void setReferenceNumber(String referenceNumber) { this.referenceNumber = referenceNumber; }

        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal amount) { this.amount = amount; }

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public String getSourceAccountNumber() { return sourceAccountNumber; }
        public void setSourceAccountNumber(String sourceAccountNumber) { this.sourceAccountNumber = sourceAccountNumber; }

        public String getDestinationAccountNumber() { return destinationAccountNumber; }
        public void setDestinationAccountNumber(String destinationAccountNumber) { this.destinationAccountNumber = destinationAccountNumber; }

        public String getBeneficiaryName() { return beneficiaryName; }
        public void setBeneficiaryName(String beneficiaryName) { this.beneficiaryName = beneficiaryName; }

        public BigDecimal getSourceBalanceAfter() { return sourceBalanceAfter; }
        public void setSourceBalanceAfter(BigDecimal sourceBalanceAfter) { this.sourceBalanceAfter = sourceBalanceAfter; }

        public BigDecimal getDestinationBalanceAfter() { return destinationBalanceAfter; }
        public void setDestinationBalanceAfter(BigDecimal destinationBalanceAfter) { this.destinationBalanceAfter = destinationBalanceAfter; }

        public boolean isCredit() { return isCredit; }
        public void setCredit(boolean credit) { isCredit = credit; }

        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }
}
