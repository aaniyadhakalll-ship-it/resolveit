package com.resolveit.reporting;

import com.resolveit.category.CategoryKind;
import com.resolveit.common.exception.BadRequestException;
import com.resolveit.common.exception.ForbiddenException;
import com.resolveit.incident.Priority;
import com.resolveit.reporting.dto.ReportDtos.CategoryCount;
import com.resolveit.reporting.dto.ReportDtos.PriorityCount;
import com.resolveit.reporting.dto.ReportDtos.Summary;
import com.resolveit.reporting.dto.ReportDtos.TrendPoint;
import com.resolveit.user.Role;
import com.resolveit.user.User;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Dashboard statistics (FR-50 to FR-52).
 *
 * <p>Reports are aggregate questions ("how many per category?"), which SQL answers directly and
 * efficiently. So here we write SQL by hand with {@link NamedParameterJdbcTemplate}, instead of
 * loading thousands of entities into Java just to count them. {@code :name} placeholders are
 * filled safely by the driver, so this is not vulnerable to SQL injection.
 */
@Service
public class ReportService {

    private static final String ACTIVE_STATUSES = "('OPEN', 'IN_PROGRESS', 'PENDING')";
    private static final int MAX_TREND_DAYS = 366;

    private final NamedParameterJdbcTemplate jdbc;
    private final Clock clock;

    public ReportService(NamedParameterJdbcTemplate jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Summary summary(User actor) {
        requireAdmin(actor);
        String sql = """
                SELECT count(*)                                                                     AS total,
                       count(*) FILTER (WHERE status IN %1$s)                                       AS open,
                       count(*) FILTER (WHERE status IN %1$s AND assignee_id IS NULL)               AS unassigned_open,
                       count(*) FILTER (WHERE priority = 'CRITICAL')                                AS critical,
                       count(*) FILTER (WHERE priority = 'CRITICAL' AND status IN %1$s)             AS critical_open,
                       count(*) FILTER (WHERE resolved_at IS NOT NULL)                              AS resolved,
                       avg(EXTRACT(EPOCH FROM (resolved_at - created_at)) / 3600.0)
                           FILTER (WHERE resolved_at IS NOT NULL)                                   AS avg_hours,
                       count(*) FILTER (WHERE priority_source = 'MANUAL')                           AS manual_overrides
                FROM incidents
                """.formatted(ACTIVE_STATUSES);
        return jdbc.queryForObject(sql, Map.of(), (rs, rowNum) -> {
            BigDecimal avg = rs.getBigDecimal("avg_hours");
            return new Summary(
                    rs.getLong("total"),
                    rs.getLong("open"),
                    rs.getLong("unassigned_open"),
                    rs.getLong("critical"),
                    rs.getLong("critical_open"),
                    rs.getLong("resolved"),
                    avg == null ? null : avg.setScale(1, RoundingMode.HALF_UP).doubleValue(),
                    rs.getLong("manual_overrides"));
        });
    }

    /** Count per priority. All four priorities are always returned, with 0 where there are none. */
    @Transactional(readOnly = true)
    public List<PriorityCount> byPriority(boolean openOnly, User actor) {
        requireAdmin(actor);
        String sql = "SELECT priority, count(*) AS cnt FROM incidents "
                + (openOnly ? "WHERE status IN " + ACTIVE_STATUSES + " " : "")
                + "GROUP BY priority";
        Map<Priority, Long> counts = new EnumMap<>(Priority.class);
        jdbc.query(sql, Map.of(), rs -> {
            counts.put(Priority.valueOf(rs.getString("priority")), rs.getLong("cnt"));
        });
        return Arrays.stream(Priority.values())
                .map(p -> new PriorityCount(p, counts.getOrDefault(p, 0L)))
                .toList();
    }

    /** Count per category, including categories with no tickets. */
    @Transactional(readOnly = true)
    public List<CategoryCount> byCategory(boolean openOnly, User actor) {
        requireAdmin(actor);
        String sql = """
                SELECT c.id, c.name, c.kind, count(i.id) AS cnt
                FROM incident_categories c
                LEFT JOIN incidents i ON i.category_id = c.id %s
                GROUP BY c.id, c.name, c.kind
                ORDER BY cnt DESC, c.name
                """.formatted(openOnly ? "AND i.status IN " + ACTIVE_STATUSES : "");
        return jdbc.query(sql, Map.of(), (rs, rowNum) -> new CategoryCount(
                rs.getLong("id"), rs.getString("name"), CategoryKind.valueOf(rs.getString("kind")), rs.getLong("cnt")));
    }

    /**
     * Tickets created vs resolved per day or week.
     * {@code generate_series} makes one row per period, so empty days show as 0 instead of
     * disappearing from the chart.
     */
    @Transactional(readOnly = true)
    public List<TrendPoint> trends(LocalDate from, LocalDate to, String interval, User actor) {
        requireAdmin(actor);
        LocalDate today = LocalDate.now(clock.withZone(ZoneOffset.UTC));
        LocalDate end = to != null ? to : today;
        LocalDate start = from != null ? from : end.minusDays(29);
        if (start.isAfter(end)) {
            throw new BadRequestException("'from' must be on or before 'to'");
        }
        if (ChronoUnit.DAYS.between(start, end) > MAX_TREND_DAYS) {
            throw new BadRequestException("Date range can be at most " + MAX_TREND_DAYS + " days");
        }
        String unit = switch (interval == null ? "day" : interval) {
            case "day" -> "day";
            case "week" -> "week";
            default -> throw new BadRequestException("interval must be 'day' or 'week'");
        };

        String sql = """
                WITH periods AS (
                    SELECT generate_series(
                               date_trunc(:unit, CAST(:start AS timestamp)),
                               date_trunc(:unit, CAST(:end AS timestamp)),
                               CAST(:step AS interval)) AS period_start
                )
                SELECT CAST(p.period_start AS date) AS period_start,
                       (SELECT count(*) FROM incidents i
                         WHERE i.created_at >= p.period_start
                           AND i.created_at <  p.period_start + CAST(:step AS interval)) AS created,
                       (SELECT count(*) FROM incidents i
                         WHERE i.resolved_at >= p.period_start
                           AND i.resolved_at <  p.period_start + CAST(:step AS interval)) AS resolved
                FROM periods p
                ORDER BY p.period_start
                """;
        var params = new MapSqlParameterSource()
                .addValue("unit", unit)
                .addValue("start", start)
                .addValue("end", end)
                .addValue("step", "1 " + unit);
        return jdbc.query(sql, params, (rs, rowNum) -> new TrendPoint(
                rs.getObject("period_start", LocalDate.class), rs.getLong("created"), rs.getLong("resolved")));
    }

    private static void requireAdmin(User actor) {
        if (actor.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Administrator access required");
        }
    }
}
