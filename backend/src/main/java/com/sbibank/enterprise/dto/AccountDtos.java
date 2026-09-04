package com.sbibank.enterprise.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class AccountDtos {

    public static class AccountDto {
        private Long id;
        private String accountNumber;
        private String accountType;
        private BigDecimal balance;
        private String currency;
        private String ifscCode;
        private String branchName;
        private String status;
        private BigDecimal dailyTransferLimit;
        private String customerName;
        private String customerId; // CIF
        private LocalDateTime createdAt;

        public AccountDto() {}

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public String getAccountNumber() { return accountNumber; }
        public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }

        public String getAccountType() { return accountType; }
        public void setAccountType(String accountType) { this.accountType = accountType; }

        public BigDecimal getBalance() { return balance; }
        public void setBalance(BigDecimal balance) { this.balance = balance; }

        public String getCurrency() { return currency; }
        public void setCurrency(String currency) { this.currency = currency; }

        public String getIfscCode() { return ifscCode; }
        public void setIfscCode(String ifscCode) { this.ifscCode = ifscCode; }

        public String getBranchName() { return branchName; }
        public void setBranchName(String branchName) { this.branchName = branchName; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public BigDecimal getDailyTransferLimit() { return dailyTransferLimit; }
        public void setDailyTransferLimit(BigDecimal dailyTransferLimit) { this.dailyTransferLimit = dailyTransferLimit; }

        public String getCustomerName() { return customerName; }
        public void setCustomerName(String customerName) { this.customerName = customerName; }

        public String getCustomerId() { return customerId; }
        public void setCustomerId(String customerId) { this.customerId = customerId; }

        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public static class AccountSummaryDto {
        private BigDecimal totalBalance;
        private BigDecimal totalSavings;
        private BigDecimal totalCurrent;
        private BigDecimal monthlyInflow;
        private BigDecimal monthlyOutflow;
        private int totalAccounts;
        private List<AccountDto> accounts;

        public AccountSummaryDto() {}

        public BigDecimal getTotalBalance() { return totalBalance; }
        public void setTotalBalance(BigDecimal totalBalance) { this.totalBalance = totalBalance; }

        public BigDecimal getTotalSavings() { return totalSavings; }
        public void setTotalSavings(BigDecimal totalSavings) { this.totalSavings = totalSavings; }

        public BigDecimal getTotalCurrent() { return totalCurrent; }
        public void setTotalCurrent(BigDecimal totalCurrent) { this.totalCurrent = totalCurrent; }

        public BigDecimal getMonthlyInflow() { return monthlyInflow; }
        public void setMonthlyInflow(BigDecimal monthlyInflow) { this.monthlyInflow = monthlyInflow; }

        public BigDecimal getMonthlyOutflow() { return monthlyOutflow; }
        public void setMonthlyOutflow(BigDecimal monthlyOutflow) { this.monthlyOutflow = monthlyOutflow; }

        public int getTotalAccounts() { return totalAccounts; }
        public void setTotalAccounts(int totalAccounts) { this.totalAccounts = totalAccounts; }

        public List<AccountDto> getAccounts() { return accounts; }
        public void setAccounts(List<AccountDto> accounts) { this.accounts = accounts; }
    }
}
