package com.sportivo.calendar.application;

import com.sportivo.calendar.domain.HomeAway;
import com.sportivo.shared.domain.FieldLimits;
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
import java.util.Optional;

/**
 * Parses the fixtures file of UC-06. Required columns: date, time, opponent, venue,
 * home_away (any order, comma or semicolon separated, quotes allowed).
 *
 * <p>W1 (Section 5.3.3): {@link #parseRow} only coordinates the work and every column has
 * its own small method that returns the value and adds its errors to a shared list.
 */
@Component
public class CsvFixtureParser {

    public static final String DATE = "date";
    public static final String TIME = "time";
    public static final String OPPONENT = "opponent";
    public static final String VENUE = "venue";
    public static final String HOME_AWAY = "home_away";
    public static final List<String> REQUIRED_COLUMNS = List.of(DATE, TIME, OPPONENT, VENUE, HOME_AWAY);

    public static final int MAX_OPPONENT = FieldLimits.NAME;
    public static final int MAX_VENUE = FieldLimits.VENUE;

    private static final char QUOTE = '"';
    private static final char COMMA = ',';
    private static final char SEMICOLON = ';';
    private static final String BOM = "﻿";
    private static final List<DateTimeFormatter> DATE_FORMATS = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE, DateTimeFormatter.ofPattern("d/M/uuuu"),
            DateTimeFormatter.ofPattern("d-M-uuuu"));
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("H:mm");
    private static final Map<String, HomeAway> HOME_AWAY_VALUES = Map.of(
            "HOME", HomeAway.HOME, "H", HomeAway.HOME, "LOCAL", HomeAway.HOME, "CASA", HomeAway.HOME,
            "L", HomeAway.HOME,
            "AWAY", HomeAway.AWAY, "A", HomeAway.AWAY, "VISITANTE", HomeAway.AWAY, "FUERA", HomeAway.AWAY,
            "V", HomeAway.AWAY);

    /** The dates a fixture can have (the season of the team). Null limits mean "no limit". */
    public record SeasonWindow(LocalDate start, LocalDate end) {

        public static final SeasonWindow ANY = new SeasonWindow(null, null);

        boolean contains(LocalDate date) {
            return (start == null || !date.isBefore(start)) && (end == null || !date.isAfter(end));
        }
    }

    /** One line of the file. Fields are null when they could not be parsed. */
    public record ParsedRow(int line, LocalDate date, LocalTime time, String opponent, String venue,
                            HomeAway homeAway, List<String> errors) {

        public boolean isValid() {
            return errors.isEmpty();
        }
    }

    public static class InvalidCsvException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        public InvalidCsvException(String message) {
            super(message);
        }
    }

    public List<ParsedRow> parse(String content) {
        return parse(content, SeasonWindow.ANY);
    }

    public List<ParsedRow> parse(String content, SeasonWindow season) {
        String text = content.startsWith(BOM) ? content.substring(BOM.length()) : content;
        List<String> lines = text.lines().toList();
        if (lines.isEmpty()) {
            throw new InvalidCsvException("The file is empty.");
        }
        char separator = separatorOf(lines.get(0));
        Map<String, Integer> index = headerIndex(lines.get(0), separator);
        List<ParsedRow> rows = new ArrayList<>();
        for (int n = 1; n < lines.size(); n++) {
            String line = lines.get(n);
            if (!line.isBlank()) {
                rows.add(parseRow(n + 1, split(line, separator), index, season));
            }
        }
        return rows;
    }

    /** Coordinates the validation of the five columns (cyclomatic complexity 1). */
    ParsedRow parseRow(int lineNumber, List<String> cells, Map<String, Integer> index, SeasonWindow season) {
        List<String> errors = new ArrayList<>();
        Optional<LocalDate> date = parseDate(cell(cells, index, DATE), season, errors);
        Optional<LocalTime> time = parseTime(cell(cells, index, TIME), errors);
        String opponent = requireText(cell(cells, index, OPPONENT), OPPONENT, MAX_OPPONENT, errors);
        String venue = requireText(cell(cells, index, VENUE), VENUE, MAX_VENUE, errors);
        Optional<HomeAway> homeAway = parseHomeAway(cell(cells, index, HOME_AWAY), errors);
        return new ParsedRow(lineNumber, date.orElse(null), time.orElse(null), opponent, venue,
                homeAway.orElse(null), errors);
    }

    static Optional<LocalDate> parseDate(String raw, SeasonWindow season, List<String> errors) {
        Optional<LocalDate> date = DATE_FORMATS.stream()
                .map(format -> tryParseDate(raw, format))
                .flatMap(Optional::stream)
                .findFirst();
        if (date.isEmpty()) {
            errors.add("Invalid date '" + raw + "' (use YYYY-MM-DD or DD/MM/YYYY)");
        } else if (!season.contains(date.get())) {
            errors.add("The date " + date.get() + " is outside the season");
        }
        return date;
    }

    private static Optional<LocalDate> tryParseDate(String raw, DateTimeFormatter format) {
        try {
            return Optional.of(LocalDate.parse(raw, format));
        } catch (DateTimeParseException ignored) {
            return Optional.empty();
        }
    }

    static Optional<LocalTime> parseTime(String raw, List<String> errors) {
        try {
            return Optional.of(LocalTime.parse(raw, TIME_FORMAT));
        } catch (DateTimeParseException e) {
            errors.add("Invalid time '" + raw + "' (use HH:MM)");
            return Optional.empty();
        }
    }

    static String requireText(String raw, String column, int maxLength, List<String> errors) {
        if (raw.isEmpty()) {
            errors.add("The " + column + " is required");
            return null;
        }
        if (raw.length() > maxLength) {
            errors.add("The " + column + " is too long (max " + maxLength + ")");
        }
        return raw;
    }

    static Optional<HomeAway> parseHomeAway(String raw, List<String> errors) {
        Optional<HomeAway> value = Optional.ofNullable(HOME_AWAY_VALUES.get(raw.trim().toUpperCase(Locale.ROOT)));
        if (value.isEmpty()) {
            errors.add("Invalid home_away '" + raw + "' (use HOME or AWAY)");
        }
        return value;
    }

    private static char separatorOf(String header) {
        return header.indexOf(SEMICOLON) >= 0 && header.indexOf(COMMA) < 0 ? SEMICOLON : COMMA;
    }

    private static Map<String, Integer> headerIndex(String headerLine, char separator) {
        List<String> header = split(headerLine, separator).stream()
                .map(h -> h.trim().toLowerCase(Locale.ROOT)).toList();
        Map<String, Integer> index = new HashMap<>();
        for (int i = 0; i < header.size(); i++) {
            index.put(header.get(i), i);
        }
        List<String> missing = REQUIRED_COLUMNS.stream().filter(c -> !index.containsKey(c)).toList();
        if (!missing.isEmpty()) {
            throw new InvalidCsvException("Missing required columns: " + String.join(", ", missing));
        }
        return index;
    }

    private static String cell(List<String> cells, Map<String, Integer> index, String column) {
        int i = index.get(column);
        return i < cells.size() ? cells.get(i).trim() : "";
    }

    /** Minimal RFC 4180 splitter: quoted fields may contain the separator and "" escapes. */
    static List<String> split(String line, char separator) {
        List<String> out = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        int i = 0;
        while (i < line.length()) {
            char c = line.charAt(i);
            boolean escapedQuote = quoted && c == QUOTE && i + 1 < line.length() && line.charAt(i + 1) == QUOTE;
            if (escapedQuote) {
                current.append(QUOTE);
                i++;
            } else if (c == QUOTE) {
                quoted = !quoted;
            } else if (c == separator && !quoted) {
                out.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
            i++;
        }
        out.add(current.toString());
        return out;
    }
}
