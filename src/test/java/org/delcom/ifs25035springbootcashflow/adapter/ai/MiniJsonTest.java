package org.delcom.ifs25035springbootcashflow.adapter.ai;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MiniJsonTest {

    @Test
    void parsesObjectWithAllValueTypes() {
        Object parsed = MiniJson.parse(
                " {\"a\": 1, \"b\": 2.5, \"c\": \"teks\", \"d\": true, \"e\": false, \"f\": null, \"g\": [1,2], \"h\": {}} ");
        Map<?, ?> map = (Map<?, ?>) parsed;

        assertEquals(1L, map.get("a"));
        assertEquals(2.5, map.get("b"));
        assertEquals("teks", map.get("c"));
        assertEquals(true, map.get("d"));
        assertEquals(false, map.get("e"));
        assertNull(map.get("f"));
        assertEquals(List.of(1L, 2L), map.get("g"));
        assertTrue(((Map<?, ?>) map.get("h")).isEmpty());
    }

    @Test
    void parsesEmptyArrayAndNegativeNumber() {
        assertTrue(((List<?>) MiniJson.parse("[]")).isEmpty());
        assertEquals(-5L, MiniJson.parse("-5"));
    }

    @Test
    void parsesEscapesInString() {
        Object parsed = MiniJson.parse("\"a\\\"b\\\\c\\/d\\ne\\tf\\rg\\bh\\fi\\u0041\"");
        assertEquals("a\"b\\c/d\ne\tf\rg\bh\fiA", parsed);
    }

    @Test
    void quoteEscapesSpecialCharacters() {
        assertEquals("\"a\\\"b\\\\c\\nd\\re\\tf\\u0001\"", MiniJson.quote("a\"b\\c\nd\re\tf\u0001"));
        assertEquals("\"biasa\"", MiniJson.quote("biasa"));
    }

    @Test
    void quoteThenParseRoundTrips() {
        String original = "baris1\nbaris2 \"kutip\" \\ \t";
        assertEquals(original, MiniJson.parse(MiniJson.quote(original)));
    }

    @Test
    void rejectsTrailingCharacters() {
        assertThrows(IllegalArgumentException.class, () -> MiniJson.parse("1 2"));
    }

    @Test
    void rejectsEmptyInput() {
        assertThrows(IllegalArgumentException.class, () -> MiniJson.parse(""));
    }

    @Test
    void rejectsBadLiteral() {
        assertThrows(IllegalArgumentException.class, () -> MiniJson.parse("tru"));
        assertThrows(IllegalArgumentException.class, () -> MiniJson.parse("@"));
    }

    @Test
    void rejectsBadObjects() {
        assertThrows(IllegalArgumentException.class, () -> MiniJson.parse("{1:2}"));
        assertThrows(IllegalArgumentException.class, () -> MiniJson.parse("{\"a\" 1}"));
        assertThrows(IllegalArgumentException.class, () -> MiniJson.parse("{\"a\":1"));
    }

    @Test
    void rejectsBadArrays() {
        assertThrows(IllegalArgumentException.class, () -> MiniJson.parse("[1 2]"));
        assertThrows(IllegalArgumentException.class, () -> MiniJson.parse("[1,"));
    }

    @Test
    void rejectsBadStrings() {
        assertThrows(IllegalArgumentException.class, () -> MiniJson.parse("\"abc"));
        assertThrows(IllegalArgumentException.class, () -> MiniJson.parse("\"abc\\"));
        assertThrows(IllegalArgumentException.class, () -> MiniJson.parse("\"\\x\""));
        assertThrows(IllegalArgumentException.class, () -> MiniJson.parse("\"\\u12\""));
    }

    @Test
    void rejectsBadNumbers() {
        assertThrows(IllegalArgumentException.class, () -> MiniJson.parse("1.2.3"));
        assertThrows(IllegalArgumentException.class, () -> MiniJson.parse("-"));
    }

    @Test
    void numbersAreNotBooleans() {
        assertFalse(MiniJson.parse("0") instanceof Boolean);
    }
}