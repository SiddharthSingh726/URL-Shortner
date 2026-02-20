package com.example.shortener.repository;

import com.example.shortener.model.Link;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LinkRepository extends JpaRepository<Link, Long> {

    Optional<Link> findByCode(String code);

    boolean existsByCode(String code);

    @Query(value = "select nextval('links_id_seq')", nativeQuery = true)
    Long nextId();

    @Modifying
    @Query("delete from Link l where l.expiresAt is not null and l.expiresAt < :cutoff")
    int deleteExpiredBefore(@Param("cutoff") Instant cutoff);
}
