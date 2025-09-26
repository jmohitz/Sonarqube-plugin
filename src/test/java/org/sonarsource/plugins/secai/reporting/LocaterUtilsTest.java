package org.sonarsource.plugins.secai.reporting;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * A robust test suite for the {@link LocaterUtils} class.
 * This suite covers happy paths, edge cases, and real-world code snippets
 * to ensure the utility methods are safe and accurate.
 */
class LocaterUtilsTest {

    // --- Tests for allBracketsClosed ---

    @ParameterizedTest
    @ValueSource(strings = {
        "()",
        "()[]{}",
        "([{}])",
        "foo(bar)",
        "int x = (a[i] + {b})",
        "No brackets here",
        ""
    })
    void testAllBracketsClosed_WithBalancedStrings_ShouldReturnTrue(String balancedString) {
        assertTrue(LocaterUtils.allBracketsClosed(balancedString));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "(",
        "([)]",
        ")(",
        "foo(bar[)",
        "{",
        "]"
    })
    void testAllBracketsClosed_WithUnbalancedStrings_ShouldReturnFalse(String unbalancedString) {
        assertFalse(LocaterUtils.allBracketsClosed(unbalancedString));
    }

    // --- Tests for skipWhitespaces ---

    @Test
    void testSkipWhitespaces_WithLeadingWhitespace() {
        String snippet = "    \t\n  text";
        assertEquals(snippet.indexOf('t'), LocaterUtils.skipWhitespaces(snippet, 0, false));
    }

    @Test
    void testSkipWhitespaces_WithNoLeadingWhitespace() {
        String snippet = "text";
        assertEquals(0, LocaterUtils.skipWhitespaces(snippet, 0, false));
    }

    @Test
    void testSkipWhitespaces_WithOnlyWhitespace() {
        String snippet = "   \t\n ";
        // still want to have valid index -> length - 1
        assertEquals(snippet.length() - 1, LocaterUtils.skipWhitespaces(snippet, 0, false));
    }
    
    @Test
    void testSkipWhitespaces_WithEmptyString() {
        assertEquals(0, LocaterUtils.skipWhitespaces("", 0, false));
    }

    // --- Tests for skipWhitespaces in reverse mode---

    @Test
    void testSkipWhitespaces_WithTrailingWhitespace() {
        String snippet = "text    \t\n  ";
        assertEquals(snippet.indexOf('t', snippet.indexOf("t") + 1), LocaterUtils.skipWhitespaces(snippet, snippet.length() - 1, true));
    }

    @Test
    void testSkipWhitespaces_WithNoTrailingWhitespace() {
        String snippet = "text";
        assertEquals(snippet.length() - 1, LocaterUtils.skipWhitespaces(snippet, snippet.length() - 1, true));
    }

    @Test
    void testSkipWhitespaces_WithOnlyWhitespace_Reverse() {
        String snippet = "   \t\n ";
        assertEquals(0, LocaterUtils.skipWhitespaces(snippet, snippet.length() - 1, true));
    }
}