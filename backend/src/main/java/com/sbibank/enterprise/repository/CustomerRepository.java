package com.sbibank.enterprise.repository;

import com.sbibank.enterprise.model.Customer;
import com.sbibank.enterprise.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long> {

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select c from Customer c where c.id = :id")
    java.util.Optional<Customer> findForKycUpdate(@org.springframework.data.repository.query.Param("id") Long id);
    Optional<Customer> findByUser(User user);
    Optional<Customer> findByCustomerId(String customerId);
    Optional<Customer> findByUserUsername(String username);
    boolean existsByCustomerId(String customerId);
    boolean existsByPanNumber(String panNumber);

    @Query("SELECT c FROM Customer c WHERE " +
           "LOWER(c.firstName) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(c.lastName) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(c.customerId) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(c.user.email) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(c.user.phone) LIKE LOWER(CONCAT('%', :query, '%'))")
    List<Customer> searchCustomers(@Param("query") String query);

    List<Customer> findByKycStatus(String kycStatus);
}
