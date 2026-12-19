/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.configadapter.config;

import com.spektrsoyuz.configadapter.mock.PrimaryConfig;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link Config}.
 *
 * @since 1.0.0
 */
final class ConfigTest {

    @TempDir
    Path tempDir;

    private JavaPlugin plugin;

    @BeforeEach
    void setUp() {
        // Mock dependencies
        this.plugin = mock(JavaPlugin.class);
        final ComponentLogger logger = mock(ComponentLogger.class);

        when(this.plugin.getDataPath()).thenReturn(this.tempDir);
        when(this.plugin.getComponentLogger()).thenReturn(logger);
    }

    /**
     * Verifies loading reads default values from the config file.
     */
    @Test
    void testLoad() throws IOException {
        final PrimaryConfig config = ConfigManager.create(this.plugin, "config.conf", PrimaryConfig.class);
        config.saveDefaults();
        config.load();

        assertTrue(Files.exists(this.tempDir.resolve("config.conf")));

        // Read the file
        final String content = Files.readString(this.tempDir.resolve("config.conf"));

        assertTrue(content.contains("name=default"));
    }

    /**
     * Verifies saving persists updated config values.
     */
    @Test
    void testSave() throws IOException {
        final PrimaryConfig config = ConfigManager.create(this.plugin, "config.conf", PrimaryConfig.class);
        config.saveDefaults();
        config.load();

        // Modify the config
        config.name("test");
        config.save();

        // Read the file
        final String content = Files.readString(this.tempDir.resolve("config.conf"));

        assertTrue(content.contains("name=test"));
        assertFalse(content.contains("name=default"));
    }

    /**
     * Verifies defaults are written when the config file is empty.
     */
    @Test
    void testLoadDefaults() throws IOException {
        final Path configPath = this.tempDir.resolve("config.conf");
        Files.createFile(configPath);

        final PrimaryConfig config = ConfigManager.create(this.plugin, "config.conf", PrimaryConfig.class);
        config.saveDefaults();
        config.load();

        assertEquals("default", config.name());

        // Read the file
        final String content = Files.readString(configPath);

        assertTrue(content.contains("name=default"));
    }

    /**
     * Verifies missing config values are filled with defaults when loading.
     */
    @Test
    void testLoadMissing() throws IOException {
        final Path configPath = this.tempDir.resolve("config.conf");
        Files.writeString(configPath, "name=default");

        final PrimaryConfig config = ConfigManager.create(this.plugin, "config.conf", PrimaryConfig.class);
        config.saveDefaults();
        config.load();

        assertEquals("default", config.name());
        assertTrue(config.enabled());

        // Read the file
        final String content = Files.readString(configPath);

        assertTrue(content.contains("name=default"));
        assertTrue(content.contains("enabled=true"));
    }

    /**
     * Verifies a malformed config file is left unchanged when no config node has been loaded.
     */
    @Test
    void testLoadMalformedFileWithoutPreviousNode() throws IOException {
        final Path configPath = this.tempDir.resolve("config.conf");
        final String malformedContent = "name = [\n";
        Files.writeString(configPath, malformedContent);

        final PrimaryConfig config = ConfigManager.create(this.plugin, "config.conf", PrimaryConfig.class);
        config.load();

        assertEquals("default", config.name());
        assertEquals(malformedContent, Files.readString(configPath));
    }

    /**
     * Verifies a malformed reload does not apply or save a previously loaded config node.
     */
    @Test
    void testLoadMalformedFileWithPreviousNode() throws IOException {
        final Path configPath = this.tempDir.resolve("config.conf");
        Files.writeString(configPath, "name=loaded\nenabled=true\n");

        final PrimaryConfig config = ConfigManager.create(this.plugin, "config.conf", PrimaryConfig.class);
        config.load();
        config.name("in-memory");

        final String malformedContent = "name = [\n";
        Files.writeString(configPath, malformedContent);
        config.load();

        assertEquals("in-memory", config.name());
        assertEquals(malformedContent, Files.readString(configPath));
    }

}
