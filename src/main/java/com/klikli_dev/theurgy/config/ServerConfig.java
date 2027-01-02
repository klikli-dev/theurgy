// SPDX-FileCopyrightText: 2022 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.config;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

public class ServerConfig {

    private static final ServerConfig instance = new ServerConfig();
    public final TooltipHandler tooltipHandler;
    public final ModConfigSpec spec;

    private ServerConfig() {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        this.tooltipHandler = new TooltipHandler(builder);
        this.spec = builder.build();
    }

    public static ServerConfig get() {
        return instance;
    }

    public static class TooltipHandler {
        public ModConfigSpec.ConfigValue<List<? extends String>> additionalTooltipHandlerNamespaces;

        public TooltipHandler(ModConfigSpec.Builder builder) {
            builder.comment("Tooltip Handler Settings").push("tooltipHandler");

            this.additionalTooltipHandlerNamespaces = builder
                    .comment(
                            "Theurgy automatically adds tooltips for sulfur items.",
                            "When adding a sulfur that is not in the 'theurgy' or 'kubejs' namespace, the namespace needs to be added to this list in order for the tooltip to show.",
                            "Format is: [\"<my_mod_namespace>\", \"<my_modpack_namespace>\", ...]"
                    )
                    .defineListAllowEmpty("additionalTooltipHandlerNamespaces", List.of(), () -> "namespace", e -> true);

            builder.pop();
        }
    }

}
