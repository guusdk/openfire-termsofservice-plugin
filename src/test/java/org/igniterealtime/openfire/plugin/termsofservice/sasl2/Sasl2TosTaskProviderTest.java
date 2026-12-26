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
package org.igniterealtime.openfire.plugin.termsofservice.sasl2;

import org.dom4j.DocumentHelper;
import org.dom4j.Element;
import org.dom4j.QName;
import org.igniterealtime.openfire.plugin.termsofservice.acceptance.TosAcceptanceService;
import org.igniterealtime.openfire.plugin.termsofservice.document.TosDocument;
import org.igniterealtime.openfire.plugin.termsofservice.document.TosDocumentService;
import org.igniterealtime.openfire.plugin.termsofservice.document.TosDocumentStatus;
import org.jivesoftware.openfire.sasl.Failure;
import org.jivesoftware.openfire.sasl.SaslFailureException;
import org.jivesoftware.openfire.sasl.task.Sasl2Task;
import org.jivesoftware.openfire.sasl.task.Sasl2TaskContext;
import org.jivesoftware.openfire.sasl.task.Sasl2TaskResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.description;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies the implementation of {@link Sasl2TosTaskProvider}.
 */
public class Sasl2TosTaskProviderTest
{
    private static final String URL = "https://example.org/terms";
    private static final List<String> OFFERED = List.of(Sasl2TosTaskProvider.TASK_NAME);

    private TosDocumentService documents;
    private TosAcceptanceService acceptances;
    private Sasl2TaskContext context;

    /**
     * Prepares the login of a user that did not accept the current terms (version 'v1') yet.
     */
    @BeforeEach
    public void setUp()
    {
        documents = mock(TosDocumentService.class);
        acceptances = mock(TosAcceptanceService.class);
        context = mock(Sasl2TaskContext.class);
        when(documents.getCurrent()).thenReturn(Optional.of(new TosDocument("v1", TosDocumentStatus.CURRENT, "text", "admin", new Date(), "admin", new Date(), new Date(), null)));
        when(context.getAuthorizationIdentity()).thenReturn("john");
        when(context.getCompletedTaskNames()).thenReturn(List.of());
    }

    /**
     * Creates the object under test.
     */
    private Sasl2TosTaskProvider createProvider(final boolean enabled)
    {
        return new Sasl2TosTaskProvider(documents, acceptances, () -> enabled, () -> URL);
    }

    /**
     * Creates the element with which a client selects the task.
     */
    private static Element next()
    {
        return DocumentHelper.createElement(QName.get("next", "urn:xmpp:sasl:2"));
    }

    /**
     * Creates the element with which a client accepts a version.
     */
    private static Element accept(final String version)
    {
        final Element result = DocumentHelper.createElement(QName.get("task-data", "urn:xmpp:sasl:2"));
        result.addElement(QName.get("accept", Sasl2TosTaskProvider.NAMESPACE)).addAttribute("version", version);
        return result;
    }

    /**
     * Verifies that a user that did not accept the current terms is asked to do so.
     */
    @Test
    public void testOfferedWhenNotAccepted()
    {
        // Setup test fixture.
        final Sasl2TosTaskProvider provider = createProvider(true);

        // Execute system under test.
        final List<String> result = provider.getOfferedTasks(context);

        // Verify result.
        assertEquals(OFFERED, result, "A user that did not accept the current terms was not asked to accept them.");
    }

    /**
     * Verifies that a user that accepted the current terms is not asked again.
     */
    @Test
    public void testNotOfferedWhenAccepted()
    {
        // Setup test fixture.
        when(acceptances.hasAccepted("john", "v1")).thenReturn(true);
        final Sasl2TosTaskProvider provider = createProvider(true);

        // Execute system under test.
        final List<String> result = provider.getOfferedTasks(context);

        // Verify result.
        assertEquals(List.of(), result, "A user that already accepted the current terms was asked to accept them again.");
    }

    /**
     * Verifies that nobody is asked to accept anything while the functionality is disabled.
     */
    @Test
    public void testNotOfferedWhenDisabled()
    {
        // Setup test fixture.
        final Sasl2TosTaskProvider provider = createProvider(false);

        // Execute system under test.
        final List<String> result = provider.getOfferedTasks(context);

        // Verify result.
        assertEquals(List.of(), result, "A user was asked to accept the terms, although the functionality is disabled.");
    }

    /**
     * Verifies that nobody is asked to accept anything when no terms are active.
     */
    @Test
    public void testNotOfferedWithoutCurrentDocument()
    {
        // Setup test fixture.
        when(documents.getCurrent()).thenReturn(Optional.empty());
        final Sasl2TosTaskProvider provider = createProvider(true);

        // Execute system under test.
        final List<String> result = provider.getOfferedTasks(context);

        // Verify result.
        assertEquals(List.of(), result, "A user was asked to accept the terms, although no terms are active.");
    }

    /**
     * Verifies that an anonymous user is always asked, as there is no account for which an acceptance is recorded.
     */
    @Test
    public void testOfferedWhenAnonymous()
    {
        // Setup test fixture.
        when(context.getAuthorizationIdentity()).thenReturn(null);
        final Sasl2TosTaskProvider provider = createProvider(true);

        // Execute system under test.
        final List<String> result = provider.getOfferedTasks(context);

        // Verify result.
        assertEquals(OFFERED, result, "An anonymous user was not asked to accept the terms.");
    }

    /**
     * Verifies that the task is offered when the current terms cannot be read, as Openfire would otherwise complete the login.
     */
    @Test
    public void testOfferedWhenDocumentUnavailable()
    {
        // Setup test fixture.
        when(documents.getCurrent()).thenThrow(new RuntimeException("Simulated failure."));
        final Sasl2TosTaskProvider provider = createProvider(true);

        // Execute system under test.
        final List<String> result = provider.getOfferedTasks(context);

        // Verify result.
        assertEquals(OFFERED, result, "The login of a user will complete without a check of the terms, as these could not be read.");
    }

    /**
     * Verifies that a login is refused with a temporary failure while the current terms cannot be read.
     */
    @Test
    public void testTemporaryFailureWhenDocumentUnavailable()
    {
        // Setup test fixture.
        when(documents.getCurrent()).thenThrow(new RuntimeException("Simulated failure."));
        final Sasl2Task task = createProvider(true).createTask(Sasl2TosTaskProvider.TASK_NAME, context);

        // Execute system under test.
        final Executable systemUnderTest = () -> task.begin(next());

        // Verify result.
        final SaslFailureException result = assertThrows(SaslFailureException.class, systemUnderTest, "The login was not refused, although the terms could not be read.");
        assertEquals(Failure.TEMPORARY_AUTH_FAILURE, result.getFailure(), "The client was not told that the problem is temporary.");
    }

    /**
     * Verifies that the version and the URL of the terms are sent to the client.
     */
    @Test
    public void testTermsArePresented() throws Exception
    {
        // Setup test fixture.
        final Sasl2Task task = createProvider(true).createTask(Sasl2TosTaskProvider.TASK_NAME, context);

        // Execute system under test.
        final Sasl2TaskResult result = task.begin(next());

        // Verify result.
        final Element terms = result.getTaskData().get(0);
        assertEquals("v1", terms.attributeValue("version"), "The client was asked to accept a version that is not the current one.");
        assertEquals(URL, terms.getText(), "The client did not receive the URL at which the terms can be read.");
    }

    /**
     * Verifies that an acceptance is recorded, and completes the task.
     */
    @Test
    public void testAcceptanceIsRecorded() throws Exception
    {
        // Setup test fixture.
        final Sasl2Task task = createProvider(true).createTask(Sasl2TosTaskProvider.TASK_NAME, context);
        task.begin(next());

        // Execute system under test.
        final Sasl2TaskResult result = task.onTaskData(accept("v1"));

        // Verify result.
        assertEquals(Sasl2TaskResult.Type.COMPLETED, result.getType(), "The task did not complete, although the terms were accepted.");
        verify(acceptances, description("The acceptance was not recorded: the user will be asked again on the next login.")).recordAcceptance("john", "v1", "SASL2_TASK");
    }

    /**
     * Verifies that the login of a user that accepted the terms completes, even if that cannot be saved.
     */
    @Test
    public void testCompletesWhenAcceptanceCannotBeSaved() throws Exception
    {
        // Setup test fixture.
        when(acceptances.recordAcceptance(any(), any(), any())).thenThrow(new RuntimeException("Simulated failure."));
        final Sasl2Task task = createProvider(true).createTask(Sasl2TosTaskProvider.TASK_NAME, context);
        task.begin(next());

        // Execute system under test.
        final Sasl2TaskResult result = task.onTaskData(accept("v1"));

        // Verify result.
        assertEquals(Sasl2TaskResult.Type.COMPLETED, result.getType(), "The login of a user that accepted the terms was not completed.");
    }

    /**
     * Verifies that a client cannot accept another version than the one that was offered.
     */
    @Test
    public void testOtherVersionIsRefused() throws Exception
    {
        // Setup test fixture.
        final Sasl2Task task = createProvider(true).createTask(Sasl2TosTaskProvider.TASK_NAME, context);
        task.begin(next());

        // Execute system under test.
        final Executable systemUnderTest = () -> task.onTaskData(accept("v0"));

        // Verify result.
        final SaslFailureException result = assertThrows(SaslFailureException.class, systemUnderTest, "The login was not refused, although another version than the offered one was accepted.");
        assertEquals(Failure.MALFORMED_REQUEST, result.getFailure(), "The failure is not the one that XEP-0520 requires for a version that was not offered.");
        verify(acceptances, never().description("An acceptance was recorded, although the login was refused.")).recordAcceptance(any(), any(), any());
    }
}
