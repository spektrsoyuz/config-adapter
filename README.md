# config-adapter

This is a Java library for managing configuration files and plugin messages.

```java
private PrimaryConfig primaryConfig;

void init() {
    // Initialize primary config
    this.primaryConfig = ConfigFactory.create(this.plugin, Constants.CONFIG_PRIMARY, PrimaryConfig.class, config -> {
        config.saveDefaults();
        config.load();
    });
}
```

```java
void example() {
    final Messages messages = new Messages(this); // Default: Locale.US
    messages.addLocale(Locale.US);
    messages.addLocale(Locale.GERMANY);
    messages.load(); // Discover server-provided locale files
}
```

Locale files use the `lang/messages_<language-tag>.conf` naming format, such as
`lang/messages_es-ES.conf`. Call `addLocale()` for bundled non-default locales first, then call
`load()` once to discover server-provided locale files. `load()` also loads the configured default
locale first, even if it was not explicitly added; it must exist as a bundled resource or a file in
`lang/`. `load()` can also be called later to reload registered locales and discover files added
since the previous load.