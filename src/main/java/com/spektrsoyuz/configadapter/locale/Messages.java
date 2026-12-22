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

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.IllformedLocaleException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;

/**
 * Manager class for loading and retrieving localized messages.
 *
 * @since 1.0.0
 */
public final class Messages {

    private final JavaPlugin plugin;
    private final Locale defaultLocale;
    private final LocaleFileLoader localeFileLoader;

    private final Map<Locale, CommentedConfigurationNode> nodes = new ConcurrentHashMap<>();
    private final List<TagResolver> placeholders = new CopyOnWriteArrayList<>();

    /**
     * Creates a message manager for the given plugin.
     *
     * @param plugin the plugin providing locale resources and logging
     */
    public Messages(final JavaPlugin plugin) {
        this.plugin = plugin;
        this.defaultLocale = Locale.US;

        this.localeFileLoader = new LocaleFileLoader(plugin);
    }

    /**
     * Creates a message manager for the given plugin.
     *
     * @param plugin        the plugin providing locale resources and logging
     * @param defaultLocale the default locale to use for fallback
     */
    public Messages(final JavaPlugin plugin,
                    final Locale defaultLocale) {
        this.plugin = plugin;
        this.defaultLocale = defaultLocale;

        this.localeFileLoader = new LocaleFileLoader(plugin);
    }

    /**
     * Adds a placeholder that is resolved for all messages.
     *
     * @param placeholder the placeholder resolver to register
     */
    public void addPlaceholder(final TagResolver placeholder) {
        this.placeholders.add(placeholder);
    }

    /**
     * Adds a locale and loads its messages file, loading the default locale for fallback when needed.
     *
     * @param locale the locale to add
     */
    public void addLocale(final Locale locale) {
        if (!(locale.equals(this.defaultLocale)) && !(this.nodes.containsKey(this.defaultLocale))) {
            // Ensure the default locale is loaded for fallbacks
            this.loadLocale(this.defaultLocale);
        }

        this.loadLocale(locale);
    }

    /**
     * Loads a locale file, retaining the existing node if loading fails.
     */
    private void loadLocale(final Locale locale) {
        final CommentedConfigurationNode node = this.localeFileLoader.load(locale, this.defaultLocale);
        if (node != null) {
            this.nodes.put(locale, node);
        }
    }

    /**
     * Loads or reloads the default locale and all previously added locale files, then discovers additional locale
     * files in the language directory.
     */
    public void load() {
        this.loadLocale(this.defaultLocale);

        for (final Locale locale : List.copyOf(this.nodes.keySet())) {
            if (!(locale.equals(this.defaultLocale))) {
                this.loadLocale(locale);
            }
        }

        this.discoverLocales();
    }

    /**
     * Registers locale files provided in the plugin's language directory.
     */
    private void discoverLocales() {
        final Path directory = this.plugin.getDataPath().resolve(Constants.LANG_DIR);

        if (Files.notExists(directory)) {
            return;
        }

        // Search for locale files
        try (Stream<Path> files = Files.list(directory)) {
            for (final Path path : files.filter(Files::isRegularFile).sorted().toList()) {
                final String fileName = path.getFileName().toString();

                // Check if file matches locale file pattern
                if (!(fileName.startsWith(Constants.LANG_PREFIX))
                        || !(fileName.endsWith(Constants.LANG_EXTENSION))) {
                    continue;
                }

                final String languageTag = fileName.substring(Constants.LANG_PREFIX.length(),
                        fileName.length() - Constants.LANG_EXTENSION.length());
                final Locale locale = this.parseLocale(languageTag);

                if (locale != null && !(this.nodes.containsKey(locale))) {
                    // Load the locale file
                    this.loadLocale(locale);
                }
            }
        } catch (final IOException e) {
            this.plugin.getComponentLogger().error("Failed to discover locale files in '{}'", directory, e);
        }
    }

    /**
     * Parses a canonical BCP 47 language tag, or returns {@code null} if it is invalid.
     */
    private Locale parseLocale(final String languageTag) {
        try {
            final Locale locale = new Locale.Builder().setLanguageTag(languageTag).build();
            if (locale.equals(Locale.ROOT) || !locale.toLanguageTag().equals(languageTag)) {
                return null;
            }

            return locale;
        } catch (final IllformedLocaleException e) {
            return null;
        }
    }

    /**
     * Returns a message for the given locale, falling back to the default locale when needed.
     *
     * @param locale      the locale to look up
     * @param key         the message key
     * @param miniMessage the MiniMessage instance used to deserialize the message
     * @param resolvers   additional resolvers for this message
     * @return the localized message, or a component containing the key if no value is found
     */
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

    /**
     * Returns a message for the default locale.
     *
     * @param key         the message key
     * @param miniMessage the MiniMessage instance used to deserialize the message
     * @param resolvers   additional resolvers for this message
     * @return the localized message, or a component containing the key if no value is found
     */
    public Component getComponent(final String key,
                                  final MiniMessage miniMessage,
                                  final TagResolver... resolvers) {
        return this.getComponent(this.defaultLocale, key, miniMessage, resolvers);
    }

    /**
     * Returns a message list for the given locale, falling back to the default locale when needed.
     *
     * @param locale      the locale to look up
     * @param key         the message key
     * @param miniMessage the MiniMessage instance used to deserialize each message
     * @param resolvers   additional resolvers for these messages
     * @return the localized messages, or an empty list if no list is found
     */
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

    /**
     * Returns a message list for the default locale.
     *
     * @param key         the message key
     * @param miniMessage the MiniMessage instance used to deserialize each message
     * @param resolvers   additional resolvers for these messages
     * @return the localized messages, or an empty list if no list is found
     */
    public List<Component> getComponents(final String key,
                                         final MiniMessage miniMessage,
                                         final TagResolver... resolvers) {
        return this.getComponents(this.defaultLocale, key, miniMessage, resolvers);
    }

    /**
     * Returns a string for the given locale, falling back to the default locale when needed.
     *
     * @param locale the locale to look up
     * @param key    the message key
     * @return the localized string, or an empty string if no value is found
     */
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

    /**
     * Returns a string for the default locale.
     *
     * @param key the message key
     * @return the localized string, or an empty string if no value is found
     */
    public String getString(final String key) {
        return this.getString(this.defaultLocale, key);
    }

    /**
     * Returns the node for a key, falling back to the default locale.
     */
    private ConfigurationNode getNode(final Locale locale,
                                      final String key) {
        // Dotted message keys identify nested nodes
        final Object[] path = key.split("\\.");

        for (final Locale candidate : List.of(locale, this.defaultLocale)) {
            final CommentedConfigurationNode root = this.nodes.get(candidate);
            if (root == null) continue;

            final CommentedConfigurationNode node = root.node(path);

            if (!(node.virtual())) {
                return node;
            }
        }

        return null;
    }

    /**
     * Creates a resolver that combines registered placeholders with the supplied resolvers.
     */
    private TagResolver createResolver(final TagResolver... resolvers) {
        final List<TagResolver> all = new ArrayList<>(this.placeholders);
        all.addAll(List.of(resolvers));
        return TagResolver.resolver(all);
    }

    /**
     * Deserializes a message and applies the default text decoration.
     */
    private Component deserialize(final MiniMessage miniMessage,
                                  final String message,
                                  final TagResolver resolver) {
        return miniMessage.deserialize(message, resolver)
                .decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

}
