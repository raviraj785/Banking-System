package com.sbibank.enterprise.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class BeneficiaryDtos {

    public static class CreateBeneficiaryRequest {
        @NotBlank(message = "Beneficiary name is required")
        private String beneficiaryName;

        @NotBlank(message = "Account number is required")
        private String accountNumber;

        @NotBlank(message = "Confirm account number is required")
        private String confirmAccountNumber;

        @NotBlank(message = "IFSC code is required")
        @Pattern(regexp = "^[A-Z]{4}0[A-Z0-9]{6}$", message = "Valid Indian bank IFSC code required (e.g. SBIN0001234)")
        private String ifscCode;

        @NotBlank(message = "Bank name is required")
        private String bankName;

        private String nickname;

        @DecimalMin(value = "100.00", message = "Minimum limit is ₹100.00")
        private BigDecimal transferLimit = new BigDecimal("50000.00");

        public CreateBeneficiaryRequest() {}

        public String getBeneficiaryName() { return beneficiaryName; }
        public void setBeneficiaryName(String beneficiaryName) { this.beneficiaryName = beneficiaryName; }

        public String getAccountNumber() { return accountNumber; }
        public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }

        public String getConfirmAccountNumber() { return confirmAccountNumber; }
        public void setConfirmAccountNumber(String confirmAccountNumber) { this.confirmAccountNumber = confirmAccountNumber; }

        public String getIfscCode() { return ifscCode; }
        public void setIfscCode(String ifscCode) { this.ifscCode = ifscCode; }

        public String getBankName() { return bankName; }
        public void setBankName(String bankName) { this.bankName = bankName; }

        public String getNickname() { return nickname; }
        public void setNickname(String nickname) { this.nickname = nickname; }

        public BigDecimal getTransferLimit() { return transferLimit; }
        public void setTransferLimit(BigDecimal transferLimit) { this.transferLimit = transferLimit; }
    }

    public static class BeneficiaryDto {
        private Long id;
        private String beneficiaryName;
        private String accountNumber;
        private String ifscCode;
        private String bankName;
        private String nickname;
        private BigDecimal transferLimit;
        private boolean active;
        private LocalDateTime createdAt;

        public BeneficiaryDto() {}

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public String getBeneficiaryName() { return beneficiaryName; }
        public void setBeneficiaryName(String beneficiaryName) { this.beneficiaryName = beneficiaryName; }

        public String getAccountNumber() { return accountNumber; }
        public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }

        public String getIfscCode() { return ifscCode; }
        public void setIfscCode(String ifscCode) { this.ifscCode = ifscCode; }

        public String getBankName() { return bankName; }
        public void setBankName(String bankName) { this.bankName = bankName; }

        public String getNickname() { return nickname; }
        public void setNickname(String nickname) { this.nickname = nickname; }

        public BigDecimal getTransferLimit() { return transferLimit; }
        public void setTransferLimit(BigDecimal transferLimit) { this.transferLimit = transferLimit; }

        public boolean isActive() { return active; }
        public void setActive(boolean active) { this.active = active; }

        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }
}
