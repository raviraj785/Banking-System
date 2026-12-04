package com.sbibank.enterprise.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public class EmployeeDtos {

    public static class CashTransactionRequest {
        @NotBlank(message = "Account number is required")
        private String accountNumber;

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "100.00", message = "Minimum cash transaction is ₹100.00")
        @jakarta.validation.constraints.Digits(integer = 13, fraction = 2)
        private BigDecimal amount;

        @NotBlank(message = "Transaction type is required (DEPOSIT or WITHDRAWAL)")
        private String type; // DEPOSIT, WITHDRAWAL

        private String remarks;

        public CashTransactionRequest() {}

        public String getAccountNumber() { return accountNumber; }
        public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }

        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal amount) { this.amount = amount; }

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public String getRemarks() { return remarks; }
        public void setRemarks(String remarks) { this.remarks = remarks; }
    }

    public record KycApplication(Long id, String customerId, String firstName, String lastName, String kycStatus) {}

    public static class KycVerificationRequest {
        @NotBlank(message = "KYC status is required (VERIFIED or REJECTED)")
        @jakarta.validation.constraints.Pattern(regexp = "VERIFIED|REJECTED")
        private String status;

        private String remarks;

        public KycVerificationRequest() {}

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getRemarks() { return remarks; }
        public void setRemarks(String remarks) { this.remarks = remarks; }
    }
}
