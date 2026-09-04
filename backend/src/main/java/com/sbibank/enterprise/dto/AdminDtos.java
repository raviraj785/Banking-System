package com.sbibank.enterprise.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class AdminDtos {

    public static class AdminDashboardStatsDto {
        private BigDecimal totalDeposits;
        private long totalCustomers;
        private long totalAccounts;
        private long activeAccounts;
        private long frozenAccounts;
        private long dailyTransactionsCount;
        private BigDecimal dailyTransactionVolume;
        private String systemStatus = "OPERATIONAL";
        private List<TransactionDtos.TransactionDto> recentFlaggedTransactions;

        public AdminDashboardStatsDto() {}

        public BigDecimal getTotalDeposits() { return totalDeposits; }
        public void setTotalDeposits(BigDecimal totalDeposits) { this.totalDeposits = totalDeposits; }

        public long getTotalCustomers() { return totalCustomers; }
        public void setTotalCustomers(long totalCustomers) { this.totalCustomers = totalCustomers; }

        public long getTotalAccounts() { return totalAccounts; }
        public void setTotalAccounts(long totalAccounts) { this.totalAccounts = totalAccounts; }

        public long getActiveAccounts() { return activeAccounts; }
        public void setActiveAccounts(long activeAccounts) { this.activeAccounts = activeAccounts; }

        public long getFrozenAccounts() { return frozenAccounts; }
        public void setFrozenAccounts(long frozenAccounts) { this.frozenAccounts = frozenAccounts; }

        public long getDailyTransactionsCount() { return dailyTransactionsCount; }
        public void setDailyTransactionsCount(long dailyTransactionsCount) { this.dailyTransactionsCount = dailyTransactionsCount; }

        public BigDecimal getDailyTransactionVolume() { return dailyTransactionVolume; }
        public void setDailyTransactionVolume(BigDecimal dailyTransactionVolume) { this.dailyTransactionVolume = dailyTransactionVolume; }

        public String getSystemStatus() { return systemStatus; }
        public void setSystemStatus(String systemStatus) { this.systemStatus = systemStatus; }

        public List<TransactionDtos.TransactionDto> getRecentFlaggedTransactions() { return recentFlaggedTransactions; }
        public void setRecentFlaggedTransactions(List<TransactionDtos.TransactionDto> recentFlaggedTransactions) { this.recentFlaggedTransactions = recentFlaggedTransactions; }
    }

    public static class AccountStatusUpdateRequest {
        private String status; // ACTIVE, FROZEN
        private String reason;

        public AccountStatusUpdateRequest() {}
        public AccountStatusUpdateRequest(String status, String reason) {
            this.status = status;
            this.reason = reason;
        }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }
}
