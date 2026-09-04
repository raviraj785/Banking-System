package com.sbibank.enterprise.repository;

import com.sbibank.enterprise.model.Account;
import com.sbibank.enterprise.model.Card;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CardRepository extends JpaRepository<Card, Long> {
    List<Card> findByAccount(Account account);
    List<Card> findByAccountId(Long accountId);

    @Query("SELECT c FROM Card c WHERE c.account.customer.id = :customerId")
    List<Card> findByCustomerId(@Param("customerId") Long customerId);
}
