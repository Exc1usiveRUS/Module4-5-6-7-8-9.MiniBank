package com.minibank.transaction.repository;

import com.minibank.transaction.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    @Query("select t from Transaction t "
            + "where t.account.id = :accountId and t.timestamp >= :from and t.timestamp < :to "
            + "order by t.timestamp, t.id")
    List<Transaction> findAllByAccountAndPeriod(@Param("accountId") Long accountId,
                                                @Param("from") LocalDateTime from,
                                                @Param("to") LocalDateTime to);
}
