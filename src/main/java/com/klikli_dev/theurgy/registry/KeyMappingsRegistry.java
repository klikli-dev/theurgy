// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.registry;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.TheurgyConstants;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public class KeyMappingsRegistry {
    public static final KeyMapping.Category CATEGORY = new KeyMapping.Category(Theurgy.loc("keybindings"));

    public static final KeyMapping SHOW_HELD_STACK_FIT_OUTLINE =
            new KeyMapping(TheurgyConstants.I18n.Key.SHOW_HELD_STACK_FIT_OUTLINE, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_UNKNOWN), CATEGORY);

    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
        event.register(SHOW_HELD_STACK_FIT_OUTLINE);
    }

    public static boolean isHeldStackFitOutlineKeyActive() {
        // Intentionally treat an unbound key as always active so the config alone can enable rendering.
        return SHOW_HELD_STACK_FIT_OUTLINE.isUnbound() || SHOW_HELD_STACK_FIT_OUTLINE.isDown();
    }

}
