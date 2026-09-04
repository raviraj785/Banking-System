package com.sbibank.enterprise.repository;

import com.sbibank.enterprise.model.BillPayment;
import com.sbibank.enterprise.model.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BillPaymentRepository extends JpaRepository<BillPayment, Long> {
    List<BillPayment> findByCustomerOrderByPaymentDateDesc(Customer customer);
    List<BillPayment> findByCustomerIdOrderByPaymentDateDesc(Long customerId);
    Optional<BillPayment> findByReferenceId(String referenceId);
}
