package com.pay_my_buddy.repository;

import com.pay_my_buddy.repository.entity.Transaction;
import com.pay_my_buddy.repository.entity.User;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TransactionRepository extends CrudRepository<Transaction, Long> {

    @Query("SELECT t FROM Transaction t WHERE t.sender = :user OR t.receiver = :user ORDER BY t.id DESC")
    List<Transaction> findTransactionByUser(@Param("user") User user);

}
