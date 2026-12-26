package com.awfs.backend.user.repository;

import com.awfs.backend.user.domain.UserPhoto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserPhotoRepository extends JpaRepository<UserPhoto, UUID> {

    Optional<UserPhoto> findByPersonCodeAndCurrentTrue(String personCode);

    Optional<UserPhoto> findByIdAndPersonCode(UUID id, String personCode);

    boolean existsByPersonCodeAndCurrentTrue(String personCode);

    /** Current photo id without loading the image bytes. */
    @Query("select p.id from UserPhoto p where p.personCode = :personCode and p.current = true")
    Optional<UUID> findCurrentId(@Param("personCode") String personCode);

    List<UserPhoto> findByPersonCodeOrderByCreatedAtDesc(String personCode);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update UserPhoto p set p.current = false where p.personCode = :personCode and p.current = true")
    int clearCurrent(@Param("personCode") String personCode);
}
