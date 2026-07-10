package STCSM.toolmanager.plano_testes;

import STCSM.toolmanager.cqrs.aggregate.AggregateConcurrencyException;
import STCSM.toolmanager.cqrs.aggregate.EventSourcedToolRepository;
import STCSM.toolmanager.cqrs.event.EventTypeRegistry;
import STCSM.toolmanager.cqrs.event.ToolRegisteredEvent;
import STCSM.toolmanager.model.Tool.ToolStatus;
import STCSM.toolmanager.repository.EventStoreRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T4 - Prevencao de Duplicacoes via OCC (valida [D4]).
 *
 * <p>Ao contrario do CommandHandlerTest (que usa mocks), este teste usa o
 * EventSourcedToolRepository real contra uma base H2 real, para provar que a
 * restricao de unicidade (aggregateId, aggregateVersion) do domain_event rejeita
 * mesmo escritas verdadeiramente concorrentes (multiplas threads a tentar gravar a
 * MESMA versao ao mesmo tempo), nao apenas um cenario simulado com excecoes mockadas.
 */
@DataJpaTest
class T4_ConcurrentDuplicateRejectionTest {

    @Autowired
    private EventStoreRepository eventStoreRepository;

    @Test
    void onlyOneConcurrentWriterWinsPerVersion() throws InterruptedException {
        ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        EventSourcedToolRepository repo = new EventSourcedToolRepository(
                eventStoreRepository, new EventTypeRegistry(), objectMapper);

        String toolId = "T-CONC-1";
        repo.appendGenesis(new ToolRegisteredEvent(toolId, "Torque wrench",
                ToolStatus.IN_CABINET.name(), LocalDateTime.now()));

        int threads = 20;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger accepted = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            final String employeeId = "E-" + i;
            pool.submit(() -> {
                ready.countDown();
                try {
                    go.await();
                    repo.save(toolId, 1L, List.of(
                            new STCSM.toolmanager.cqrs.event.ToolWithdrawnEvent(
                                    toolId, "CAB-1", employeeId, LocalDateTime.now())));
                    accepted.incrementAndGet();
                } catch (AggregateConcurrencyException e) {
                    rejected.incrementAndGet();
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                }
            });
        }

        ready.await(5, TimeUnit.SECONDS);
        long start = System.nanoTime();
        go.countDown();
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;

        System.out.printf("[T4] %d escritores concorrentes -> aceites=%d rejeitados=%d em %d ms%n",
                threads, accepted.get(), rejected.get(), elapsedMs);

        assertEquals(1, accepted.get(), "exactly one concurrent writer should win the version race");
        assertEquals(threads - 1, rejected.get(), "every other concurrent writer must be rejected");

        long v2Count = eventStoreRepository.findByAggregateIdOrderByAggregateVersionAsc(toolId).stream()
                .filter(e -> e.getAggregateVersion() == 2L)
                .count();
        assertEquals(1, v2Count);
    }
}
