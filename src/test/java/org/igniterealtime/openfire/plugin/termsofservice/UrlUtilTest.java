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
package org.igniterealtime.openfire.plugin.termsofservice;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link UrlUtil}.
 */
public class UrlUtilTest
{
    /**
     * Verifies that http and https URLs are recognized, in any case.
     */
    @ParameterizedTest
    @ValueSource(strings = {"http://example.org/terms", "https://example.org:7443/terms", "HTTPS://example.org/terms"})
    public void testWebUrlIsRecognized(final String url)
    {
        // Setup test fixture.
        // (The URL is provided as a test argument.)

        // Execute system under test.
        final boolean result = UrlUtil.isWebUrl(url);

        // Verify result.
        assertTrue(result, "'" + url + "' should have been recognized as a URL that a browser can open to read the terms.");
    }

    /**
     * Verifies that anything other than an http or https URL is not presented as one.
     */
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "ftp://example.org/terms", "javascript://example.org/terms", " https://example.org/terms", "httpsx://example.org/terms"})
    public void testOtherUrlIsNotRecognized(final String url)
    {
        // Setup test fixture.
        // (The URL is provided as a test argument.)

        // Execute system under test.
        final boolean result = UrlUtil.isWebUrl(url);

        // Verify result.
        assertFalse(result, "'" + url + "' should not have been recognized as a URL that a browser can open to read the terms.");
    }
}
