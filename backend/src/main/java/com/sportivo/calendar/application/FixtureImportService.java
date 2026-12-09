package com.sportivo.calendar.application;

import com.sportivo.calendar.application.CsvFixtureParser.InvalidCsvException;
import com.sportivo.calendar.application.CsvFixtureParser.ParsedRow;
import com.sportivo.calendar.application.CsvFixtureParser.SeasonWindow;
import com.sportivo.calendar.domain.Event;
import com.sportivo.calendar.domain.EventCreated;
import com.sportivo.calendar.domain.EventType;
import com.sportivo.calendar.persistence.EventRepository;
import com.sportivo.club.application.ClubViews.TeamView;
import com.sportivo.club.application.SquadService;
import com.sportivo.security.application.AuthorizationService;
import com.sportivo.shared.domain.BusinessRuleException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** UC-06 Import fixtures from CSV: preview first, then an atomic import. */
@Service
public class FixtureImportService {

    public static final int MAX_FILE_BYTES = 1024 * 1024; // UC-06: 1 MB
    static final Duration MATCH_DURATION = Duration.ofHours(2);

    /** A row of the preview, with its errors if it cannot be imported. */
    public record PreviewRow(int line, LocalDate date, String time, String opponent, String venue,
                             String homeAway, List<String> errors) {
    }

    public record ImportPreview(int validRows, int invalidRows, List<PreviewRow> rows) {
    }

    public record ImportResult(int imported, int skipped) {
    }

    private final CsvFixtureParser parser;
    private final EventService eventService;
    private final EventRepository events;
    private final SquadService squad;
    private final AuthorizationService authz;
    private final ApplicationEventPublisher publisher;
    private final Clock clock;
    private final ZoneId zone;

    public FixtureImportService(CsvFixtureParser parser, EventService eventService, EventRepository events,
                                SquadService squad, AuthorizationService authz, ApplicationEventPublisher publisher,
                                Clock clock, ZoneId clubZone) {
        this.parser = parser;
        this.eventService = eventService;
        this.events = events;
        this.squad = squad;
        this.authz = authz;
        this.publisher = publisher;
        this.clock = clock;
        this.zone = clubZone;
    }

    @Transactional(readOnly = true)
    public ImportPreview preview(Long teamId, byte[] file) {
        authz.requireStaffOfTeam(teamId);
        List<Candidate> candidates = validate(teamId, file);
        List<PreviewRow> rows = candidates.stream().map(Candidate::toPreview).toList();
        int valid = (int) candidates.stream().filter(Candidate::isValid).count();
        return new ImportPreview(valid, candidates.size() - valid, rows);
    }

    /**
     * Creates all valid matches in one transaction (the import is atomic). If
     * {@code onlyValid} is false and any row is invalid, nothing is imported.
     */
    @Transactional
    public ImportResult importFixtures(Long teamId, byte[] file, boolean onlyValid) {
        authz.requireStaffOfTeam(teamId);
        squad.requireTeamHasCoach(teamId);
        List<Candidate> candidates = validate(teamId, file);
        long invalid = candidates.stream().filter(c -> !c.isValid()).count();
        if (invalid > 0 && !onlyValid) {
            throw new BusinessRuleException("INVALID_ROWS",
                    invalid + " rows are invalid. Fix the file or import only the valid rows.");
        }
        List<Event> created = new ArrayList<>();
        for (Candidate c : candidates) {
            if (c.isValid()) {
                created.add(events.save(c.event()));
            }
        }
        Instant now = clock.instant();
        created.forEach(e -> publisher.publishEvent(new EventCreated(e.getId(), teamId, false, now)));
        return new ImportResult(created.size(), (int) invalid);
    }

    private List<Candidate> validate(Long teamId, byte[] file) {
        TeamView team = squad.team(teamId);
        List<ParsedRow> parsed = parse(file, team);
        Set<String> seenInFile = new HashSet<>();
        List<Candidate> result = new ArrayList<>();
        for (ParsedRow row : parsed) {
            result.add(row.isValid() ? check(teamId, team, row, seenInFile) : new Candidate(row, null, row.errors()));
        }
        return result;
    }

    private List<ParsedRow> parse(byte[] file, TeamView team) {
        if (file == null || file.length == 0) {
            throw new BusinessRuleException("EMPTY_FILE", "The file is empty.");
        }
        if (file.length > MAX_FILE_BYTES) {
            throw new BusinessRuleException("FILE_TOO_LARGE", "The maximum file size is 1 MB.");
        }
        try {
            return parser.parse(new String(file, StandardCharsets.UTF_8),
                    new SeasonWindow(team.seasonStart(), team.seasonEnd()));
        } catch (InvalidCsvException e) {
            throw new BusinessRuleException("INVALID_CSV", e.getMessage(), e);
        }
    }

    /** Applies the same rules as UC-05 to a row with a valid format, plus duplicate detection. */
    private Candidate check(Long teamId, TeamView team, ParsedRow row, Set<String> seenInFile) {
        List<String> errors = new ArrayList<>();
        Instant start = row.date().atTime(row.time()).atZone(zone).toInstant();
        Instant end = start.plus(MATCH_DURATION);
        Event event = null;
        try {
            event = eventService.newEvent(teamId, new EventCommand(EventType.MATCH, start, end, row.venue(), null,
                    row.opponent(), row.homeAway(), null), start, end, null);
            eventService.checkRules(team, event, null);
        } catch (BusinessRuleException e) {
            errors.add(e.getMessage());
        }
        String key = row.date() + "|" + row.opponent().toLowerCase(Locale.ROOT);
        if (!seenInFile.add(key)) {
            errors.add("Duplicate fixture in the file (same date and opponent)");
        } else if (isDuplicateInDatabase(teamId, row)) {
            errors.add("This fixture already exists (same date and opponent)");
        }
        return new Candidate(row, errors.isEmpty() ? event : null, errors);
    }

    private boolean isDuplicateInDatabase(Long teamId, ParsedRow row) {
        Instant dayStart = row.date().atStartOfDay(zone).toInstant();
        Instant dayEnd = row.date().plusDays(1).atStartOfDay(zone).toInstant();
        return events.fixtureExists(teamId, dayStart, dayEnd, row.opponent());
    }

    private record Candidate(ParsedRow row, Event event, List<String> errors) {

        boolean isValid() {
            return errors.isEmpty();
        }

        PreviewRow toPreview() {
            return new PreviewRow(row.line(), row.date(), row.time() == null ? null : row.time().toString(),
                    row.opponent(), row.venue(), row.homeAway() == null ? null : row.homeAway().name(), errors);
        }
    }
}
