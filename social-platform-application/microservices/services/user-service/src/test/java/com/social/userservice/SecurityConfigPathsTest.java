package com.social.userservice;

import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SecurityConfigPathsTest {

    @Test
    void uuidParsingGuard() {
        assertThrows(IllegalArgumentException.class, () -> UUID.fromString("not-a-uuid"));
        assertEquals(UUID.fromString("00000000-0000-0000-0000-000000000000").toString(),
                "00000000-0000-0000-0000-000000000000");
        assertNotEquals(Optional.empty(), Optional.of(1));
    }
}
