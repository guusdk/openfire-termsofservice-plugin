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
package org.igniterealtime.openfire.plugin.termsofservice.acceptance;

import org.igniterealtime.openfire.plugin.termsofservice.TestDatabase;
import org.igniterealtime.openfire.plugin.termsofservice.document.DefaultTosDocumentService;
import org.jivesoftware.openfire.user.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Verifies the implementation of {@link DefaultTosAcceptanceService} and {@link DeletedUserListener}.
 */
public class DefaultTosAcceptanceServiceTest
{
    private TestDatabase database;
    private TosAcceptanceService service;

    /**
     * Provides every test with its own database, that has the versions 'v1' and 'v2'.
     */
    @BeforeEach
    public void createDatabase() throws Exception
    {
        database = new TestDatabase();
        new DefaultTosDocumentService().createDraft("v1", "text", "admin");
        new DefaultTosDocumentService().createDraft("v2", "text", "admin");
        service = new DefaultTosAcceptanceService();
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
     * Verifies that an acceptance applies to the version that was accepted, and to no other.
     */
    @Test
    public void testAcceptanceAppliesToVersion()
    {
        // Setup test fixture.
        service.recordAcceptance("john", "v1", "ADMIN");

        // Execute system under test.
        final boolean accepted = service.hasAccepted("john", "v1");
        final boolean other = service.hasAccepted("john", "v2");

        // Verify result.
        assertTrue(accepted, "The version that the user accepted is not reported as accepted.");
        assertFalse(other, "A version that the user did not accept is reported as accepted.");
    }

    /**
     * Verifies that the first record is kept when the same version is accepted again.
     */
    @Test
    public void testAcceptedTwice()
    {
        // Setup test fixture.
        service.recordAcceptance("john", "v1", "ADMIN");

        // Execute system under test.
        final TosAcceptanceRecord result = service.recordAcceptance("john", "v1", "SASL2_TASK");

        // Verify result.
        assertEquals("ADMIN", result.getMechanism(), "The original record of the acceptance was not returned.");
        assertEquals(1, service.getAcceptanceHistory("john").size(), "Accepting the same version twice did not result in exactly one record.");
    }

    /**
     * Verifies that a failure to save an acceptance is reported.
     */
    @Test
    public void testDatabaseFailure()
    {
        // Setup test fixture.
        database.fail();

        // Execute system under test.
        final Executable systemUnderTest = () -> service.recordAcceptance("john", "v1", "ADMIN");

        // Verify result.
        assertThrows(RuntimeException.class, systemUnderTest, "The caller was not told that the acceptance could not be saved.");
    }

    /**
     * Verifies that all acceptances of a deleted user are removed, so that they do not apply to a new user with the same name.
     */
    @Test
    public void testUserDeleted()
    {
        // Setup test fixture.
        service.recordAcceptance("john", "v1", "ADMIN");
        service.recordAcceptance("john", "v2", "SASL2_TASK");
        final User user = mock(User.class);
        when(user.getUsername()).thenReturn("john");

        // Execute system under test.
        new DeletedUserListener(service).userDeleting(user, Map.of());

        // Verify result.
        assertEquals(0, service.getAcceptanceHistory("john").size(), "Acceptances of the deleted user remain, and will apply to a new user with the same name.");
    }

    /**
     * Verifies that the acceptances of other users remain when a user is deleted.
     */
    @Test
    public void testOtherUserDeleted()
    {
        // Setup test fixture.
        service.recordAcceptance("john", "v1", "ADMIN");
        final User user = mock(User.class);
        when(user.getUsername()).thenReturn("jane");

        // Execute system under test.
        new DeletedUserListener(service).userDeleting(user, Map.of());

        // Verify result.
        assertTrue(service.hasAccepted("john", "v1"), "The acceptance of a user was removed when another user was deleted.");
    }
}
