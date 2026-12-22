/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.configadapter.locale;

import com.spektrsoyuz.configadapter.Constants;
import org.bukkit.plugin.java.JavaPlugin;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;
import org.spongepowered.configurate.serialize.SerializationException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;

/**
 * Helper class for loading and managing locale files.
 *
 * @since 1.0.0
 */
public final class LocaleFileLoader {

    private final JavaPlugin plugin;

    /**
     * Creates a locale file loader for the given plugin.
     *
     * @param plugin the plugin providing locale resources and storage
     */
    public LocaleFileLoader(final JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Loads a locale file and adds missing values from the plugin resource.
     *
     * @param locale        the locale to load
     * @param defaultLocale the default locale to use if the specified locale is unavailable
     * @return the loaded locale node, or {@code null} if a non-default locale is unavailable or loading fails
     * @throws IllegalStateException if the default locale resource is unavailable
     */
    public CommentedConfigurationNode load(final Locale locale,
                                           final Locale defaultLocale) {
        final String fileName = Constants.LANG_PREFIX + locale.toLanguageTag() + Constants.LANG_EXTENSION;
        final String resourcePath = Constants.LANG_DIR + "/" + fileName;
        final Path path = this.plugin.getDataPath().resolve(Constants.LANG_DIR).resolve(fileName);

        if (Files.notExists(path)) {
            // Save the default locale resource
            this.saveResource(resourcePath);
        }

        if (Files.notExists(path)) {
            // The locale file does not exist
            if (locale.equals(defaultLocale)) {
                throw new IllegalStateException("Default locale file '" + resourcePath
                        + "' does not exist in the plugin resources");
            }

            this.plugin.getComponentLogger().warn("Locale file '{}' does not exist, defaulting to '{}'",
                    fileName, defaultLocale.toLanguageTag());
            return null;
        }

        try {
            // Load the locale file
            final HoconConfigurationLoader loader = HoconConfigurationLoader.builder()
                    .path(path)
                    .prettyPrinting(true)
                    .build();
            final CommentedConfigurationNode node = loader.load();

            if (this.mergeDefaults(node, resourcePath)) {
                this.plugin.getComponentLogger().info("Saving default values to locale file '{}'", fileName);
                loader.save(node);
            }

            return node;
        } catch (final ConfigurateException e) {
            this.plugin.getComponentLogger().error("Failed to load locale file '{}'", fileName, e);
            return null;
        }
    }

    /**
     * Saves a file from the plugin resources if it exists.
     */
    private void saveResource(final String resourcePath) {
        try {
            this.plugin.saveResource(resourcePath, false);
        } catch (final IllegalArgumentException e) {
            // Resource does not exist in the plugin jar
        }
    }

    /**
     * Merges missing keys from the plugin resource into the existing locale file.
     */
    private boolean mergeDefaults(final CommentedConfigurationNode node,
                                  final String resourcePath) {
        try (InputStream in = this.plugin.getResource(resourcePath)) {
            if (in == null) {
                return false;
            }

            final String content = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            final CommentedConfigurationNode defaults = HoconConfigurationLoader.builder()
                    .source(() -> new BufferedReader(new StringReader(content)))
                    .build()
                    .load();

            return this.copyMissing(node, defaults);
        } catch (final IOException e) {
            this.plugin.getComponentLogger().error("Failed to merge defaults from '{}'", resourcePath, e);
            return false;
        }
    }

    /**
     * Copies missing nodes from the defaults without overwriting existing values.
     */
    private boolean copyMissing(final CommentedConfigurationNode target,
                                final ConfigurationNode defaults) {
        boolean changed = false;

        if (defaults.isMap()) {
            // Visit every default key
            for (final Map.Entry<Object, ? extends ConfigurationNode> entry : defaults.childrenMap().entrySet()) {
                changed |= this.copyMissing(target.node(entry.getKey()), entry.getValue());
            }

            return changed;
        }

        if (target.virtual()) {
            try {
                target.set(defaults.raw());
                return true;
            } catch (final SerializationException e) {
                this.plugin.getComponentLogger().error("Failed to copy default locale value", e);
            }
        }

        return false;
    }

}