package com.awfs.backend.dashboard;

import com.awfs.backend.billing.dto.BillingDtos.InvoiceStatsResponse;
import com.awfs.backend.billing.dto.BillingDtos.MonthTotal;
import com.awfs.backend.billing.service.InvoiceService;
import com.awfs.backend.billing.service.Period;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Home screen numbers. Counted in SQL so it stays fast as data grows. */
@Service
@RequiredArgsConstructor
public class DashboardService {

    static final int EXPIRING_DAYS = 7;
    static final int LAPSED_DAYS = 60;

    private final NamedParameterJdbcTemplate jdbc;
    private final InvoiceService invoiceService;
    private final Clock clock;

    public record ExpiringRow(String personCode, String displayCode, String name, String mobile, UUID photoId,
                              String programName, String programColor, UUID planId, String durationType,
                              LocalDate endDate, long daysLeft) {
    }

    public record LapsedRow(String personCode, String displayCode, String name, String mobile, UUID photoId,
                            String programName, LocalDate endedOn, long daysAgo) {
    }

    public record DashboardResponse(LocalDate today, long activeMembers, long membersWithActiveMembership,
                                    long newMembersThisMonth, long expiringCount, long lapsedCount,
                                    InvoiceStatsResponse thisMonth, int year, List<MonthTotal> monthly,
                                    List<ExpiringRow> expiring, List<LapsedRow> lapsed) {
    }

    /** Memberships whose period is current (ACTIVE, started, not ended). */
    private static final String CURRENT = "m.status = 'ACTIVE' AND m.start_date <= :today AND m.end_date >= :today";

    /** Expiring memberships (next 7 days, no renewal queued). Search: name, code or mobile. */
    private static final String EXPIRING_BASE = """
            FROM membership m
            JOIN users u ON u.id = m.member_id
            JOIN membership_plan pl ON pl.id = m.plan_id
            JOIN program p ON p.id = pl.program_id
            LEFT JOIN user_photo ph ON ph.person_code = u.person_code AND ph.is_current
            WHERE m.status = 'ACTIVE' AND u.status = 'ACTIVE'
              AND m.end_date BETWEEN :today AND :until
              AND NOT EXISTS (SELECT 1 FROM membership r JOIN membership_plan rp ON rp.id = r.plan_id
                              WHERE r.member_id = m.member_id AND rp.program_id = pl.program_id
                                AND r.status <> 'CANCELLED' AND r.start_date > m.end_date)
              AND (:q = '' OR lower(u.name) LIKE :like OR u.person_code ILIKE :like OR u.mobile LIKE :like)
            """;

    private static final String EXPIRING_COLS = """
            SELECT u.person_code, u.role, u.name, u.mobile, ph.id AS photo_id,
                   p.name AS program_name, p.color, pl.id AS plan_id, pl.duration_type, m.end_date
            """;

    /** Active members whose latest membership (any program) ended in the last 60 days, with nothing current/upcoming. */
    private static final String LAPSED_BASE = """
            FROM (
              SELECT DISTINCT ON (u.id) u.person_code, u.role, u.name, u.mobile, ph.id AS photo_id,
                     p.name AS program_name, m.end_date
              FROM membership m
              JOIN users u ON u.id = m.member_id
              JOIN membership_plan pl ON pl.id = m.plan_id
              JOIN program p ON p.id = pl.program_id
              LEFT JOIN user_photo ph ON ph.person_code = u.person_code AND ph.is_current
              WHERE u.role = 'MEMBER' AND u.status = 'ACTIVE' AND m.status <> 'CANCELLED'
              ORDER BY u.id, m.end_date DESC
            ) x
            WHERE x.end_date < :today AND x.end_date >= :since
              AND (:q = '' OR lower(x.name) LIKE :like OR x.person_code ILIKE :like OR x.mobile LIKE :like)
            """;

    /** Same JSON shape as Spring's Page (content + page metadata), so the app parses it the same way. */
    public record PageMeta(int number, int size, long totalElements, int totalPages) {
    }

    public record PagedResponse<T>(List<T> content, PageMeta page) {
    }

    private static final int TOP = 5;

    @Transactional(readOnly = true)
    public DashboardResponse get(Integer year) {
        LocalDate today = LocalDate.now(clock);
        int y = year != null ? year : today.getYear();
        var p = params(today, null)
                .addValue("monthStart", today.withDayOfMonth(1));

        long active = count("SELECT count(*) FROM users WHERE role = 'MEMBER' AND status = 'ACTIVE'", p);
        long withMembership = count("SELECT count(DISTINCT m.member_id) FROM membership m WHERE " + CURRENT, p);
        long newThisMonth = count("SELECT count(*) FROM users WHERE role = 'MEMBER' AND joining_date >= :monthStart AND joining_date <= :today", p);

        InvoiceStatsResponse month = invoiceService.stats(Period.of(null, null, false, clock));
        return new DashboardResponse(today, active, withMembership, newThisMonth,
                count("SELECT count(*) " + EXPIRING_BASE, p), count("SELECT count(*) " + LAPSED_BASE, p),
                month, y, invoiceService.monthly(y),
                queryExpiring(p, today, TOP, 0), queryLapsed(p, today, TOP, 0));
    }

    @Transactional(readOnly = true)
    public PagedResponse<ExpiringRow> expiring(String q, int page, int size) {
        LocalDate today = LocalDate.now(clock);
        var p = params(today, q);
        int sz = clampSize(size);
        long total = count("SELECT count(*) " + EXPIRING_BASE, p);
        return new PagedResponse<>(queryExpiring(p, today, sz, Math.max(page, 0) * sz), meta(page, sz, total));
    }

    @Transactional(readOnly = true)
    public PagedResponse<LapsedRow> lapsed(String q, int page, int size) {
        LocalDate today = LocalDate.now(clock);
        var p = params(today, q);
        int sz = clampSize(size);
        long total = count("SELECT count(*) " + LAPSED_BASE, p);
        return new PagedResponse<>(queryLapsed(p, today, sz, Math.max(page, 0) * sz), meta(page, sz, total));
    }

    private List<ExpiringRow> queryExpiring(MapSqlParameterSource p, LocalDate today, int limit, int offset) {
        String sql = EXPIRING_COLS + EXPIRING_BASE + " ORDER BY m.end_date, u.name LIMIT " + limit + " OFFSET " + offset;
        return jdbc.query(sql, p, (rs, i) -> {
            LocalDate end = rs.getObject("end_date", LocalDate.class);
            return new ExpiringRow(rs.getString("person_code"), label(rs.getString("role"), rs.getString("person_code")),
                    rs.getString("name"), rs.getString("mobile"), rs.getObject("photo_id", UUID.class),
                    rs.getString("program_name"), rs.getString("color"), rs.getObject("plan_id", UUID.class),
                    rs.getString("duration_type"), end, end.toEpochDay() - today.toEpochDay() + 1);
        });
    }

    private List<LapsedRow> queryLapsed(MapSqlParameterSource p, LocalDate today, int limit, int offset) {
        String sql = "SELECT x.* " + LAPSED_BASE + " ORDER BY x.end_date DESC, x.name LIMIT " + limit + " OFFSET " + offset;
        return jdbc.query(sql, p, (rs, i) -> {
            LocalDate end = rs.getObject("end_date", LocalDate.class);
            return new LapsedRow(rs.getString("person_code"), label(rs.getString("role"), rs.getString("person_code")),
                    rs.getString("name"), rs.getString("mobile"), rs.getObject("photo_id", UUID.class),
                    rs.getString("program_name"), end, today.toEpochDay() - end.toEpochDay());
        });
    }

    private static MapSqlParameterSource params(LocalDate today, String q) {
        String term = q == null ? "" : q.trim().toLowerCase(java.util.Locale.ROOT).replaceFirst("^(mem|stf|tra)-", "");
        return new MapSqlParameterSource()
                .addValue("today", today)
                .addValue("until", today.plusDays(EXPIRING_DAYS - 1))
                .addValue("since", today.minusDays(LAPSED_DAYS))
                .addValue("q", term)
                .addValue("like", "%" + term + "%");
    }

    static int clampSize(int size) {
        return Math.min(Math.max(size, 1), 100);
    }

    static PageMeta meta(int page, int size, long total) {
        return new PageMeta(Math.max(page, 0), size, total, (int) ((total + size - 1) / size));
    }

    private long count(String sql, MapSqlParameterSource p) {
        Long n = jdbc.queryForObject(sql, p, Long.class);
        return n == null ? 0 : n;
    }

    private static String label(String role, String code) {
        return com.awfs.backend.user.domain.Role.valueOf(role).display(code);
    }
}
