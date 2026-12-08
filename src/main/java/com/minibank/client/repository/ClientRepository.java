package com.minibank.client.repository;

import com.minibank.client.model.Client;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ClientRepository extends JpaRepository<Client, Long> {

    List<Client> findAllByOrderById();

    @Query("select c from Client c left join fetch c.accounts order by c.id")
    List<Client> findAllWithAccounts();
}
