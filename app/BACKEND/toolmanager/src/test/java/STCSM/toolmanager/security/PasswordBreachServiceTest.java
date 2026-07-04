package STCSM.toolmanager.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Deterministic, offline tests for the breach check. The disabled and empty-input
 * paths never touch the network; the live k-anonymity call is exercised manually
 * (it fails open, so it can never block a build).
 */
class PasswordBreachServiceTest {

    @Test
    void disabledServiceNeverReportsBreach() {
        PasswordBreachService service = new PasswordBreachService(false, 2500);
        assertFalse(service.isBreached("password"));
        assertFalse(service.isBreached("hunter2"));
    }

    @Test
    void nullOrEmptyIsNotBreached() {
        PasswordBreachService service = new PasswordBreachService(true, 2500);
        assertFalse(service.isBreached(null));
        assertFalse(service.isBreached(""));
    }
}
