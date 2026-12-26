package com.awfs.backend.program.domain;

import com.awfs.backend.common.entity.BaseEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "program")
public class Program extends BaseEntity {

    @Column(nullable = false, length = 60)
    private String name;

    @Column(columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10, updatable = false)
    private ProgramColor color;

    @Column(name = "is_default", nullable = false)
    private boolean defaultProgram;

    @Column(name = "requires_trainer", nullable = false)
    private boolean requiresTrainer;

    @Column(nullable = false)
    private boolean active = true;

    @OneToMany(mappedBy = "program", cascade = CascadeType.PERSIST)
    @OrderBy("durationMonths ASC, createdAt DESC")
    private List<MembershipPlan> plans = new ArrayList<>();
}
