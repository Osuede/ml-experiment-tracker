package com.example.tracker.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ReportExporterTest {

    /** Minimal exporter: one line per run name, between a header and a footer. */
    private static class LinesExporter extends ReportExporter {
        @Override
        public String format() {
            return "lines";
        }

        @Override
        public String contentType() {
            return "text/plain";
        }

        @Override
        protected String header() {
            return "HEADER";
        }

        @Override
        protected String row(ExperimentRun run) {
            return run.getRunName();
        }

        @Override
        protected String footer() {
            return "FOOTER";
        }
    }

    private static ExperimentRun run(String runName) {
        return new RunBuilder().experiment("churn").runName(runName).metric("accuracy", 0.9).build();
    }

    private final ExperimentRun a = run("a");
    private final ExperimentRun b = run("b");
    private final ExperimentRun c = run("c");

    @Test
    void namesItsFormat() {
        assertThat(new LinesExporter().format()).isEqualTo("lines");
    }

    @Test
    void declaresItsContentType() {
        assertThat(new LinesExporter().contentType()).isEqualTo("text/plain");
    }

    @Test
    void rendersTheHeaderThenOneRowPerRunInOrderThenTheFooter() {
        assertThat(new LinesExporter().export(List.of(c, a, b))).isEqualTo("HEADER\nc\na\nb\nFOOTER\n");
    }

    @Test
    void rendersOnlyTheHeaderAndFooterWhenThereAreNoRuns() {
        assertThat(new LinesExporter().export(List.of())).isEqualTo("HEADER\nFOOTER\n");
    }

    @Test
    void leavesOutAnEmptyFooter() {
        ReportExporter noFooter = new LinesExporter() {
            @Override
            protected String footer() {
                return "";
            }
        };

        assertThat(noFooter.export(List.of(a, b))).isEqualTo("HEADER\na\nb\n");
    }

    @Test
    void aSubclassCanChangeTheRowSeparator() {
        ReportExporter jsonLike = new LinesExporter() {
            @Override
            protected String header() {
                return "[";
            }

            @Override
            protected String row(ExperimentRun run) {
                return "\"" + run.getRunName() + "\"";
            }

            @Override
            protected String footer() {
                return "]";
            }

            @Override
            protected String rowSeparator() {
                return ",\n";
            }
        };

        assertThat(jsonLike.export(List.of(a, b))).isEqualTo("[\n\"a\",\n\"b\"\n]\n");
    }

    @Test
    void rejectsANullList() {
        assertThatNullPointerException().isThrownBy(() -> new LinesExporter().export(null));
    }

    @Test
    void keyValuesWritesEachEntryAsKeyEqualsValueSeparatedBySemicolons() {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("model", "random_forest");
        values.put("maxDepth", "8");

        assertThat(ReportExporter.keyValues(values)).isEqualTo("model=random_forest;maxDepth=8");
    }

    @Test
    void keyValuesWritesNumbersAsTheyPrint() {
        Map<String, Double> metrics = new LinkedHashMap<>();
        metrics.put("accuracy", 0.91);
        metrics.put("rmse", 1.0);

        assertThat(ReportExporter.keyValues(metrics)).isEqualTo("accuracy=0.91;rmse=1.0");
    }

    @Test
    void keyValuesOfAnEmptyMapIsEmpty() {
        assertThat(ReportExporter.keyValues(Map.of())).isEmpty();
    }

    @Test
    void keyValuesLeavesEscapingToTheFormat() {
        assertThat(ReportExporter.keyValues(Map.of("note", "a,b \"q\" | p"))).isEqualTo("note=a,b \"q\" | p");
    }

    @Test
    void aSubclassCanUseKeyValuesInItsRows() {
        ReportExporter exporter = new LinesExporter() {
            @Override
            protected String row(ExperimentRun run) {
                return run.getRunName() + " " + keyValues(run.getMetrics());
            }
        };

        assertThat(exporter.export(List.of(run("rf")))).isEqualTo("HEADER\nrf accuracy=0.9\nFOOTER\n");
    }
}
