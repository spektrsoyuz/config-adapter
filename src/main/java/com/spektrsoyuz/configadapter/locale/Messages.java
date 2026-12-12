/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.configadapter.locale;

import com.spektrsoyuz.configadapter.Constants;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.plugin.java.JavaPlugin;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Manager class for loading and retrieving localized messages.
 *
 * @since 1.0.0
 */
public final class Messages {

    private final JavaPlugin plugin;
    private final LocaleFileLoader localeFileLoader;

    private final Map<Locale, CommentedConfigurationNode> nodes = new ConcurrentHashMap<>();
    private final List<TagResolver> placeholders = new CopyOnWriteArrayList<>();

    // Constructor
    public Messages(final JavaPlugin plugin) {
        this.plugin = plugin;
        this.localeFileLoader = new LocaleFileLoader(plugin);
    }

    // Adds a placeholder that is resolved for all messages
    public void addPlaceholder(final TagResolver placeholder) {
        this.placeholders.add(placeholder);
    }

    // Adds a locale and loads its messages file
    public void addLocale(final Locale locale) {
        if (!(locale.equals(Constants.DEFAULT_LOCALE)) && !(this.nodes.containsKey(Constants.DEFAULT_LOCALE))) {
            // Ensure the default locale is loaded for fallbacks
            this.addLocale(Constants.DEFAULT_LOCALE);
        }

        final CommentedConfigurationNode node = this.localeFileLoader.load(locale);
        if (node != null) {
            this.nodes.put(locale, node);
        }
    }

    // Reloads all previously added locale files
    public void load() {
        for (final Locale locale : List.copyOf(this.nodes.keySet())) {
            this.addLocale(locale);
        }
    }

    // Returns a message for the given locale
    public Component getComponent(final Locale locale,
                                  final String key,
                                  final MiniMessage miniMessage,
                                  final TagResolver... resolvers) {
        final ConfigurationNode node = this.getNode(locale, key);
        final String message = node != null
                ? node.getString()
                : null;

        if (message == null) {
            // Message key is missing
            this.plugin.getComponentLogger().warn("Message key missing for '{}' when retrieving message", key);
            return Component.text(key);
        }

        return this.deserialize(miniMessage, message, this.createResolver(resolvers));
    }

    // Returns a message for the default locale
    public Component getComponent(final String key,
                                  final MiniMessage miniMessage,
                                  final TagResolver... resolvers) {
        return this.getComponent(Constants.DEFAULT_LOCALE, key, miniMessage, resolvers);
    }

    // Returns a message list for the given locale
    public List<Component> getComponents(final Locale locale,
                                         final String key,
                                         final MiniMessage miniMessage,
                                         final TagResolver... resolvers) {
        final ConfigurationNode node = this.getNode(locale, key);
        final List<Component> components = new ArrayList<>();

        if (node == null) {
            // Message key is missing
            this.plugin.getComponentLogger().warn("Message key missing for '{}' when retrieving message list", key);
            return components;
        }

        try {
            final List<String> messages = node.getList(String.class);

            if (messages != null && !(messages.isEmpty())) {
                final TagResolver resolver = this.createResolver(resolvers);

                for (final String message : messages) {
                    components.add(this.deserialize(miniMessage, message, resolver));
                }
            }
        } catch (final SerializationException e) {
            this.plugin.getComponentLogger().error("Failed to load message list from key '{}'", key, e);
        }

        return components;
    }

    // Returns a message list for the default locale
    public List<Component> getComponents(final String key,
                                         final MiniMessage miniMessage,
                                         final TagResolver... resolvers) {
        return this.getComponents(Constants.DEFAULT_LOCALE, key, miniMessage, resolvers);
    }

    // Returns a string for the given locale
    public String getString(final Locale locale,
                            final String key) {
        final ConfigurationNode node = this.getNode(locale, key);
        final String value = node != null
                ? node.getString()
                : null;

        if (value == null) {
            // Message key is missing
            this.plugin.getComponentLogger().warn("Message key missing for '{}' when retrieving string", key);
            return "";
        }

        return value;
    }

    // Returns a string for the default locale
    public String getString(final String key) {
        return this.getString(Constants.DEFAULT_LOCALE, key);
    }

    // Returns the node for a key, falling back to the default locale
    private ConfigurationNode getNode(final Locale locale,
                                      final String key) {
        final Object[] path = key.split("\\.");

        for (final Locale candidate : List.of(locale, Constants.DEFAULT_LOCALE)) {
            final CommentedConfigurationNode root = this.nodes.get(candidate);
            if (root == null) continue;

            final CommentedConfigurationNode node = root.node(path);

            if (!(node.virtual())) {
                return node;
            }
        }

        return null;
    }

    // Creates a resolver with the registered placeholders
    private TagResolver createResolver(final TagResolver... resolvers) {
        final List<TagResolver> all = new ArrayList<>(this.placeholders);
        all.addAll(List.of(resolvers));
        return TagResolver.resolver(all);
    }

    // Deserializes a message
    private Component deserialize(final MiniMessage miniMessage,
                                  final String message,
                                  final TagResolver resolver) {
        return miniMessage.deserialize(message, resolver)
                .decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

}
