package com.sportivo.architecture;

import com.sportivo.availability.domain.Availability;
import com.sportivo.shared.domain.FieldLimits;
import com.sportivo.support.PostgresIntegrationTest;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** IT-13 (NFR-M4) and W4: the schema created by Flyway and the constants of the code. */
class SchemaIntegrationTest extends PostgresIntegrationTest {

    private int length(String table, String column) {
        return data.jdbc().queryForObject("""
                select character_maximum_length from information_schema.columns
                where table_schema = 'public' and table_name = ? and column_name = ?""",
                Integer.class, table, column);
    }

    @Test
    void allMigrationsApplyToAnEmptyDatabase() {
        Integer tables = data.jdbc().queryForObject("""
                select count(*) from information_schema.tables
                where table_schema = 'public' and table_type = 'BASE TABLE'
                  and table_name <> 'flyway_schema_history'""", Integer.class);
        // 20 tables of Section 4.3 + delivery_failure (W3) + delivery_stats (G5)
        assertThat(tables).isEqualTo(22);
        Integer failed = data.jdbc().queryForObject(
                "select count(*) from flyway_schema_history where not success", Integer.class);
        assertThat(failed).isZero();
    }

    @Test
    void columnLengthsMatchTheConstantsOfTheCode() {
        assertThat(length("availability", "reason_note")).isEqualTo(Availability.MAX_NOTE_LENGTH);
        assertThat(length("absence", "note")).isEqualTo(Availability.MAX_NOTE_LENGTH);
        assertThat(length("app_user", "email")).isEqualTo(FieldLimits.EMAIL);
        assertThat(length("app_user", "full_name")).isEqualTo(FieldLimits.NAME);
        assertThat(length("event", "venue")).isEqualTo(FieldLimits.VENUE);
        assertThat(length("match_detail", "opponent")).isEqualTo(FieldLimits.NAME);
        assertThat(length("announcement", "body")).isEqualTo(FieldLimits.BODY);
        assertThat(length("announcement", "title")).isEqualTo(FieldLimits.TITLE);
        assertThat(length("call_up", "meeting_point")).isEqualTo(FieldLimits.VENUE);
        assertThat(length("call_up", "formation")).isEqualTo(FieldLimits.FORMATION);
        assertThat(length("notification", "link")).isEqualTo(FieldLimits.LINK);
    }
}
