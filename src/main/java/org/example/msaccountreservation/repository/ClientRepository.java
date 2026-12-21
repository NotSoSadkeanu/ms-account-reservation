package org.example.msaccountreservation.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.example.msaccountreservation.entity.Client;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface ClientRepository extends JpaRepository<Client, UUID> {
    boolean existsByMdmId(Long mdmId);

    @Query("""
            SELECT c
            FROM Client c
            WHERE (:lastName IS NULL OR LOWER(c.fullName) LIKE LOWER(CONCAT (:lastName, ' %')))
              AND (:mdmId IS NULL OR c.mdmId = :mdmId)
            """)
    Page<Client> findByFilters(
            @Param("lastName") String lastName,
            @Param("mdmId") Long mdmId,
            Pageable pageable
    );
}