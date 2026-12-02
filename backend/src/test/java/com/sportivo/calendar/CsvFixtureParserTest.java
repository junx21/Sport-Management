package com.sportivo.calendar;

import com.sportivo.calendar.application.CsvFixtureParser;
import com.sportivo.calendar.application.CsvFixtureParser.InvalidCsvException;
import com.sportivo.calendar.application.CsvFixtureParser.ParsedRow;
import com.sportivo.calendar.domain.HomeAway;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CsvFixtureParserTest {

    private final CsvFixtureParser parser = new CsvFixtureParser();

    @Test
    void parsesValidRowsInAnyColumnOrder() {
        List<ParsedRow> rows = parser.parse("""
                opponent,date,time,venue,home_away
                CF Rival,2026-12-12,10:30,Campo Norte,HOME
                "AD Otro, B",13/12/2026,9:00,"Campo ""Sur""\",away
                """);
        assertThat(rows).hasSize(2).allMatch(ParsedRow::isValid);
        assertThat(rows.get(0).date()).isEqualTo(LocalDate.of(2026, 12, 12));
        assertThat(rows.get(0).time()).isEqualTo(LocalTime.of(10, 30));
        assertThat(rows.get(1).opponent()).isEqualTo("AD Otro, B");
        assertThat(rows.get(1).venue()).isEqualTo("Campo \"Sur\"");
        assertThat(rows.get(1).homeAway()).isEqualTo(HomeAway.AWAY);
    }

    @Test
    void acceptsSemicolonsAndSpanishValues() {
        List<ParsedRow> rows = parser.parse("﻿date;time;opponent;venue;home_away\n2026-12-12;10:30;Rival;Campo;Local\n");
        assertThat(rows.get(0).isValid()).isTrue();
        assertThat(rows.get(0).homeAway()).isEqualTo(HomeAway.HOME);
    }

    @Test
    void reportsEveryErrorOfAnInvalidRow() {
        List<ParsedRow> rows = parser.parse("""
                date,time,opponent,venue,home_away
                32/13/2026,25:99,,,maybe
                """);
        ParsedRow row = rows.get(0);
        assertThat(row.isValid()).isFalse();
        assertThat(row.line()).isEqualTo(2);
        assertThat(row.errors()).hasSize(5);
    }

    @Test
    void ignoresBlankLines() {
        List<ParsedRow> rows = parser.parse("date,time,opponent,venue,home_away\n\n2026-12-12,10:30,R,C,HOME\n\n");
        assertThat(rows).hasSize(1);
    }

    @Test
    void rejectsFilesWithoutRequiredColumns() {
        assertThatThrownBy(() -> parser.parse("date,time,opponent\n2026-12-12,10:00,R\n"))
                .isInstanceOf(InvalidCsvException.class).hasMessageContaining("venue");
        assertThatThrownBy(() -> parser.parse("")).isInstanceOf(InvalidCsvException.class);
    }
}
