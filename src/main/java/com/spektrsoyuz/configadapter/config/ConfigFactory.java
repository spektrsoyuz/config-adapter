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
public final class ConfigFactory {

    /**
     * Constructor.
     */
    public ConfigFactory() {
    }

    /**
     * Creates a config instance and initializes it with the requested file.
     *
     * @param plugin      the plugin that owns the config
     * @param fileName    the name of the config file
     * @param configClass the config type to instantiate
     * @param <T>         the config type
     * @return the initialized config instance
     * @throws IllegalStateException if the config type cannot be instantiated
     */
    public static <T extends Config> T create(final JavaPlugin plugin,
                                              final String fileName,
                                              final Class<T> configClass) {
        return create(plugin, fileName, configClass, null);
    }

    /**
     * Creates a config instance, initializes it, and applies an optional initializer.
     *
     * @param plugin      the plugin that owns the config
     * @param fileName    the name of the config file
     * @param configClass the config type to instantiate
     * @param initializer an initializer to apply to the created config, or {@code null}
     * @param <T>         the config type
     * @return the initialized config instance
     * @throws IllegalStateException if the config type cannot be instantiated
     */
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
