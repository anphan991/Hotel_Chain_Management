package com.hotel.chain.repository;

import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.enums.Role;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {
    Optional<Account> findByUsername(String username);
    Optional<Account> findByEmail(String email);
    Optional<Account> findByEmailIgnoreCase(String email);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    boolean existsByUsernameIgnoreCase(String username);
    boolean existsByEmailIgnoreCase(String email);
    List<Account> findByBranchId(Long branchId);
    List<Account> findByBranchIdAndRoleInOrderByFullNameAscIdAsc(Long branchId, Collection<Role> roles);
    boolean existsByIdAndIsActiveTrueAndRoleAndBranchId(Long id, Role role, Long branchId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Account a WHERE a.id = :id")
    Optional<Account> findByIdForUpdate(@Param("id") Long id);

    List<Account> findByRole(Role role);
    Optional<Account> findByConfirmationToken(String confirmationToken);
    Optional<Account> findByPasswordResetToken(String passwordResetToken);

    @Query("""
        SELECT a
        FROM Account a
        LEFT JOIN FETCH a.branch
        WHERE LOWER(a.username) = LOWER(:identifier)
           OR LOWER(a.email) = LOWER(:identifier)
        """)
    Optional<Account> findByIdentifier(@Param("identifier") String identifier);
}
