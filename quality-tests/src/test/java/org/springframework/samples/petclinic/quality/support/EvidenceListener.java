package org.springframework.samples.petclinic.quality.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.support.descriptor.MethodSource;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestIdentifier;
import org.junit.platform.launcher.TestPlan;

/** Produces current-run evidence independently of old Surefire XML files. */
public final class EvidenceListener implements TestExecutionListener {
    private final RunLedger ledger = new RunLedger();
    private final Map<String, Long> starts = new HashMap<>();
    private long started;

    @Override
    public void testPlanExecutionStarted(TestPlan plan) {
        started = System.nanoTime();
    }

    @Override
    public void executionStarted(TestIdentifier id) {
        if (isQualityCase(id)) {
            starts.put(id.getUniqueId(), System.nanoTime());
        }
    }

    @Override
    public void executionSkipped(TestIdentifier id, String reason) {
        if (isQualityCase(id)) {
            record(id, "skipped");
        }
    }

    @Override
    public void executionFinished(TestIdentifier id, TestExecutionResult result) {
        if (!isQualityCase(id)) {
            return;
        }
        String outcome = switch (result.getStatus()) {
            case SUCCESSFUL -> "passed";
            case ABORTED -> "aborted";
            case FAILED -> result.getThrowable().filter(AssertionError.class::isInstance)
                .isPresent() ? "failed" : "errors";
        };
        record(id, outcome);
    }

    private boolean isQualityCase(TestIdentifier id) {
        return id.isTest() && id.getSource().filter(MethodSource.class::isInstance)
            .map(MethodSource.class::cast)
            .map(source -> source.getClassName().contains(".quality.")).orElse(false);
    }

    private void record(TestIdentifier id, String outcome) {
        var source = (MethodSource) id.getSource().orElseThrow();
        String suite = source.getClassName().substring(source.getClassName().lastIndexOf('.') + 1);
        long start = starts.getOrDefault(id.getUniqueId(), System.nanoTime());
        ledger.record(id.getUniqueId(), suite, id.getDisplayName(),
            id.getTags().stream().map(tag -> tag.getName()).sorted().toList(),
            outcome, (System.nanoTime() - start) / 1_000_000_000.0);
    }

    @Override
    public void testPlanExecutionFinished(TestPlan plan) {
        if (starts.isEmpty()) {
            return; // Do not write QA claims during an upstream-only execution.
        }
        try {
            var mapper = new ObjectMapper();
            Map<String, Object> evidence = new LinkedHashMap<>(ledger.snapshot());
            evidence.put("scope", "personal Java quality tests; upstream tests excluded");
            evidence.put("database", "isolated HSQLDB in-memory; not MySQL verification");
            evidence.put("finishedAtUtc", Instant.now().toString());
            evidence.put("wallSeconds", (System.nanoTime() - started) / 1_000_000_000.0);
            evidence.put("excludedTags", System.getProperty("qa.excluded.tags", "defect"));
            Path directory = Path.of(System.getProperty("qa.evidence.directory", "target/qa-evidence"));
            Files.createDirectories(directory);
            mapper.writerWithDefaultPrettyPrinter().writeValue(directory.resolve("metrics.json").toFile(), evidence);
            var rows = (List<Map<String, Object>>) evidence.get("cases");
            StringBuilder csv = new StringBuilder("suite,name,layer,outcome,durationSeconds\n");
            for (var row : rows) {
                csv.append(csv(row.get("suite"))).append(',').append(csv(row.get("name"))).append(',')
                    .append(csv(row.get("layer"))).append(',').append(csv(row.get("outcome"))).append(',')
                    .append(row.get("durationSeconds")).append('\n');
            }
            Files.writeString(directory.resolve("cases.csv"), csv, StandardCharsets.UTF_8);
            sanitizeAllure(mapper);
        } catch (IOException error) {
            throw new IllegalStateException("cannot write sanitized QA evidence", error);
        }
    }

    private String csv(Object value) {
        return "\"" + value.toString().replace("\"", "\"\"") + "\"";
    }

    private void sanitizeAllure(ObjectMapper mapper) throws IOException {
        Path directory = Path.of(System.getProperty("allure.results.directory", "target/qa-allure-results"));
        if (!Files.isDirectory(directory)) {
            return;
        }
        try (var paths = Files.list(directory)) {
            for (Path path : paths.filter(p -> p.getFileName().toString().endsWith("-result.json")).toList()) {
                var document = (ObjectNode) mapper.readTree(path.toFile());
                var labels = mapper.createArrayNode();
                for (var label : document.withArray("labels")) {
                    if (!List.of("host", "thread").contains(label.path("name").asText())) {
                        labels.add(label);
                    }
                }
                document.set("labels", labels);
                // Raw assertion stack traces can contain workstation paths. Assertions
                // are available in local Surefire reports; portable evidence omits them.
                document.remove("statusDetails");
                mapper.writeValue(path.toFile(), document);
            }
        }
    }
}
