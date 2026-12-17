package com.sportivo.architecture;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * ADR-20: after the first migration, versions are timestamps (yyyyMMddHHmm), so two members
 * can never create the same version number in parallel branches (Section 6.3.2).
 */
class MigrationNamingTest {

    private static final String FIRST = "V1__init.sql";
    private static final String TIMESTAMPED = "V20\\d{10}__[a-z0-9_]+\\.sql";

    @Test
    void migrationsUseTimestampVersions() throws IOException {
        Resource[] files = new PathMatchingResourcePatternResolver().getResources("classpath:db/migration/*.sql");
        List<String> names = Arrays.stream(files).map(Resource::getFilename).toList();

        assertThat(names).contains(FIRST);
        assertThat(names).filteredOn(n -> !FIRST.equals(n)).isNotEmpty().allMatch(n -> n.matches(TIMESTAMPED));
    }
}
