package com.sbibank.enterprise.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class StatementDtos {

    public static class StatementRequest {
        private String accountNumber;
        private LocalDate startDate;
        private LocalDate endDate;

        public StatementRequest() {}

        public String getAccountNumber() { return accountNumber; }
        public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }

        public LocalDate getStartDate() { return startDate; }
        public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

        public LocalDate getEndDate() { return endDate; }
        public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    }

    public static class StatementItemDto {
        private LocalDateTime date;
        private String transactionId;
        private String referenceNumber;
        private String description;
        private BigDecimal debit;
        private BigDecimal credit;
        private BigDecimal balance;

        public StatementItemDto() {}

        public StatementItemDto(LocalDateTime date, String transactionId, String referenceNumber, String description, BigDecimal debit, BigDecimal credit, BigDecimal balance) {
            this.date = date;
            this.transactionId = transactionId;
            this.referenceNumber = referenceNumber;
            this.description = description;
            this.debit = debit;
            this.credit = credit;
            this.balance = balance;
        }

        public LocalDateTime getDate() { return date; }
        public void setDate(LocalDateTime date) { this.date = date; }

        public String getTransactionId() { return transactionId; }
        public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

        public String getReferenceNumber() { return referenceNumber; }
        public void setReferenceNumber(String referenceNumber) { this.referenceNumber = referenceNumber; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public BigDecimal getDebit() { return debit; }
        public void setDebit(BigDecimal debit) { this.debit = debit; }

        public BigDecimal getCredit() { return credit; }
        public void setCredit(BigDecimal credit) { this.credit = credit; }

        public BigDecimal getBalance() { return balance; }
        public void setBalance(BigDecimal balance) { this.balance = balance; }
    }

    public static class StatementResponse {
        private String bankName = "Alder Banking Simulator";
        private String branchName;
        private String ifscCode;
        private String accountNumber;
        private String accountType;
        private String customerName;
        private String customerCif;
        private String panNumber;
        private String customerAddress;
        private LocalDate startDate;
        private LocalDate endDate;
        private BigDecimal openingBalance;
        private BigDecimal closingBalance;
        private BigDecimal totalDebits;
        private BigDecimal totalCredits;
        private List<StatementItemDto> transactions;

        public StatementResponse() {}

        public String getBankName() { return bankName; }
        public void setBankName(String bankName) { this.bankName = bankName; }

        public String getBranchName() { return branchName; }
        public void setBranchName(String branchName) { this.branchName = branchName; }

        public String getIfscCode() { return ifscCode; }
        public void setIfscCode(String ifscCode) { this.ifscCode = ifscCode; }

        public String getAccountNumber() { return accountNumber; }
        public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }

        public String getAccountType() { return accountType; }
        public void setAccountType(String accountType) { this.accountType = accountType; }

        public String getCustomerName() { return customerName; }
        public void setCustomerName(String customerName) { this.customerName = customerName; }

        public String getCustomerCif() { return customerCif; }
        public void setCustomerCif(String customerCif) { this.customerCif = customerCif; }

        public String getPanNumber() { return panNumber; }
        public void setPanNumber(String panNumber) { this.panNumber = panNumber; }

        public String getCustomerAddress() { return customerAddress; }
        public void setCustomerAddress(String customerAddress) { this.customerAddress = customerAddress; }

        public LocalDate getStartDate() { return startDate; }
        public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

        public LocalDate getEndDate() { return endDate; }
        public void setEndDate(LocalDate endDate) { this.endDate = endDate; }

        public BigDecimal getOpeningBalance() { return openingBalance; }
        public void setOpeningBalance(BigDecimal openingBalance) { this.openingBalance = openingBalance; }

        public BigDecimal getClosingBalance() { return closingBalance; }
        public void setClosingBalance(BigDecimal closingBalance) { this.closingBalance = closingBalance; }

        public BigDecimal getTotalDebits() { return totalDebits; }
        public void setTotalDebits(BigDecimal totalDebits) { this.totalDebits = totalDebits; }

        public BigDecimal getTotalCredits() { return totalCredits; }
        public void setTotalCredits(BigDecimal totalCredits) { this.totalCredits = totalCredits; }

        public List<StatementItemDto> getTransactions() { return transactions; }
        public void setTransactions(List<StatementItemDto> transactions) { this.transactions = transactions; }
    }
}
