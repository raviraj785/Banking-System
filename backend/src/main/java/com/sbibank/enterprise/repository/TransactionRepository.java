package com.sbibank.enterprise.repository;

import com.sbibank.enterprise.model.Account;
import com.sbibank.enterprise.model.Transaction;
import com.sbibank.enterprise.model.TransactionStatus;
import com.sbibank.enterprise.model.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    Optional<Transaction> findByTransactionId(String transactionId);
    Optional<Transaction> findByReferenceNumber(String referenceNumber);

    @Query("SELECT t FROM Transaction t WHERE t.sourceAccount.id = :accountId OR t.destinationAccount.id = :accountId ORDER BY t.createdAt DESC")
    Page<Transaction> findByAccountId(@Param("accountId") Long accountId, Pageable pageable);

    @Query("SELECT t FROM Transaction t WHERE t.sourceAccount.customer.id = :customerId OR t.destinationAccount.customer.id = :customerId ORDER BY t.createdAt DESC")
    List<Transaction> findByCustomerIdRecent(@Param("customerId") Long customerId, Pageable pageable);

    @Query("SELECT t FROM Transaction t WHERE (t.sourceAccount.id = :accountId OR t.destinationAccount.id = :accountId) " +
           "AND t.createdAt BETWEEN :startDate AND :endDate ORDER BY t.createdAt ASC")
    List<Transaction> findStatementTransactions(@Param("accountId") Long accountId,
                                                @Param("startDate") LocalDateTime startDate,
                                                @Param("endDate") LocalDateTime endDate);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t WHERE t.destinationAccount.id IN :accountIds " +
           "AND t.status = 'SUCCESS' AND t.createdAt >= :since")
    BigDecimal getTotalCreditsSince(@Param("accountIds") List<Long> accountIds, @Param("since") LocalDateTime since);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t WHERE t.sourceAccount.id IN :accountIds " +
           "AND t.status = 'SUCCESS' AND t.createdAt >= :since")
    BigDecimal getTotalDebitsSince(@Param("accountIds") List<Long> accountIds, @Param("since") LocalDateTime since);

    @Query("SELECT COUNT(t) FROM Transaction t WHERE t.createdAt >= :since")
    long countTransactionsSince(@Param("since") LocalDateTime since);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t WHERE t.status = 'SUCCESS' AND t.createdAt >= :since")
    BigDecimal getTotalVolumeSince(@Param("since") LocalDateTime since);

    @Query("SELECT t FROM Transaction t WHERE t.amount >= :threshold ORDER BY t.createdAt DESC")
    List<Transaction> findSuspiciousTransactions(@Param("threshold") BigDecimal threshold, Pageable pageable);

    @Query("SELECT t FROM Transaction t WHERE " +
           "(:type IS NULL OR t.type = :type) AND " +
           "(:status IS NULL OR t.status = :status) AND " +
           "(:query IS NULL OR LOWER(t.transactionId) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           " LOWER(t.referenceNumber) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           " LOWER(t.description) LIKE LOWER(CONCAT('%', :query, '%'))) " +
           "ORDER BY t.createdAt DESC")
    Page<Transaction> searchAdminTransactions(@Param("type") TransactionType type,
                                              @Param("status") TransactionStatus status,
                                              @Param("query") String query,
                                              Pageable pageable);
}
