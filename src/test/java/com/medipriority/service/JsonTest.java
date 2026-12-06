package com.medipriority.service;

import static org.junit.jupiter.api.Assertions.*;

import com.medipriority.util.Json;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class JsonTest {

    @Test
    void writesMapsListsNumbersAndNull() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("n", 3L);
        m.put("ok", true);
        m.put("list", List.of(1, 2));
        m.put("nothing", null);
        assertEquals("{\"n\":3,\"ok\":true,\"list\":[1,2],\"nothing\":null}", Json.write(m));
    }

    @Test
    void escapesQuotesAndHtmlSoItCanBeEmbeddedInAPage() {
        String json = Json.write(Map.of("s", "a\"b</script>"));
        assertFalse(json.contains("<"));
        assertTrue(json.contains("\\\""));
        assertTrue(json.contains("\\u003c"));
    }
}
