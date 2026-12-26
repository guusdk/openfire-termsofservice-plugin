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

import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.commonmark.renderer.text.LineBreakRendering;
import org.commonmark.renderer.text.TextContentRenderer;

import javax.annotation.Nonnull;

/**
 * Renders a {@link TosDocument}'s Markdown source as HTML or as plain text.
 *
 * Both are delegated to <a href="https://github.com/commonmark/commonmark-java">commonmark-java</a>, a conformant
 * CommonMark implementation, so that both have the same content. This matters for terms of service: a paragraph can, for
 * example, refer to the number of another one.
 */
public class MarkdownRenderer
{
    private static final Parser PARSER = Parser.builder().build();
    private static final HtmlRenderer HTML_RENDERER = HtmlRenderer.builder().build();
    private static final TextContentRenderer TEXT_RENDERER = TextContentRenderer.builder().lineBreakRendering(LineBreakRendering.SEPARATE_BLOCKS).build();

    /**
     * Renders the given Markdown source as HTML.
     *
     * @param markdown the Markdown source (cannot be null).
     * @return the rendered HTML fragment (never null).
     */
    @Nonnull
    public String toHtml(@Nonnull final String markdown)
    {
        final Node document = PARSER.parse(markdown);
        return HTML_RENDERER.render(document);
    }

    /**
     * Renders the given Markdown source as plain text.
     *
     * @param markdown the Markdown source (cannot be null).
     * @return the rendered text (never null).
     */
    @Nonnull
    public String toPlainText(@Nonnull final String markdown)
    {
        final Node document = PARSER.parse(markdown);
        return TEXT_RENDERER.render(document);
    }
}
