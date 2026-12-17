package com.sportivo.architecture;

import com.fasterxml.jackson.databind.JsonNode;
import com.sportivo.support.PostgresIntegrationTest;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * ADR-02: the front-end types are generated from docs/openapi.yaml. This test fails
 * if a controller adds, renames or removes an endpoint without updating the contract.
 */
class OpenApiContractTest extends PostgresIntegrationTest {

    private static final Set<String> METHODS = Set.of("get", "post", "put", "patch", "delete");

    @Test
    void everyEndpointOfTheApiIsInTheContractAndViceVersa() throws Exception {
        String generated = mvc.perform(get("/v3/api-docs")).andReturn().getResponse().getContentAsString();
        Set<String> api = new TreeSet<>();
        JsonNode paths = json.readTree(generated).get("paths");
        paths.fieldNames().forEachRemaining(path -> paths.get(path).fieldNames().forEachRemaining(method -> {
            if (METHODS.contains(method)) api.add(method.toUpperCase() + " " + path);
        }));

        Set<String> contract = new TreeSet<>();
        try (Reader reader = Files.newBufferedReader(Path.of("..", "docs", "openapi.yaml"))) {
            Map<String, Object> doc = new Yaml().load(reader);
            @SuppressWarnings("unchecked")
            Map<String, Map<String, Object>> specPaths = (Map<String, Map<String, Object>>) doc.get("paths");
            specPaths.forEach((path, ops) -> ops.keySet().stream().filter(METHODS::contains)
                    .forEach(method -> contract.add(method.toUpperCase() + " " + path)));
        }

        assertThat(api).as("endpoints of the API").isEqualTo(contract);
    }
}
