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
 * Unit tests for {@link ConfigFactory}.
 *
 * @since 1.0.0
 */
final class ConfigFactoryTest {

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
     * Verifies config creation, persistence, and reloading use the configured file.
     */
    @Test
    void testCreate() throws IOException {
        final PrimaryConfig config = ConfigFactory.create(this.plugin, "config.conf", PrimaryConfig.class);
        config.saveDefaults();
        config.load();

        assertTrue(Files.exists(this.tempDir.resolve("config.conf")));
        assertNotNull(config);
        assertEquals("default", config.name());

        // Modify the config
        config.name("updated");
        config.save();

        // Read the file
        final String content = Files.readString(this.tempDir.resolve("config.conf"));
        assertTrue(content.contains("name=updated"));

        // Modify the file
        Files.writeString(this.tempDir.resolve("config.conf"), "name=final\nenabled=true\n");
        config.load();

        assertEquals("final", config.name());
    }

}
