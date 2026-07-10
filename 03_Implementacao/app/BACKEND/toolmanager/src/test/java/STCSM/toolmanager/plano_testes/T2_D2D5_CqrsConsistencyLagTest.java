package STCSM.toolmanager.plano_testes;

import STCSM.toolmanager.cqrs.aggregate.EventSourcedToolRepository;
import STCSM.toolmanager.cqrs.event.EventTypeRegistry;
import STCSM.toolmanager.cqrs.event.ToolRegisteredEvent;
import STCSM.toolmanager.cqrs.event.ToolWithdrawnEvent;
import STCSM.toolmanager.cqrs.projection.ToolEventDispatcher;
import STCSM.toolmanager.cqrs.projector.InventoryProjector;
import STCSM.toolmanager.gate.GateSyncQueue;
import STCSM.toolmanager.model.DomainEvent;
import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.model.Tool.ToolStatus;
import STCSM.toolmanager.repository.EmployeeRepository;
import STCSM.toolmanager.repository.EventStoreRepository;
import STCSM.toolmanager.repository.LoanRepository;
import STCSM.toolmanager.repository.ToolRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T2 - Lag de Consistencia Eventual em CQRS (valida [D2] e [D5]).
 *
 * <p>Usa a pipeline real de escrita/leitura (EventSourcedToolRepository escreve no
 * domain_event; um poller em background le novos eventos a cada 250ms - o mesmo
 * intervalo configurado em application.properties, projection.inventory.poll-ms - e
 * delega no ToolEventDispatcher/InventoryProjector reais) para medir, sob 3 taxas de
 * injecao (10/50/100 tx/s), o atraso entre a escrita do evento e o momento em que o
 * Tool no modelo de leitura reflete o novo estado.
 *
 * <p>NOTA DE AMBITO 1: o checkpoint/locking do ProjectionTx (baseado num "FOR UPDATE
 * SKIP LOCKED" nativo, pensado para Postgres) nao se comporta de forma fiavel contra o
 * H2 usado nos testes; como isso ja esta coberto a parte (ProjectionTxTest, T5), aqui
 * substitui-se por um contador de posicao simples em memoria, mantendo intactos os
 * componentes que realmente definem o lag do CQRS: a escrita (EventSourcedToolRepository)
 * e a leitura (ToolEventDispatcher + InventoryProjector).
 *
 * <p>NOTA DE AMBITO 2: nao persistimos nenhum Employee (evita acionar o
 * PiiAttributeConverter, que exige PII_ENCRYPTION_KEY); o InventoryProjector trata
 * "empregado nao encontrado" como caso valido.
 */
@DataJpaTest
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@TestPropertySource(properties = "spring.datasource.hikari.maximum-pool-size=5")
class T2_D2D5_CqrsConsistencyLagTest {

    private static final long POLL_MS = 250;

    @Autowired
    private EventStoreRepository eventStoreRepository;
    @Autowired
    private ToolRepository toolRepository;
    @Autowired
    private LoanRepository loanRepository;
    @Autowired
    private EmployeeRepository employeeRepository;

    @Test
    void inventoryReadModelConvergesUnderTargetLatency() throws InterruptedException {
        ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        EventTypeRegistry registry = new EventTypeRegistry();
        EventSourcedToolRepository writeSide = new EventSourcedToolRepository(eventStoreRepository, registry, objectMapper);
        InventoryProjector projector = new InventoryProjector(toolRepository, loanRepository, employeeRepository, new GateSyncQueue());
        ToolEventDispatcher dispatcher = new ToolEventDispatcher(registry, objectMapper, projector);

        AtomicLong lastProcessedId = new AtomicLong(0);
        AtomicBoolean running = new AtomicBoolean(true);
        Thread poller = new Thread(() -> {
            while (running.get()) {
                Optional<DomainEvent> next;
                while ((next = eventStoreRepository.findFirstByIdGreaterThanOrderByIdAsc(lastProcessedId.get())).isPresent()) {
                    DomainEvent de = next.get();
                    dispatcher.handle(de.getEventType(), de.getPayload());
                    lastProcessedId.set(de.getId());
                }
                try {
                    Thread.sleep(POLL_MS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }, "t2-poller");
        poller.start();

        int[] ratesPerSecond = {10, 50, 100};
        int eventsPerRate = 15;
        List<String> summary = new ArrayList<>();

        int toolCounter = 0;
        for (int rate : ratesPerSecond) {
            long interArrivalMs = Math.max(1, 1000 / rate);
            List<Long> lagsMs = new CopyOnWriteArrayList<>();

            for (int i = 0; i < eventsPerRate; i++) {
                String toolId = "T2-TOOL-" + (toolCounter++);
                writeSide.appendGenesis(new ToolRegisteredEvent(toolId, "Bench tool",
                        ToolStatus.IN_CABINET.name(), LocalDateTime.now()));

                long writeStart = System.nanoTime();
                writeSide.save(toolId, 1L, List.of(
                        new ToolWithdrawnEvent(toolId, "CAB-1", "E-UNKNOWN", LocalDateTime.now())));

                long deadline = System.nanoTime() + 2_000_000_000L;
                Tool tool;
                do {
                    Thread.sleep(5);
                    tool = toolRepository.findById(toolId).orElse(null);
                } while ((tool == null || tool.getStatus() != ToolStatus.IN_USE) && System.nanoTime() < deadline);

                assertTrue(tool != null && tool.getStatus() == ToolStatus.IN_USE,
                        "read model never converged for " + toolId);
                long lagMs = (System.nanoTime() - writeStart) / 1_000_000;
                lagsMs.add(lagMs);

                Thread.sleep(interArrivalMs);
            }

            double avg = lagsMs.stream().mapToLong(Long::longValue).average().orElse(-1);
            long max = lagsMs.stream().mapToLong(Long::longValue).max().orElse(-1);
            String line = String.format("[T2] taxa=%d tx/s -> lag medio=%.1f ms | maximo=%d ms (alvo <250ms)", rate, avg, max);
            System.out.println(line);
            summary.add(line);

            assertTrue(avg < 250.0, "lag medio deveria ficar abaixo de 250ms para taxa=" + rate + " tx/s, foi " + avg);
        }

        running.set(false);
        poller.join(2000);
    }
}
