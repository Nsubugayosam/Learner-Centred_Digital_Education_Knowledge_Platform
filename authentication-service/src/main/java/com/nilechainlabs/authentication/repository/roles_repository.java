package com.nilechainlabs.authentication.repository;

import com.nilechainlabs.authentication.model.roles;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;

public interface roles_repository extends JpaRepository<roles, UUID> {
    java.util.List<roles> findAllByOrderByCreatedAtDesc();
    Optional<roles> findByRoleName(String roleName);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM roles r WHERE r.id = :id")
    Optional<roles> findByIdForUpdate(@Param("id") UUID id);
}
