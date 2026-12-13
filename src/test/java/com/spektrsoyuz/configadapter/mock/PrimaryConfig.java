/**
 * Copyright (c) 2026 SpektrSoyuz. All rights reserved.
 */
package com.spektrsoyuz.configadapter.mock;

import com.spektrsoyuz.configadapter.config.Config;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.spongepowered.configurate.objectmapping.ConfigSerializable;

/**
 * Mock config for testing.
 *
 * @since 26.4
 */
@Getter
@Setter
@Accessors(fluent = true)
@ConfigSerializable
public final class PrimaryConfig extends Config {

    private String name = "default";

    private boolean enabled = true;

}
