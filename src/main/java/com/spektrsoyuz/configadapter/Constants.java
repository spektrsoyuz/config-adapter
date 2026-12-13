/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.configadapter;

import java.util.Locale;

/**
 * Class for library-wide constants.
 *
 * @since 1.0.0
 */
public final class Constants {

    /**
     * The default locale.
     */
    public static final Locale DEFAULT_LOCALE = Locale.US;
    /**
     * The default language directory.
     */
    public static final String LANG_DIR = "lang";
    /**
     * The default language prefix.
     */
    public static final String LANG_PREFIX = "messages_";
    /**
     * The default config file extension.
     */
    public static final String LANG_EXTENSION = ".conf";

    /**
     * Constructor.
     */
    private Constants() {
        throw new UnsupportedOperationException("This class cannot be instantiated.");
    }

}
