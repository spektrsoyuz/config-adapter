/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.configadapter.config;

import org.bukkit.plugin.java.JavaPlugin;

import java.util.function.Consumer;

/**
 * Factory class for creating and managing config files.
 *
 * @since 1.0.0
 */
public final class ConfigManager {

    // Creates a new config file
    public static <T extends Config> T create(final JavaPlugin plugin,
                                              final String fileName,
                                              final Class<T> configClass) {
        return create(plugin, fileName, configClass, null);
    }

    // Creates a new config file and applies the given initializer
    public static <T extends Config> T create(final JavaPlugin plugin,
                                              final String fileName,
                                              final Class<T> configClass,
                                              final Consumer<T> initializer) {
        final T config;

        try {
            config = configClass.getDeclaredConstructor().newInstance();
        } catch (final ReflectiveOperationException e) {
            throw new IllegalStateException("Config class '" + configClass.getName()
                    + "' must have a public no-arg constructor", e);
        }

        config.initialize(plugin, fileName);

        if (initializer != null) {
            initializer.accept(config);
        }

        return config;
    }

}
