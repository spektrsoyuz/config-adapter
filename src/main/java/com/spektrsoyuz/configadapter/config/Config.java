/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.configadapter.config;

import org.bukkit.plugin.java.JavaPlugin;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;
import org.spongepowered.configurate.loader.ConfigurationLoader;
import org.spongepowered.configurate.serialize.SerializationException;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Abstract class for a serializable config file.
 *
 * @since 1.0.0
 */
public abstract class Config {

    private transient JavaPlugin plugin;
    private transient String fileName;
    private transient Path path;
    private transient ConfigurationLoader<CommentedConfigurationNode> loader;
    private transient CommentedConfigurationNode node;

    /**
     * Constructor.
     */
    public Config() {
    }

    /**
     * Initializes this config with its plugin and backing file.
     *
     * @param plugin   the plugin that owns this config
     * @param fileName the name of the config file
     */
    void initialize(final JavaPlugin plugin,
                    final String fileName) {
        this.plugin = plugin;
        this.fileName = fileName;
        this.path = plugin.getDataPath().resolve(fileName);
        this.loader = this.createLoader(this.path);
    }

    /**
     * Creates the config file and saves default values if it is missing or empty.
     */
    public void saveDefaults() {
        try {
            if (this.path.getParent() != null) {
                // Create parent directory
                Files.createDirectories(this.path.getParent());
            }

            if (Files.notExists(this.path)) {
                // Create config file
                this.plugin.getComponentLogger().info("Config file '{}' does not exist, creating it", this.fileName);

                Files.createFile(this.path);
            } else if (Files.size(this.path) > 0) {
                // File is not empty
                return;
            } else {
                this.plugin.getComponentLogger().info("Config file '{}' is empty, using defaults", this.fileName);
            }
        } catch (final IOException e) {
            this.plugin.getComponentLogger().error("Failed to create config file '{}'", this.fileName, e);
            return;
        }

        // Save default values
        this.node = this.loader.createNode();
        this.plugin.getComponentLogger().info("Saving default values to config file '{}'", this.fileName);
        this.save();
    }

    /**
     * Loads the config file, applies its values to this instance, and writes any missing default values back to the file.
     */
    public void load() {
        if (Files.notExists(this.path)) {
            // Config file does not exist
            this.plugin.getComponentLogger().error("Config file '{}' does not exist", this.fileName);
            return;
        }

        try {
            // Load the config file
            this.node = this.loader.load();
        } catch (final ConfigurateException e) {
            this.plugin.getComponentLogger().error("Failed to load config file '{}'", this.fileName, e);
            return;
        }

        // Deserialize the node into this instance
        if (!(this.applyDeserialized())) {
            return;
        }

        // Save the config file
        this.save();
    }

    /**
     * Serializes this instance and saves it to the config file.
     */
    public void save() {
        if (this.node == null) return;

        try {
            // Set the config node
            this.node.set(this.getClass(), this);

            // Save the config file
            this.loader.save(this.node);
        } catch (final ConfigurateException e) {
            this.plugin.getComponentLogger().error("Failed to save config file '{}'", this.fileName, e);
        }
    }

    /**
     * Creates a loader for the config file.
     *
     * @param path the path to the config file
     * @return a loader for the config file
     */
    public ConfigurationLoader<CommentedConfigurationNode> createLoader(final Path path) {
        return HoconConfigurationLoader.builder()
                .path(path)
                .prettyPrinting(true)
                .build();
    }

    /**
     * Deserializes the current node into this instance.
     *
     * @return {@code true} if deserialization succeeds
     */
    private boolean applyDeserialized() {
        try {
            final Config deserialized = this.node.get(this.getClass());

            if (deserialized == null) {
                // Deserialized instance is null
                return false;
            }

            return this.copySerializableFields(deserialized);
        } catch (final SerializationException e) {
            this.plugin.getComponentLogger().error("Failed to deserialize config file '{}'", this.fileName, e);
            return false;
        }
    }

    /**
     * Copies serializable fields from a deserialized instance onto this one.
     *
     * @param source the deserialized config instance
     */
    private boolean copySerializableFields(final Config source) {
        Class<?> type = this.getClass();

        // Copy subclass fields without replacing this instance
        while (type != null && Config.class.isAssignableFrom(type) && type != Config.class) {
            for (final Field field : type.getDeclaredFields()) {
                if (field.isSynthetic() || Modifier.isStatic(field.getModifiers())
                        || Modifier.isTransient(field.getModifiers())) {
                    continue;
                }

                try {
                    if (!field.trySetAccessible()) {
                        this.plugin.getComponentLogger().error(
                                "Failed to apply config field '{}' because it is not accessible", field.getName());
                        return false;
                    }

                    field.set(this, field.get(source));
                } catch (final IllegalAccessException | SecurityException e) {
                    this.plugin.getComponentLogger().error("Failed to apply config field '{}'", field.getName(), e);
                    return false;
                }
            }

            type = type.getSuperclass();
        }

        return true;
    }

}
