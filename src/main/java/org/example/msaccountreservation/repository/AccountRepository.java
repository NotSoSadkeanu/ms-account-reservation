package org.example.msaccountreservation.repository;

import org.example.msaccountreservation.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.UUID;

public interface AccountRepository extends JpaRepository<Account, UUID> {
    boolean existsByClient_IdAndStatus_NameIn(UUID clientId, Collection<String> statusNames);

}