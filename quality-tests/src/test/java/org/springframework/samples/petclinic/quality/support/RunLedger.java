package org.springframework.samples.petclinic.quality.support;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Test evidence contains test identifiers and timing, never payloads or credentials. */
public final class RunLedger {
    private final Map<String, Map<String, Object>> cases = new LinkedHashMap<>();

    public void record(String id, String suite, String name, List<String> tags, String outcome, double seconds) {
        String layer = tags.contains("test-infrastructure") ? "test_infrastructure" : "business";
        cases.put(id, Map.of(
            "id", id, "suite", suite, "name", name, "tags", List.copyOf(tags),
            "layer", layer, "outcome", outcome, "durationSeconds", seconds
        ));
    }

    public Map<String, Object> snapshot() {
        Map<String, Long> totals = emptyCounts();
        Map<String, Map<String, Long>> layers = new LinkedHashMap<>();
        Map<String, Map<String, Long>> suites = new LinkedHashMap<>();
        for (var entry : cases.values()) {
            increment(totals, entry.get("outcome").toString());
            increment(layers.computeIfAbsent(entry.get("layer").toString(), key -> emptyCounts()), entry.get("outcome").toString());
            increment(suites.computeIfAbsent(entry.get("suite").toString(), key -> emptyCounts()), entry.get("outcome").toString());
        }
        return Map.of("summary", totals, "layers", layers, "suites", suites, "cases", new ArrayList<>(cases.values()));
    }

    private Map<String, Long> emptyCounts() {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (String key : List.of("total", "passed", "failed", "errors", "skipped", "aborted")) {
            counts.put(key, 0L);
        }
        return counts;
    }

    private void increment(Map<String, Long> counts, String outcome) {
        counts.compute("total", (key, value) -> value + 1);
        counts.compute(outcome, (key, value) -> value + 1);
    }
}
