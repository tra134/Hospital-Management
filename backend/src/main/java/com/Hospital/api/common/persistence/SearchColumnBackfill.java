package com.Hospital.api.common.persistence;

import com.Hospital.api.common.util.SearchText;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Fills full_name_search for rows that existed before the column was added. Idempotent: it only
 * touches rows where the column is still null, in small batches, and a second run finds nothing.
 * It uses plain SQL so last_modified_at is not changed.
 */
@Slf4j
@Component
public class SearchColumnBackfill implements ApplicationRunner {

    static final int BATCH_SIZE = 500;

    private record Target(String table, String idColumn) {
    }

    private static final List<Target> TARGETS = List.of(
            new Target("patient", "patient_id"),
            new Target("patient_profile", "patient_profile_id"),
            new Target("staff", "staff_id")
    );

    private final JdbcTemplate jdbcTemplate;

    public SearchColumnBackfill(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        for (Target target : TARGETS) {
            int updated = backfill(target);
            if (updated > 0) {
                log.info("Backfilled full_name_search for {} rows in {}", updated, target.table());
            }
        }
    }

    private int backfill(Target target) {
        String select = "SELECT " + target.idColumn() + " AS id, full_name FROM " + target.table()
                + " WHERE full_name_search IS NULL AND full_name IS NOT NULL LIMIT " + BATCH_SIZE;
        String update = "UPDATE " + target.table() + " SET full_name_search = ? WHERE "
                + target.idColumn() + " = ?";
        int total = 0;
        while (true) {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(select);
            if (rows.isEmpty()) {
                return total;
            }
            List<Object[]> args = rows.stream()
                    .map(row -> new Object[]{SearchText.normalize((String) row.get("full_name")), row.get("id")})
                    .toList();
            jdbcTemplate.batchUpdate(update, args);
            total += rows.size();
        }
    }
}
