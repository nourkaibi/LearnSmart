package com.learnsmart;

import static org.junit.jupiter.api.Assertions.*;

import com.learnsmart.ai.http.Json;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class JsonTest {
    @Test
    void parsesNestedValues() {
        Object json = Json.parse("{\"a\":[1, 2.5, -3e2], \"b\":{\"c\":true,\"d\":null}, \"e\":\"x\"}");
        assertEquals(List.of(1.0, 2.5, -300.0), Json.path(json, "a"));
        assertEquals(Boolean.TRUE, Json.path(json, "b", "c"));
        assertNull(Json.path(json, "b", "d"));
        assertEquals("x", Json.path(json, "e"));
        assertNull(Json.path(json, "a", 9));
        assertNull(Json.path(json, "missing", "deeper"));
        assertTrue(Json.parse("{}") instanceof Map);
    }

    @Test
    void quotedTextReadsBackUnchanged() {
        String text = "Line 1\nTab\there \"quoted\" back\\slash é \u0001";
        assertEquals(text, Json.parse(Json.quote(text)));
        assertEquals("é", Json.parse("\"\\u00e9\""));
    }

    @Test
    void invalidJsonIsRejected() {
        for (String bad : new String[]{"", "{", "[1,", "{\"a\" 1}", "\"open", "tru", "{} extra", "@"})
            assertThrows(IllegalArgumentException.class, () -> Json.parse(bad), bad);
    }
}
