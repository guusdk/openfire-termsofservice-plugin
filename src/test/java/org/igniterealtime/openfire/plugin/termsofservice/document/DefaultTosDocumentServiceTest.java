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

import org.igniterealtime.openfire.plugin.termsofservice.TestDatabase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies the implementation of {@link DefaultTosDocumentService}.
 */
public class DefaultTosDocumentServiceTest
{
    private TestDatabase database;

    /**
     * Provides every test with its own, empty database.
     */
    @BeforeEach
    public void createDatabase() throws Exception
    {
        database = new TestDatabase();
    }

    /**
     * Discards the database of the test.
     */
    @AfterEach
    public void discardDatabase() throws Exception
    {
        database.close();
    }

    /**
     * Verifies that there is no current document when nothing was activated.
     */
    @Test
    public void testNoCurrentDocument()
    {
        // Setup test fixture.
        final TosDocumentService service = new DefaultTosDocumentService();
        service.createDraft("v1", "text", "admin");

        // Execute system under test.
        final Optional<TosDocument> result = service.getCurrent();

        // Verify result.
        assertTrue(result.isEmpty(), "A draft was reported as the current document, although it was not activated.");
    }

    /**
     * Verifies that a current document is found.
     */
    @Test
    public void testCurrentDocument() throws Exception
    {
        // Setup test fixture.
        final TosDocumentService service = new DefaultTosDocumentService();
        service.createDraft("v1", "text", "admin");
        database.execute("UPDATE ofTosDocument SET status='CURRENT'");

        // Execute system under test.
        final Optional<TosDocument> result = service.getCurrent();

        // Verify result.
        assertEquals("v1", result.map(TosDocument::getVersion).orElse(null), "The document that is current in the database was not returned as the current document.");
    }

    /**
     * Verifies that a database failure is not reported as the absence of a current document.
     */
    @Test
    public void testDatabaseFailure()
    {
        // Setup test fixture.
        final TosDocumentService service = new DefaultTosDocumentService();
        database.fail();

        // Execute system under test.
        final Executable systemUnderTest = service::getCurrent;

        // Verify result.
        assertThrows(RuntimeException.class, systemUnderTest, "A database failure was hidden from the caller, which will then assume that there are no terms to accept.");
    }
}
