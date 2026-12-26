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

import org.jivesoftware.database.DbConnectionManager;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

/**
 * An in-memory database that has the tables of this plugin, and that replaces the database of Openfire (for the
 * current thread) until it is closed.
 */
public class TestDatabase implements AutoCloseable
{
    private final String url = "jdbc:hsqldb:mem:" + UUID.randomUUID();
    private final Connection keepAlive;
    private final MockedStatic<DbConnectionManager> connectionManager;

    /**
     * Creates the database, using the script that is part of this plugin.
     */
    public TestDatabase() throws SQLException, IOException
    {
        keepAlive = DriverManager.getConnection(url, "sa", "");
        execute("CREATE TABLE ofVersion (name VARCHAR(50), version INTEGER)");
        for (final String sql : Files.readString(Path.of("src/database/termsofservice_hsqldb.sql")).split(";")) {
            if (!sql.isBlank()) {
                execute(sql);
            }
        }
        connectionManager = Mockito.mockStatic(DbConnectionManager.class);
        connectionManager.when(DbConnectionManager::getConnection).thenAnswer(invocation -> DriverManager.getConnection(url, "sa", ""));
    }

    /**
     * Executes an SQL statement.
     */
    public void execute(final String sql) throws SQLException
    {
        try (final Statement statement = keepAlive.createStatement()) {
            statement.execute(sql);
        }
    }

    /**
     * Makes every subsequent attempt to use the database fail.
     */
    public void fail()
    {
        connectionManager.when(DbConnectionManager::getConnection).thenThrow(new SQLException("Database failure, simulated by a unit test."));
    }

    /**
     * Restores the database of Openfire and discards this one.
     */
    @Override
    public void close() throws SQLException
    {
        connectionManager.close();
        execute("SHUTDOWN");
        keepAlive.close();
    }
}
