// SPDX-FileCopyrightText: 2022 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.config;

import com.klikli_dev.theurgy.content.render.HeldStackFitRenderMode;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.EnumValue;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;

public class ClientConfig {

    /**
     * How much of the mercury flux battery light is drawn. {@link #FULL} is the original look.
     */
    public enum BatteryLightQuality {
        FULL,
        REDUCED,
        MINIMAL
    }

    private static final ClientConfig instance = new ClientConfig();

    public final Rendering rendering;

    public final ModConfigSpec spec;

    private ClientConfig() {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        this.rendering = new Rendering(builder);
        this.spec = builder.build();
    }

    public static ClientConfig get() {
        return instance;
    }

    public static class Rendering {

        public final BooleanValue renderSulfurSourceItem;
        public final BooleanValue enableItemHUD;
        public final BooleanValue enableInWorldHUD;
        public final BooleanValue enableApparatusCrosshairHUD;
        public final BooleanValue enableApparatusJadeInfo;
        public final BooleanValue enableHeldStackFitOutline;
        public final ModConfigSpec.EnumValue<HeldStackFitRenderMode> heldStackFitOutlineRenderMode;
        public final ModConfigSpec.DoubleValue itemHUDScale;
        public final IntValue wireLineWidth;
        public final BooleanValue useSimpleWireRenderer;
        public final BooleanValue enableWireFluxPulses;
        public final BooleanValue enableConnectorEffects;
        public final EnumValue<BatteryLightQuality> batteryLightQuality;
        public final IntValue batteryLightNearDistance;
        public final IntValue batteryLightMidDistance;
        public final IntValue batteryLightMaxDistance;

        public Rendering(ModConfigSpec.Builder builder) {
            builder.comment("Rendering Settings").push("rendering");

            this.renderSulfurSourceItem = builder
                    .comment("True to show the icon of the source item on top of the sulfur jar icon, false to hide it (source item will still be shown on hover in item name).",
                            "Disabling this setting may improve performance in inventories with lots of sulfur item stacks.")
                    .define("renderSulfurSourceItem", true);

            this.enableItemHUD = builder
                    .comment("True to enable the item HUD, false to disable it.")
                    .define("enableItemHUD", true);

            this.enableInWorldHUD = builder
                    .comment("True to enable the in-world HUD when looking at supported machine blocks, false to disable it.",
                            "Disable this if you use another overlay mod such as Jade and want it to provide the in-world block information instead.")
                    .define("enableInWorldHUD", true);

            this.enableApparatusCrosshairHUD = builder
                    .comment("True to show the crosshair HUD when looking at multiblock apparatus blocks and brass pipes, false to disable it.")
                    .define("enableApparatusCrosshairHUD", true);

            this.enableApparatusJadeInfo = builder
                    .comment("True to show full multiblock apparatus details in Jade and the top-center in-world HUD instead of keeping them minimal.")
                    .define("enableApparatusJadeInfo", false);

            this.enableHeldStackFitOutline = builder
                    .comment("True to enable held-stack fit outlines on supported apparatuses, false to disable them.")
                    .define("enableHeldStackFitOutline", true);

            this.heldStackFitOutlineRenderMode = builder
                    .comment("Controls whether held-stack fit outlines show only green for accepted items or also red for non-accepted items.")
                    .defineEnum("heldStackFitOutlineRenderMode", HeldStackFitRenderMode.GREEN_ONLY);

            this.itemHUDScale = builder
                    .comment("The scale of the Item HUD text (e.g. for the mercurial wand).")
                    .defineInRange("hudScale", 0.7, 0.25, 3);

            this.wireLineWidth = builder
                    .comment("The line width of wires rendered in-world. Higher values produce thicker wires.",
                            "Note: Line width rendering is platform-dependent and may be limited to 1 on some GPUs.")
                    .defineInRange("wireLineWidth", 2, 1, 64);

            this.useSimpleWireRenderer = builder
                    .comment("True to render logistics wires with RenderType.lines() instead of distanceLines().",
                            "If shaders are used, this type might allow wires to show when they otherwise do not render.")
                    .define("useSimpleWireRenderer", false);

            this.enableWireFluxPulses = builder
                    .comment("True to render glowing pulses along wires while they carry mercury flux, items or fluids, false to switch the effect off.")
                    .define("enableWireFluxPulses", true);

            this.enableConnectorEffects = builder
                    .comment("True to render the energy effects between logistics connectors and their floating terminals and the ambient particles around connection nodes, false to switch them off.")
                    .define("enableConnectorEffects", true);

            this.batteryLightQuality = builder
                    .comment("How much detail the light inside mercury flux batteries is drawn with.",
                            "FULL is the complete effect: 14 streaks per block, link pulses, glowing streak heads and bulb halos.",
                            "REDUCED draws half of the streaks and keeps everything else.",
                            "MINIMAL only draws the core glow, the light on the back wall and the bulb halos.")
                    .defineEnum("batteryLightQuality", BatteryLightQuality.FULL);

            this.batteryLightNearDistance = builder
                    .comment("Distance in blocks up to which battery light uses the highest detail.",
                            "Defaults to 16 blocks, the original distance.")
                    .defineInRange("batteryLightNearDistance", 16, 4, 128);

            this.batteryLightMidDistance = builder
                    .comment("Distance in blocks up to which battery light uses medium detail. Beyond it only the soft glow remains.",
                            "Defaults to 40 blocks, the original distance.")
                    .defineInRange("batteryLightMidDistance", 40, 8, 192);

            this.batteryLightMaxDistance = builder
                    .comment("Maximum distance in blocks at which battery light is drawn.",
                            "Defaults to 96 blocks, the original distance.")
                    .defineInRange("batteryLightMaxDistance", 96, 16, 256);

            builder.pop();
        }
    }
}
