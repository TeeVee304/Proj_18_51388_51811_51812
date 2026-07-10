package STCSM.toolmanager.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lightweight, unauthenticated liveness endpoint.
 *
 * <p>Edge nodes (e.g. the Gate simulator) need a way to confirm the backend is
 * reachable that does NOT depend on any business event actually happening.
 * Without this, an edge node's "cache freshness" clock only resets when a
 * relevant webhook arrives (e.g. a technician's tool count changes) — so a
 * perfectly healthy but quiet backend (nothing happening for several hours)
 * would be indistinguishable from a backend that has been unreachable for
 * the same period, and the edge node would incorrectly fall back to
 * FAIL-SECURE mode. This endpoint lets edge nodes poll connectivity directly,
 * decoupling "backend is reachable" from "backend sent me new data".</p>
 */
@RestController
public class PingController {

    @GetMapping("/ping")
    public String ping() {
        return "pong";
    }
}
