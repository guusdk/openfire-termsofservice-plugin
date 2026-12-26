/*
 * Copyright (C) 2026 Ignite Realtime Foundation. All rights reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.igniterealtime.openfire.plugin.termsofservice.document;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies the implementation of {@link MarkdownRenderer}.
 */
public class MarkdownRendererTest
{
    /**
     * Verifies that the plain text version has the same structure as the original, without the formatting.
     */
    @Test
    public void testPlainText()
    {
        // Setup test fixture.
        final String markdown = "# Terms\n\nPlease *read* **this**.\n\n1. First\n2. Second\n   1. Nested\n\n- Item\n\nSee section 2.";

        // Execute system under test.
        final String result = new MarkdownRenderer().toPlainText(markdown);

        // Verify result.
        assertEquals("Terms\n\nPlease read this.\n\n1. First\n2. Second\n   1. Nested\n\n- Item\n\nSee section 2.", result, "The plain text version differs from the original in more than its formatting.");
    }

    /**
     * Verifies that a list that does not start with one keeps its numbers.
     */
    @Test
    public void testPlainTextKeepsFirstNumber()
    {
        // Setup test fixture.
        final String markdown = "7. Seventh\n8. Eighth";

        // Execute system under test.
        final String result = new MarkdownRenderer().toPlainText(markdown);

        // Verify result.
        assertEquals("7. Seventh\n8. Eighth", result, "The numbers of the list were changed.");
    }

    /**
     * Verifies that characters that are not used for formatting are kept.
     */
    @ParameterizedTest
    @ValueSource(strings = { "Use snake_case_name here.", "2 * 3 * 4", "a_b_c@example.org" })
    public void testPlainTextKeepsCharacters(final String text)
    {
        // Setup test fixture.
        final MarkdownRenderer renderer = new MarkdownRenderer();

        // Execute system under test.
        final String result = renderer.toPlainText(text);

        // Verify result.
        assertEquals(text, result, "Characters that are part of the text were removed.");
    }

    /**
     * Verifies that the plain text version shows the destination of a link.
     */
    @Test
    public void testPlainTextKeepsLink()
    {
        // Setup test fixture.
        final String markdown = "See [our policy](https://example.org/policy).";

        // Execute system under test.
        final String result = new MarkdownRenderer().toPlainText(markdown);

        // Verify result.
        assertTrue(result.contains("our policy") && result.contains("https://example.org/policy"), "The text or the destination of the link is missing from: " + result);
    }
}
