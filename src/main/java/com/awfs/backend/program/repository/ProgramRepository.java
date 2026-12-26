package com.awfs.backend.program.repository;

import com.awfs.backend.program.domain.Program;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface ProgramRepository extends JpaRepository<Program, UUID> {

    @EntityGraph(attributePaths = "plans")
    @Query("select p from Program p where (:active is null or p.active = :active) order by p.defaultProgram desc, lower(p.name)")
    List<Program> findAllWithPlans(Boolean active);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);

    @Modifying(flushAutomatically = true)
    @Query("update Program p set p.defaultProgram = false where p.defaultProgram = true")
    void clearDefault();
}
