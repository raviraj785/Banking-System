package com.sbibank.enterprise.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class BillDtos {

    public static class BillPaymentRequest {
        @NotBlank(message = "Source account number is required")
        private String sourceAccountNumber;

        @NotBlank(message = "Bill category is required")
        private String category; // ELECTRICITY, WATER, MOBILE_RECHARGE, INTERNET, CREDIT_CARD, GAS

        @NotBlank(message = "Biller name is required")
        private String billerName;

        @NotBlank(message = "Consumer number / Account number is required")
        private String consumerNumber;

        @NotNull(message = "Bill amount is required")
        @DecimalMin(value = "10.00", message = "Minimum payment is ₹10.00")
        @jakarta.validation.constraints.Digits(integer = 13, fraction = 2)
        private BigDecimal amount;

        private String remarks;

        public BillPaymentRequest() {}

        public String getSourceAccountNumber() { return sourceAccountNumber; }
        public void setSourceAccountNumber(String sourceAccountNumber) { this.sourceAccountNumber = sourceAccountNumber; }

        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }

        public String getBillerName() { return billerName; }
        public void setBillerName(String billerName) { this.billerName = billerName; }

        public String getConsumerNumber() { return consumerNumber; }
        public void setConsumerNumber(String consumerNumber) { this.consumerNumber = consumerNumber; }

        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal amount) { this.amount = amount; }

        public String getRemarks() { return remarks; }
        public void setRemarks(String remarks) { this.remarks = remarks; }
    }

    public static class BillPaymentDto {
        private Long id;
        private String category;
        private String billerName;
        private String consumerNumber;
        @jakarta.validation.constraints.Digits(integer = 13, fraction = 2)
        private BigDecimal amount;
        private String status;
        private String referenceId;
        private String transactionId;
        private String sourceAccountNumber;
        private LocalDateTime paymentDate;

        public BillPaymentDto() {}

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }

        public String getBillerName() { return billerName; }
        public void setBillerName(String billerName) { this.billerName = billerName; }

        public String getConsumerNumber() { return consumerNumber; }
        public void setConsumerNumber(String consumerNumber) { this.consumerNumber = consumerNumber; }

        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal amount) { this.amount = amount; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getReferenceId() { return referenceId; }
        public void setReferenceId(String referenceId) { this.referenceId = referenceId; }

        public String getTransactionId() { return transactionId; }
        public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

        public String getSourceAccountNumber() { return sourceAccountNumber; }
        public void setSourceAccountNumber(String sourceAccountNumber) { this.sourceAccountNumber = sourceAccountNumber; }

        public LocalDateTime getPaymentDate() { return paymentDate; }
        public void setPaymentDate(LocalDateTime paymentDate) { this.paymentDate = paymentDate; }
    }
}
