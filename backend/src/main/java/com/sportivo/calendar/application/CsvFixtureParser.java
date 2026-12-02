package com.sportivo.calendar.application;

import com.sportivo.calendar.domain.HomeAway;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Parses the fixtures file of UC-06. Required columns: date, time, opponent, venue,
 * home_away (any order, comma or semicolon separated, quotes allowed).
 * It only checks the format of each row; the business rules are in FixtureImportService.
 */
@Component
public class CsvFixtureParser {

    public static final List<String> REQUIRED_COLUMNS = List.of("date", "time", "opponent", "venue", "home_away");
    private static final List<DateTimeFormatter> DATE_FORMATS = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE, DateTimeFormatter.ofPattern("d/M/uuuu"),
            DateTimeFormatter.ofPattern("d-M-uuuu"));
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("H:mm");

    /** One line of the file. Fields are null when they could not be parsed. */
    public record ParsedRow(int line, LocalDate date, LocalTime time, String opponent, String venue,
                            HomeAway homeAway, List<String> errors) {

        public boolean isValid() {
            return errors.isEmpty();
        }
    }

    public static class InvalidCsvException extends RuntimeException {
        public InvalidCsvException(String message) {
            super(message);
        }
    }

    public List<ParsedRow> parse(String content) {
        String text = content.startsWith("﻿") ? content.substring(1) : content; // Excel BOM
        List<String> lines = text.lines().toList();
        if (lines.isEmpty()) throw new InvalidCsvException("The file is empty.");
        char separator = lines.get(0).contains(";") && !lines.get(0).contains(",") ? ';' : ',';

        List<String> header = split(lines.get(0), separator).stream()
                .map(h -> h.trim().toLowerCase(Locale.ROOT)).toList();
        Map<String, Integer> index = new HashMap<>();
        for (int i = 0; i < header.size(); i++) index.put(header.get(i), i);
        List<String> missing = REQUIRED_COLUMNS.stream().filter(c -> !index.containsKey(c)).toList();
        if (!missing.isEmpty()) {
            throw new InvalidCsvException("Missing required columns: " + String.join(", ", missing));
        }

        List<ParsedRow> rows = new ArrayList<>();
        for (int n = 1; n < lines.size(); n++) {
            String line = lines.get(n);
            if (line.isBlank()) continue;
            List<String> cells = split(line, separator);
            rows.add(parseRow(n + 1, cells, index));
        }
        return rows;
    }

    private ParsedRow parseRow(int lineNumber, List<String> cells, Map<String, Integer> index) {
        List<String> errors = new ArrayList<>();
        String rawDate = cell(cells, index, "date");
        String rawTime = cell(cells, index, "time");
        String opponent = cell(cells, index, "opponent");
        String venue = cell(cells, index, "venue");
        String rawHomeAway = cell(cells, index, "home_away");

        LocalDate date = parseDate(rawDate);
        if (date == null) errors.add("Invalid date '" + rawDate + "' (use YYYY-MM-DD or DD/MM/YYYY)");
        LocalTime time = null;
        try {
            time = LocalTime.parse(rawTime, TIME_FORMAT);
        } catch (DateTimeParseException e) {
            errors.add("Invalid time '" + rawTime + "' (use HH:MM)");
        }
        if (opponent.isEmpty()) errors.add("The opponent is required");
        else if (opponent.length() > 100) errors.add("The opponent is too long (max 100)");
        if (venue.isEmpty()) errors.add("The venue is required");
        else if (venue.length() > 150) errors.add("The venue is too long (max 150)");
        HomeAway homeAway = parseHomeAway(rawHomeAway);
        if (homeAway == null) errors.add("Invalid home_away '" + rawHomeAway + "' (use HOME or AWAY)");

        return new ParsedRow(lineNumber, date, time, opponent.isEmpty() ? null : opponent,
                venue.isEmpty() ? null : venue, homeAway, errors);
    }

    private static String cell(List<String> cells, Map<String, Integer> index, String column) {
        int i = index.get(column);
        return i < cells.size() ? cells.get(i).trim() : "";
    }

    private static LocalDate parseDate(String raw) {
        for (DateTimeFormatter format : DATE_FORMATS) {
            try {
                return LocalDate.parse(raw, format);
            } catch (DateTimeParseException ignored) {
                // try next format
            }
        }
        return null;
    }

    static HomeAway parseHomeAway(String raw) {
        return switch (raw.trim().toUpperCase(Locale.ROOT)) {
            case "HOME", "H", "LOCAL", "CASA", "L" -> HomeAway.HOME;
            case "AWAY", "A", "VISITANTE", "FUERA", "V" -> HomeAway.AWAY;
            default -> null;
        };
    }

    /** Minimal RFC 4180 splitter: quoted fields may contain the separator and "" escapes. */
    static List<String> split(String line, char separator) {
        List<String> out = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else if (c == '"') {
                    quoted = false;
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == separator) {
                out.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        out.add(current.toString());
        return out;
    }
}
