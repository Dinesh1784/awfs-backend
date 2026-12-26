package com.awfs.backend.program.domain;

import com.awfs.backend.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Current price for a program + duration. Prices are not versioned: the price at sale time is
 * copied into membership.price and invoice_item.amount.
 */
@Getter
@Setter
@Entity
@Table(name = "membership_plan")
public class MembershipPlan extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "program_id", nullable = false, updatable = false)
    private Program program;

    @Enumerated(EnumType.STRING)
    @Column(name = "duration_type", nullable = false, length = 12, updatable = false)
    private DurationType durationType;

    @Column(name = "duration_months", nullable = false, updatable = false)
    private Short durationMonths;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(columnDefinition = "text")
    private String description;

    @Column(nullable = false)
    private boolean active = true;
}
