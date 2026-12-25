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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Verifies the consistency of the texts in {@code src/i18n} with each other, and with the pages that use them.
 *
 * Texts that are missing from a translation are deliberately not reported: those are shown in English until they are
 * translated, which should not prevent a new text from being introduced.
 */
public class TranslationTest
{
    private static final Path DIRECTORY = Path.of("src", "i18n");
    private static final Path ENGLISH = DIRECTORY.resolve("termsofservice_i18n.properties");

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\d+}");
    private static final Pattern MESSAGE_KEY = Pattern.compile("<fmt:message key=\"([^\"$]+)\"|\"(termsofservice\\.[\\w.]+\\w)\"");
    private static final Pattern ADMIN_CONSOLE_KEY = Pattern.compile("\"\\$\\{(termsofservice\\.[^}]+)}\"");
    private static final Pattern PROPERTY_KEY = Pattern.compile("\\.setKey\\(\"([^\"]+)\"\\)");

    /**
     * Verifies that every text that is used by a page exists.
     */
    @Test
    public void testPagesUseExistingTexts() throws Exception
    {
        // Setup test fixture.
        final Set<String> used = new TreeSet<>();
        try (final Stream<Path> pages = Files.list(Path.of("src", "web"))) {
            for (final Path page : pages.filter(path -> path.toString().endsWith(".jsp")).toList()) {
                used.addAll(findAll(MESSAGE_KEY, page));
            }
        }
        used.addAll(findAll(ADMIN_CONSOLE_KEY, Path.of("plugin.xml")));

        // Execute system under test.
        final Properties english = load(ENGLISH);

        // Verify result.
        used.removeAll(english.stringPropertyNames());
        assertEquals(Set.of(), used, "Some texts that are used in the admin console do not exist in " + ENGLISH);
    }

    /**
     * Verifies that every system property of the plugin has a description under exactly its own name.
     */
    @Test
    public void testSystemPropertiesHaveDescription() throws Exception
    {
        // Setup test fixture.
        final Set<String> expected = findAll(PROPERTY_KEY, Path.of("src", "java", "org", "igniterealtime", "openfire", "plugin", "termsofservice", "TermsOfServicePlugin.java"))
            .stream().map(key -> "system_property." + key).collect(Collectors.toCollection(TreeSet::new));

        // Execute system under test.
        final Set<String> result = load(ENGLISH).stringPropertyNames().stream()
            .filter(key -> key.startsWith("system_property.")).collect(Collectors.toCollection(TreeSet::new));

        // Verify result.
        assertEquals(expected, result, "The described system properties are not the same as the system properties that are defined by the plugin.");
    }

    /**
     * Verifies that a translation has no texts that do not exist (or no longer exist) in English.
     */
    @ParameterizedTest
    @MethodSource("files")
    public void testTranslationHasNoUnknownTexts(final Path file) throws Exception
    {
        // Setup test fixture.
        final Properties english = load(ENGLISH);

        // Execute system under test.
        final Set<String> result = new TreeSet<>(load(file).stringPropertyNames());

        // Verify result.
        result.removeAll(english.stringPropertyNames());
        assertEquals(Set.of(), result, file + " has texts that are not used.");
    }

    /**
     * Verifies that every translated text has the same placeholders as the English text.
     */
    @ParameterizedTest
    @MethodSource("files")
    public void testTranslationHasSamePlaceholders(final Path file) throws Exception
    {
        // Setup test fixture.
        final Properties english = load(ENGLISH);

        // Execute system under test.
        final Properties translation = load(file);

        // Verify result.
        for (final String key : translation.stringPropertyNames()) {
            assertEquals(placeholders(english.getProperty(key, "")), placeholders(translation.getProperty(key)), "The text for '" + key + "' in " + file + " should have the same placeholders as the English text.");
        }
    }

    /**
     * Verifies that apostrophes are doubled only in texts with placeholders, as other texts are shown as they are.
     */
    @ParameterizedTest
    @MethodSource("files")
    public void testApostrophesAreDoubledWhereNeeded(final Path file) throws Exception
    {
        // Setup test fixture.
        final Set<String> result = new TreeSet<>();

        // Execute system under test.
        final Properties texts = load(file);
        for (final String key : texts.stringPropertyNames()) {
            final String text = texts.getProperty(key);
            final boolean isCorrect = placeholders(text).isEmpty() ? !text.contains("''") : !text.replace("''", "").contains("'");
            if (!isCorrect) {
                result.add(key);
            }
        }

        // Verify result.
        assertEquals(Set.of(), result, "Some texts in " + file + " have an apostrophe that is either not doubled while the text has a placeholder, or doubled while it has none.");
    }

    /**
     * Returns all files with texts, including the English one.
     */
    static List<Path> files() throws IOException
    {
        try (final Stream<Path> files = Files.list(DIRECTORY)) {
            return files.filter(path -> path.toString().endsWith(".properties")).sorted().toList();
        }
    }

    /**
     * Reads the texts in a file.
     */
    private static Properties load(final Path file) throws IOException
    {
        final Properties result = new Properties();
        try (final Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            result.load(reader);
        }
        return result;
    }

    /**
     * Returns the distinct placeholders of a text.
     */
    private static Set<String> placeholders(final String text)
    {
        return PLACEHOLDER.matcher(text).results().map(MatchResult::group).collect(Collectors.toCollection(TreeSet::new));
    }

    /**
     * Returns the values of the first group that participates in each match of a pattern in a file.
     */
    private static Set<String> findAll(final Pattern pattern, final Path file) throws IOException
    {
        final Set<String> result = new TreeSet<>();
        final Matcher matcher = pattern.matcher(Files.readString(file));
        while (matcher.find()) {
            result.add(matcher.group(1) != null || matcher.groupCount() == 1 ? matcher.group(1) : matcher.group(2));
        }
        return result;
    }
}
