/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.configadapter.locale;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link Messages}.
 *
 * @since 1.0.0
 */
final class MessagesTest {

    @TempDir
    Path tempDir;

    private JavaPlugin plugin;
    private Messages messages;

    @BeforeEach
    void setUp() {
        // Mock dependencies
        this.plugin = mock(JavaPlugin.class);
        final ComponentLogger logger = mock(ComponentLogger.class);

        when(this.plugin.getDataPath()).thenReturn(this.tempDir);
        when(this.plugin.getComponentLogger()).thenReturn(logger);
        when(this.plugin.getResource(anyString())).thenAnswer(invocation ->
                this.getClass().getClassLoader().getResourceAsStream(invocation.getArgument(0)));

        // Copy resources from the test classpath
        doAnswer(invocation -> {
            final String resourcePath = invocation.getArgument(0);

            try (InputStream in = this.getClass().getClassLoader().getResourceAsStream(resourcePath)) {
                if (in == null) throw new IllegalArgumentException("Resource not found: " + resourcePath);

                final Path path = this.tempDir.resolve(resourcePath);
                Files.createDirectories(path.getParent());
                Files.copy(in, path);
            }

            return null;
        }).when(this.plugin).saveResource(anyString(), anyBoolean());

        this.messages = new Messages(this.plugin);
        this.messages.addPlaceholder(Placeholder.parsed("prefix", "[CC]"));
    }

    /**
     * Verifies adding a locale creates its resource files.
     */
    @Test
    void testAddLocale() {
        this.messages.addLocale(Locale.GERMANY);

        assertTrue(Files.exists(this.tempDir.resolve("lang/messages_en-US.conf")));
        assertTrue(Files.exists(this.tempDir.resolve("lang/messages_de-DE.conf")));
    }

    /**
     * Verifies server locale files are discovered by load and fall back to the default locale.
     */
    @Test
    void testDiscoversServerLocaleFiles() throws Exception {
        final Path path = this.tempDir.resolve("lang/messages_es-ES.conf");
        Files.createDirectories(path.getParent());
        Files.writeString(path, "greeting = \"Hola\"\n");

        this.messages.addLocale(Locale.US);
        this.messages.addLocale(Locale.GERMANY);

        final Locale spanish = Locale.forLanguageTag("es-ES");
        assertEquals("<prefix> Hello, <name>!", this.messages.getString(spanish, "greeting"));

        this.messages.load();

        assertEquals("Hola", this.messages.getString(spanish, "greeting"));
        assertEquals("Goodbye!", this.messages.getString(spanish, "farewell"));
    }

    /**
     * Verifies reload discovers new server locale files and reads later updates to them.
     */
    @Test
    void testReloadDiscoversAndUpdatesServerLocaleFiles() throws Exception {
        this.messages.addLocale(Locale.US);

        final Path path = this.tempDir.resolve("lang/messages_es-ES.conf");
        Files.writeString(path, "greeting = \"Hola\"\n");
        this.messages.load();

        final Locale spanish = Locale.forLanguageTag("es-ES");
        assertEquals("Hola", this.messages.getString(spanish, "greeting"));

        Files.writeString(path, "greeting = \"Saludos\"\n");
        this.messages.load();

        assertEquals("Saludos", this.messages.getString(spanish, "greeting"));
    }

    /**
     * Verifies load resolves the configured bundled default and discovers server locales without addLocale.
     */
    @Test
    void testLoadResolvesUnregisteredBundledDefault() throws Exception {
        final Path spanishPath = this.tempDir.resolve("lang/messages_es-ES.conf");
        Files.createDirectories(spanishPath.getParent());
        Files.writeString(spanishPath, "greeting = \"Hola\"\n");

        final Messages germanMessages = new Messages(this.plugin, Locale.GERMANY);
        germanMessages.load();

        assertEquals("<prefix> Hallo, <name>!", germanMessages.getString("greeting"));
        assertEquals("Hola", germanMessages.getString(Locale.forLanguageTag("es-ES"), "greeting"));
        assertEquals("<prefix> Hallo, <name>!", germanMessages.getString(Locale.FRANCE, "greeting"));
    }

    /**
     * Verifies load uses a server-provided configured default when it was not explicitly added.
     */
    @Test
    void testLoadResolvesUnregisteredServerDefault() throws Exception {
        final Path frenchPath = this.tempDir.resolve("lang/messages_fr-FR.conf");
        Files.createDirectories(frenchPath.getParent());
        Files.writeString(frenchPath, "greeting = \"Bonjour\"\n");

        final Messages frenchMessages = new Messages(this.plugin, Locale.FRANCE);
        frenchMessages.load();

        assertEquals("Bonjour", frenchMessages.getString("greeting"));
    }

    /**
     * Verifies load fails when the configured default is neither present on disk nor bundled.
     */
    @Test
    void testLoadMissingUnregisteredDefaultThrows() {
        final Messages frenchMessages = new Messages(this.plugin, Locale.FRANCE);

        assertThrows(IllegalStateException.class, frenchMessages::load);
    }

    /**
     * Verifies malformed locale files are ignored and invalid filenames are not loaded.
     */
    @Test
    void testIgnoresMalformedAndInvalidLocaleFiles() throws Exception {
        final Path directory = this.tempDir.resolve("lang");
        Files.createDirectories(directory);
        Files.writeString(directory.resolve("messages_es-ES.conf"), "greeting = [\n");
        Files.writeString(directory.resolve("messages_@@.conf"), "greeting = \"Invalid\"\n");

        this.messages.addLocale(Locale.US);
        this.messages.load();

        assertEquals("<prefix> Hello, <name>!",
                this.messages.getString(Locale.forLanguageTag("es-ES"), "greeting"));
        verify(this.plugin, never()).getResource("lang/messages_@@.conf");
    }

    /**
     * Verifies a non-US default locale is used for default lookups and fallback.
     */
    @Test
    void testNonUsDefaultLocale() throws Exception {
        final Path germanPath = this.tempDir.resolve("lang/messages_de-DE.conf");
        Files.createDirectories(germanPath.getParent());
        Files.writeString(germanPath, "defaultOnly = \"German default\"\n");

        final Messages germanMessages = new Messages(this.plugin, Locale.GERMANY);
        germanMessages.addLocale(Locale.GERMANY);
        germanMessages.addLocale(Locale.US);
        germanMessages.addLocale(Locale.FRANCE);

        assertEquals("<prefix> Hallo, <name>!", germanMessages.getString("greeting"));
        assertEquals("<prefix> Hello, <name>!", germanMessages.getString(Locale.US, "greeting"));
        assertEquals("German default", germanMessages.getString(Locale.US, "defaultOnly"));
        assertEquals("<prefix> Hallo, <name>!", germanMessages.getString(Locale.FRANCE, "greeting"));
    }

    /**
     * Verifies adding a locale fails when a non-US default resource is unavailable.
     */
    @Test
    void testMissingNonUsDefaultLocale() {
        final Messages frenchMessages = new Messages(this.plugin, Locale.FRANCE);

        assertThrows(IllegalStateException.class, () -> frenchMessages.addLocale(Locale.US));
    }

    /**
     * Verifies an unavailable locale falls back to default messages.
     */
    @Test
    void testAddLocaleMissing() {
        assertDoesNotThrow(() -> this.messages.addLocale(Locale.FRANCE));

        assertEquals("[CC] Hello, Bob!", this.plain(this.messages.getComponent(Locale.FRANCE,
                "greeting", MiniMessage.miniMessage(), Placeholder.parsed("name", "Bob"))));
    }

    /**
     * Verifies adding a locale fails when its default resource is unavailable.
     */
    @Test
    void testAddDefaultMissing() {
        doThrow(IllegalArgumentException.class).when(this.plugin).saveResource(anyString(), anyBoolean());
        when(this.plugin.getResource(anyString())).thenReturn(null);

        assertThrows(IllegalStateException.class, () -> this.messages.addLocale(Locale.US));
    }

    /**
     * Verifies missing defaults are merged without overwriting custom values.
     */
    @Test
    void testMergeMissingDefaults() throws Exception {
        final Path path = this.tempDir.resolve("lang/messages_en-US.conf");
        Files.createDirectories(path.getParent());
        Files.writeString(path, "greeting = \"Custom\"\n");

        this.messages.addLocale(Locale.US);

        assertEquals("Custom", this.messages.getString("greeting"));
    }

    /**
     * Verifies a malformed locale reload retains the previously loaded messages.
     */
    @Test
    void testLoadMalformedLocaleRetainsPreviousNode() throws Exception {
        this.messages.addLocale(Locale.US);

        Files.writeString(this.tempDir.resolve("lang/messages_en-US.conf"), "greeting = [\n");
        this.messages.load();

        assertEquals("<prefix> Hello, <name>!", this.messages.getString("greeting"));
    }


    /**
     * Verifies localized components render placeholders and the configured prefix.
     */
    @Test
    void testGetComponent() {
        this.messages.addLocale(Locale.US);

        final Component component = this.messages.getComponent("greeting",
                MiniMessage.miniMessage(), Placeholder.parsed("name", "Bob"));

        assertEquals("[CC] Hello, Bob!", this.plain(component));
    }

    /**
     * Verifies components can be rendered from an explicitly selected locale.
     */
    @Test
    void testGetComponentLocale() {
        this.messages.addLocale(Locale.GERMANY);

        final Component component = this.messages.getComponent(Locale.GERMANY,
                "greeting", MiniMessage.miniMessage(), Placeholder.parsed("name", "Bob"));

        assertEquals("[CC] Hallo, Bob!", this.plain(component));
    }

    /**
     * Verifies missing localized components fall back to the default locale.
     */
    @Test
    void testGetComponentFallback() {
        this.messages.addLocale(Locale.GERMANY);

        final Component component = this.messages.getComponent(Locale.GERMANY,
                "farewell", MiniMessage.miniMessage());

        assertEquals("Goodbye!", this.plain(component));
    }

    /**
     * Verifies a missing component key renders as its key.
     */
    @Test
    void testGetComponentMissing() {
        this.messages.addLocale(Locale.US);

        assertEquals(Component.text("missing"),
                this.messages.getComponent("missing", MiniMessage.miniMessage()));
    }

    /**
     * Verifies a list of localized components renders each placeholder.
     */
    @Test
    void testGetComponents() {
        this.messages.addLocale(Locale.US);

        final List<Component> components = this.messages.getComponents("help", MiniMessage.miniMessage());

        assertEquals(2, components.size());
        assertEquals("[CC] Line one", this.plain(components.get(0)));
        assertEquals("Line two", this.plain(components.get(1)));
    }

    /**
     * Verifies reloading reads updated localized message values.
     */
    @Test
    void testLoad() throws Exception {
        this.messages.addLocale(Locale.US);

        final Path path = this.tempDir.resolve("lang/messages_en-US.conf");
        Files.writeString(path, "greeting = \"<prefix> Reloaded, <name>!\"\n");

        this.messages.load();

        assertEquals("[CC] Reloaded, Bob!", this.plain(this.messages.getComponent("greeting",
                MiniMessage.miniMessage(), Placeholder.parsed("name", "Bob"))));
    }

    /**
     * Verifies string lookup supports locale selection, fallback, and missing keys.
     */
    @Test
    void testGetString() {
        this.messages.addLocale(Locale.GERMANY);

        assertEquals("<prefix> Hallo, <name>!", this.messages.getString(Locale.GERMANY, "greeting"));
        assertEquals("Goodbye!", this.messages.getString("farewell"));
        assertEquals("", this.messages.getString("missing"));
    }

    /**
     * Serializes a component to plain text.
     */
    private String plain(final Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

}
