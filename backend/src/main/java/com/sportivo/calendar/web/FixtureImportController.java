package com.sportivo.calendar.web;

import com.sportivo.calendar.application.FixtureImportService;
import com.sportivo.calendar.application.FixtureImportService.ImportPreview;
import com.sportivo.calendar.application.FixtureImportService.ImportResult;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/** UC-06 Import fixtures from CSV. */
@Tag(name = "Calendar")
@RestController
public class FixtureImportController {

    private final FixtureImportService imports;

    public FixtureImportController(FixtureImportService imports) {
        this.imports = imports;
    }

    @PostMapping(value = "/api/teams/{teamId}/fixtures/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportPreview preview(@PathVariable Long teamId, @RequestPart("file") MultipartFile file)
            throws IOException {
        return imports.preview(teamId, file.getBytes());
    }

    @PostMapping(value = "/api/teams/{teamId}/fixtures/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportResult importFixtures(@PathVariable Long teamId, @RequestPart("file") MultipartFile file,
                                       @RequestParam(defaultValue = "false") boolean onlyValid) throws IOException {
        return imports.importFixtures(teamId, file.getBytes(), onlyValid);
    }
}
