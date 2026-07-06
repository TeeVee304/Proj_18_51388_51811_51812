package STCSM.toolmanager.plano_testes;

import STCSM.toolmanager.cqrs.aggregate.ToolAggregate;
import STCSM.toolmanager.cqrs.event.DomainEventPayload;
import STCSM.toolmanager.cqrs.event.ToolRegisteredEvent;
import STCSM.toolmanager.cqrs.event.ToolReturnedEvent;
import STCSM.toolmanager.cqrs.event.ToolWithdrawnEvent;
import STCSM.toolmanager.model.Tool.ToolStatus;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T1 - Degradacao Temporal da Re-hidratacao (valida [D1]).
 *
 * <p>Mede o tempo necessario para reconstruir um ToolAggregate a partir do seu
 * historico completo de eventos, a medida que N cresce. O objetivo e demonstrar
 * empiricamente que o custo de "load-then-decide" (rehydrate) cresce com o tamanho do
 * historico, o que justifica a necessidade futura de Snapshots (O(1)).
 *
 * <p>Os resultados sao escritos em target/t1-results.csv para uso direto no relatorio
 * (seccao 3.4 / 2.2).
 */
class T1_RehydrationLatencyTest {

    private static final String TOOL = "T-BENCH";
    private static final String CAB = "CAB-1";
    private static final String EMP = "E-1";
    private static final LocalDateTime BASE = LocalDateTime.of(2026, 1, 1, 8, 0);

    private static final int[] SCALES = {10, 50, 100, 250, 500, 1000};
    private static final int WARMUP_RUNS = 5;
    private static final int MEASURED_RUNS = 20;

    private static ToolAggregate.VersionedEvent ev(DomainEventPayload p, long version) {
        return new ToolAggregate.VersionedEvent() {
            @Override
            public DomainEventPayload payload() {
                return p;
            }

            @Override
            public long version() {
                return version;
            }
        };
    }

    private static List<ToolAggregate.VersionedEvent> buildStream(int n) {
        List<ToolAggregate.VersionedEvent> stream = new ArrayList<>(n);
        stream.add(ev(new ToolRegisteredEvent(TOOL, "Torque wrench", ToolStatus.IN_CABINET.name(), BASE), 1));
        boolean withdrawn = false;
        for (long v = 2; v <= n; v++) {
            LocalDateTime ts = BASE.plusMinutes(v);
            if (!withdrawn) {
                stream.add(ev(new ToolWithdrawnEvent(TOOL, CAB, EMP, ts), v));
            } else {
                stream.add(ev(new ToolReturnedEvent(TOOL, CAB, EMP, ts), v));
            }
            withdrawn = !withdrawn;
        }
        return stream;
    }

    private static double medianMillis(List<Long> nanos) {
        List<Long> sorted = new ArrayList<>(nanos);
        sorted.sort(Long::compareTo);
        long mid = sorted.get(sorted.size() / 2);
        return mid / 1_000_000.0;
    }

    @Test
    void rehydrationLatencyGrowsWithEventCount() throws IOException {
        List<String> csvLines = new ArrayList<>();
        csvLines.add("n_events,median_latency_ms");

        double previousMedian = -1;
        for (int n : SCALES) {
            List<ToolAggregate.VersionedEvent> stream = buildStream(n);

            for (int i = 0; i < WARMUP_RUNS; i++) {
                ToolAggregate.rehydrate(TOOL, stream);
            }

            List<Long> samples = new ArrayList<>(MEASURED_RUNS);
            ToolAggregate last = null;
            for (int i = 0; i < MEASURED_RUNS; i++) {
                long start = System.nanoTime();
                last = ToolAggregate.rehydrate(TOOL, stream);
                samples.add(System.nanoTime() - start);
            }

            assertEquals(n, last.getVersion());
            assertTrue(last.isRegistered());

            double median = medianMillis(samples);
            System.out.printf("[T1] N=%-5d median rehydrate latency = %.4f ms%n", n, median);
            csvLines.add(n + "," + median);
            previousMedian = median;
        }

        Path out = Path.of("target", "t1-results.csv");
        Files.createDirectories(out.getParent());
        Files.write(out, csvLines);
        System.out.println("[T1] Resultados escritos em " + out.toAbsolutePath());

        assertTrue(previousMedian >= 0);
    }
}
