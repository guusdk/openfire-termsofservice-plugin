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

import org.jivesoftware.openfire.event.UserEventAdapter;
import org.jivesoftware.openfire.user.User;

import javax.annotation.Nonnull;
import java.util.Map;

/**
 * Removes the acceptances of a user that is deleted, to prevent that these apply to a new user with the same name.
 */
public class DeletedUserListener extends UserEventAdapter
{
    private final TosAcceptanceService acceptanceService;

    /**
     * @param acceptanceService where acceptances are removed (cannot be null).
     */
    public DeletedUserListener(@Nonnull final TosAcceptanceService acceptanceService)
    {
        this.acceptanceService = acceptanceService;
    }

    @Override
    public void userDeleting(final User user, final Map<String, Object> params)
    {
        acceptanceService.deleteAcceptances(user.getUsername());
    }
}
