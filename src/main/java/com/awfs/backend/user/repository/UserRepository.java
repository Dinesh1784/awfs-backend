package com.awfs.backend.user.repository;

import com.awfs.backend.user.domain.Role;
import com.awfs.backend.user.domain.User;
import com.awfs.backend.user.domain.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    boolean existsByMobile(String mobile);

    boolean existsByMobileAndIdNot(String mobile, UUID id);

    Optional<User> findByPersonCode(String personCode);

    long countByRole(Role role);

    long countByStatus(UserStatus status);

    @Query("""
            select u from User u
            where (:role is null or u.role = :role)
              and (:status is null or u.status = :status)
            """)
    Page<User> findAllFiltered(@Param("role") Role role,
                               @Param("status") UserStatus status,
                               Pageable pageable);

    /**
     * Front-desk search (digits/code must be non-null; pass a non-matching value to skip): exact mobile, mobile ending with digits, exact person code,
     * or name contains (case-insensitive). Includes inactive users.
     */
    @Query("""
            select u from User u
            where (:role is null or u.role = :role)
              and (
                    u.mobile = :term
                 or u.mobile like concat('%', :digits)
                 or upper(u.personCode) = upper(:code)
                 or lower(u.name) like lower(concat('%', :term, '%'))
              )
            """)
    Page<User> search(@Param("term") String term,
                      @Param("digits") String digits,
                      @Param("code") String code,
                      @Param("role") Role role,
                      Pageable pageable);
}
