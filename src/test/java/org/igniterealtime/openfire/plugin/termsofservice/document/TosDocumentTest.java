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

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Verifies the implementation of {@link TosDocument}.
 */
public class TosDocumentTest
{
    /**
     * Verifies that only a document that has been activated, of which the text can no longer change, can be accepted.
     */
    @ParameterizedTest
    @CsvSource({ "DRAFT, false", "CURRENT, true", "RETIRED, true" })
    public void testIsAcceptable(final TosDocumentStatus status, final boolean expected)
    {
        // Setup test fixture.
        final TosDocument document = new TosDocument("v1", status, "text", "admin", new Date(), "admin", new Date(), null, null);

        // Execute system under test.
        final boolean result = document.isAcceptable();

        // Verify result.
        assertEquals(expected, result, "It was not correctly determined if a document with status " + status + " can be accepted.");
    }
}
