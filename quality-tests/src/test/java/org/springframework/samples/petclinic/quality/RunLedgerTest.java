package org.springframework.samples.petclinic.quality;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.samples.petclinic.quality.support.RunLedger;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("test-infrastructure")
class RunLedgerTest {
    @Test
    void failuresSkipsAndAbortsAreNotCountedAsSuccesses() {
        var ledger = new RunLedger();
        for (String outcome : List.of("passed", "failed", "skipped", "aborted", "errors")) {
            ledger.record(outcome, "BusinessTest", outcome, List.of("business"), outcome, 0.1);
        }
        assertThat((Map<String, Long>) ledger.snapshot().get("summary"))
            .containsEntry("total", 5L).containsEntry("passed", 1L)
            .containsEntry("failed", 1L).containsEntry("skipped", 1L)
            .containsEntry("aborted", 1L).containsEntry("errors", 1L);
    }

    @Test
    void infrastructureChecksAreSeparatedFromBusinessResults() {
        var ledger = new RunLedger();
        ledger.record("one", "FlowTest", "business", List.of("business"), "passed", 0.4);
        ledger.record("two", "RunLedgerTest", "report", List.of("test-infrastructure"), "passed", 0.1);
        var layers = (Map<String, Map<String, Long>>) ledger.snapshot().get("layers");
        assertThat(layers.get("business")).containsEntry("total", 1L);
        assertThat(layers.get("test_infrastructure")).containsEntry("total", 1L);
    }

    @Test
    void eachInvocationHasOneFinalResult() {
        var ledger = new RunLedger();
        ledger.record("same-id", "FlowTest", "case", List.of("business"), "passed", 0.2);
        ledger.record("same-id", "FlowTest", "case", List.of("business"), "failed", 0.3);
        assertThat((Map<String, Long>) ledger.snapshot().get("summary"))
            .containsEntry("total", 1L).containsEntry("passed", 0L).containsEntry("failed", 1L);
    }

    @Test
    void emptyRunsHaveNoInventedPasses() {
        assertThat((Map<String, Long>) new RunLedger().snapshot().get("summary"))
            .containsEntry("total", 0L).containsEntry("passed", 0L);
    }
}
