package STCSM.toolmanager.infrastructure;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class HashUtilTest {

    @Test
    void matchesKnownSha256Vector() {
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                HashUtil.sha256Hex("abc"));
    }

    @Test
    void isDeterministic() {
        assertEquals(HashUtil.sha256Hex("stcsm"), HashUtil.sha256Hex("stcsm"));
    }

    @Test
    void differentInputsProduceDifferentHashes() {
        assertNotEquals(HashUtil.sha256Hex("a"), HashUtil.sha256Hex("b"));
    }
}
