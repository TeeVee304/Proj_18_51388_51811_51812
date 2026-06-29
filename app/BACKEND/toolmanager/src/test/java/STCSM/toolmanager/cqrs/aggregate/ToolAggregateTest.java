package STCSM.toolmanager.cqrs.aggregate;

import STCSM.toolmanager.cqrs.event.DomainEventPayload;
import STCSM.toolmanager.cqrs.event.ToolRegisteredEvent;
import STCSM.toolmanager.cqrs.event.ToolReturnedEvent;
import STCSM.toolmanager.cqrs.event.ToolWithdrawnEvent;
import STCSM.toolmanager.model.Tool.ToolStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pure unit tests for the event-sourced {@link ToolAggregate}. No Spring or DB:
 * the aggregate is a deterministic state machine, so its behaviour can be proven
 * by feeding event streams and inspecting decisions.
 */
class ToolAggregateTest {

    private static final String TOOL = "T-100";
    private static final String CAB = "CAB-1";
    private static final String EMP = "E-1";
    private static final LocalDateTime TS = LocalDateTime.of(2026, 1, 1, 8, 0);

    // --- small helper to build the version-tagged stream the aggregate expects ---
    private static ToolAggregate.VersionedEvent ev(DomainEventPayload p, long version) {
        return new ToolAggregate.VersionedEvent() {
            @Override public DomainEventPayload payload() { return p; }
            @Override public long version() { return version; }
        };
    }

    private static ToolRegisteredEvent genesis() {
        return new ToolRegisteredEvent(TOOL, "Torque wrench", ToolStatus.IN_CABINET.name(), TS);
    }

    @Test
    void emptyStream_yieldsUnregisteredAggregate() {
        ToolAggregate agg = ToolAggregate.rehydrate(TOOL, List.of());
        assertFalse(agg.isRegistered());
        assertEquals(0L, agg.getVersion());
    }

    @Test
    void genesis_setsInitialStateAndVersion() {
        ToolAggregate agg = ToolAggregate.rehydrate(TOOL, List.of(ev(genesis(), 1)));
        assertTrue(agg.isRegistered());
        assertEquals(ToolStatus.IN_CABINET, agg.getStatus());
        assertEquals(1L, agg.getVersion());
    }

    @Test
    void decidingOnUnregisteredAggregate_isRejected() {
        ToolAggregate agg = ToolAggregate.rehydrate(TOOL, List.of());
        assertThrows(IllegalStateException.class,
                () -> agg.reconcilePresence(CAB, EMP, false, TS));
    }

    @Test
    void absentTool_inCabinet_emitsWithdrawal() {
        ToolAggregate agg = ToolAggregate.rehydrate(TOOL, List.of(ev(genesis(), 1)));
        List<DomainEventPayload> events = agg.reconcilePresence(CAB, EMP, false, TS);
        assertEquals(1, events.size());
        assertInstanceOf(ToolWithdrawnEvent.class, events.get(0));
    }

    @Test
    void presentTool_alreadyInCabinet_emitsNothing() {
        ToolAggregate agg = ToolAggregate.rehydrate(TOOL, List.of(ev(genesis(), 1)));
        assertTrue(agg.reconcilePresence(CAB, EMP, true, TS).isEmpty());
    }

    @Test
    void afterWithdrawal_stateIsInUse_andReturnReconciles() {
        List<ToolAggregate.VersionedEvent> stream = new ArrayList<>();
        stream.add(ev(genesis(), 1));
        stream.add(ev(new ToolWithdrawnEvent(TOOL, CAB, EMP, TS), 2));

        ToolAggregate agg = ToolAggregate.rehydrate(TOOL, stream);
        assertEquals(ToolStatus.IN_USE, agg.getStatus());
        assertEquals(EMP, agg.getHolderEmployeeId());
        assertEquals(2L, agg.getVersion());

        // Still out: reporting absent again is not a new transition.
        assertTrue(agg.reconcilePresence(CAB, EMP, false, TS).isEmpty());

        // Now present again: must emit a return.
        List<DomainEventPayload> events = agg.reconcilePresence(CAB, EMP, true, TS);
        assertEquals(1, events.size());
        assertInstanceOf(ToolReturnedEvent.class, events.get(0));
    }

    @Test
    void fullLifecycle_rehydratesToInCabinet() {
        List<ToolAggregate.VersionedEvent> stream = new ArrayList<>();
        stream.add(ev(genesis(), 1));
        stream.add(ev(new ToolWithdrawnEvent(TOOL, CAB, EMP, TS), 2));
        stream.add(ev(new ToolReturnedEvent(TOOL, CAB, EMP, TS), 3));

        ToolAggregate agg = ToolAggregate.rehydrate(TOOL, stream);
        assertEquals(ToolStatus.IN_CABINET, agg.getStatus());
        assertEquals(3L, agg.getVersion());
        assertEquals(null, agg.getHolderEmployeeId());
    }
}
