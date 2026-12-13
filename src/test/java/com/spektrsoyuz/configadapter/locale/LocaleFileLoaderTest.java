/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.configadapter.locale;

import com.spektrsoyuz.configadapter.Constants;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.spongepowered.configurate.CommentedConfigurationNode;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link LocaleFileLoader}.
 *
 * @since 1.0.0
 */
final class LocaleFileLoaderTest {

    @TempDir
    Path tempDir;

    private JavaPlugin plugin;
    private LocaleFileLoader loader;

    @BeforeEach
    void setUp() {
        this.plugin = mock(JavaPlugin.class);
        final ComponentLogger logger = mock(ComponentLogger.class);

        when(this.plugin.getDataPath()).thenReturn(this.tempDir);
        when(this.plugin.getComponentLogger()).thenReturn(logger);
        doNothing().when(this.plugin).saveResource(anyString(), anyBoolean());

        this.loader = new LocaleFileLoader(this.plugin);
    }

    /**
     * Verifies missing nested defaults are merged without overwriting custom values.
     */
    @Test
    void testLoadMergesNestedDefaultsAndPersistsMissingValues() throws Exception {
        final Path path = this.localePath();

        Files.createDirectories(path.getParent());
        Files.writeString(path, "nested { existing = \"Custom\" }\n");

        when(this.plugin.getResource("lang/messages_en-US.conf")).thenReturn(this.resource(
                "nested { existing = \"Bundled\", missing = \"Default\" }\n"));

        final CommentedConfigurationNode node = this.loader.load(Locale.US);

        assertNotNull(node);
        assertEquals("Custom", node.node("nested", "existing").getString());
        assertEquals("Default", node.node("nested", "missing").getString());
        assertTrue(Files.readString(path).contains("Default"));
    }

    /**
     * Verifies malformed bundled defaults do not prevent loading an existing locale file.
     */
    @Test
    void testMalformedBundledDefaults() throws Exception {
        final Path path = this.localePath();

        Files.createDirectories(path.getParent());
        Files.writeString(path, "greeting = \"Custom\"\n");

        when(this.plugin.getResource("lang/messages_en-US.conf")).thenReturn(this.resource("greeting = [\n"));

        final CommentedConfigurationNode node = this.loader.load(Locale.US);

        assertNotNull(node);
        assertEquals("Custom", node.node("greeting").getString());
    }

    /**
     * Verifies a missing non-default locale returns no node.
     */
    @Test
    void testMissingLocaleReturnsNull() {
        assertNull(this.loader.load(Locale.FRANCE));
    }

    /**
     * Verifies a missing default locale fails explicitly.
     */
    @Test
    void testMissingDefaultLocaleThrows() {
        assertThrows(IllegalStateException.class, () -> this.loader.load(Constants.DEFAULT_LOCALE));
    }

    /**
     * Verifies a malformed locale file returns no node.
     */
    @Test
    void testMalformedLocaleReturnsNull() throws Exception {
        final Path path = this.localePath();
        Files.createDirectories(path.getParent());
        Files.writeString(path, "greeting = [\n");

        assertNull(this.loader.load(Locale.US));
    }

    /**
     * Returns the path to the default locale file.
     */
    private Path localePath() {
        return this.tempDir.resolve("lang/messages_" + Locale.US.toLanguageTag() + ".conf");
    }

    /**
     * Returns a {@link ByteArrayInputStream} containing the given content.
     */
    private ByteArrayInputStream resource(final String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }

}