package edu.cs2001.hearthland.persistence;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonTest {

    @Test
    void specialCharactersAndUnicodeRoundTrip() throws SaveFormatException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", "Çağrı \"Ö\" \\ Ğüşıöç 🎲\n\t\u0001");
        m.put("list", List.of(1L, true, "x"));
        m.put("none", null);
        String text = Json.write(m);
        assertTrue(text.contains("\\\"Ö\\\""), text);
        assertTrue(text.contains("\\u0001"), text);
        assertTrue(text.contains("Ğüşıöç 🎲"), "non-ASCII is written as UTF-8 text");
        assertEquals(m, Json.parse(text));
        assertEquals("é😀", Json.parse("\"\\u00e9\\ud83d\\ude00\""));
    }

    @Test
    void malformedDocumentsAreReportedWithPosition() {
        SaveFormatException e = assertThrows(SaveFormatException.class, () -> Json.parse("{\n  \"a\": [1, 2,\n}"));
        assertTrue(e.getMessage().contains("line 3"), e.getMessage());
        assertThrows(SaveFormatException.class, () -> Json.parse("{\"a\":1,\"a\":2}"), "duplicate key");
        assertThrows(SaveFormatException.class, () -> Json.parse("{\"a\":1} trailing"));
        assertThrows(SaveFormatException.class, () -> Json.parse("\"unterminated"));
        assertThrows(SaveFormatException.class, () -> Json.parse("[1.5]"), "only whole numbers");
        assertThrows(SaveFormatException.class, () -> Json.parse("[01]"));
        assertThrows(SaveFormatException.class, () -> Json.parse(""));
        assertThrows(SaveFormatException.class, () -> Json.parse("[".repeat(100) + "]".repeat(100)), "too deep");
    }
}
