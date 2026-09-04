package com.sbibank.enterprise.repository;

import com.sbibank.enterprise.model.Beneficiary;
import com.sbibank.enterprise.model.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BeneficiaryRepository extends JpaRepository<Beneficiary, Long> {
    List<Beneficiary> findByCustomer(Customer customer);
    List<Beneficiary> findByCustomerIdAndActiveTrue(Long customerId);
    List<Beneficiary> findByCustomerAndActiveTrue(Customer customer);
    Optional<Beneficiary> findByIdAndCustomer(Long id, Customer customer);
    boolean existsByCustomerAndAccountNumber(Customer customer, String accountNumber);
}
