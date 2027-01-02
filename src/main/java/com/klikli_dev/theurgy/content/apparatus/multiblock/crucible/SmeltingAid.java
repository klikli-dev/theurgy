// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.crucible;

import com.klikli_dev.theurgy.content.item.principle.PrincipleMercuryItem;
import com.klikli_dev.theurgy.content.item.principle.PrincipleSaltItem;
import com.klikli_dev.theurgy.content.principle.MercuryTier;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Smelting aids for ground ore in the Crucible. Each aid adds a fourth of the base reference yield, i.e. +25 percentage
 * points on ground ore. Aids are not stored in the Crucible: they are taken transactionally from connected Salt Vessels
 * and Mercury Vessels when a ground ore job starts, and only if they can still raise the yield under the cap at the
 * heat available then.
 */
public enum SmeltingAid {
    /** Fixation: any principle salt, all domains. Legacy alchemical salts do not count. */
    SALT {
        @Override
        public boolean matches(ItemStack stack) {
            return !stack.isEmpty() && stack.getItem() instanceof PrincipleSaltItem;
        }

        @Override
        public String displayNameKey() {
            return "theurgy.apparatus.hud.crucible.aid.name.salt";
        }
    },
    /** Amalgamation: Crude Mercury only. */
    MERCURY {
        @Override
        public boolean matches(ItemStack stack) {
            return !stack.isEmpty() && stack.getItem() instanceof PrincipleMercuryItem mercury
                    && mercury.tier() == MercuryTier.CRUDE;
        }

        @Override
        public String displayNameKey() {
            return "theurgy.apparatus.hud.crucible.aid.name.mercury";
        }
    };

    public int mask() {
        return 1 << this.ordinal();
    }

    public int yieldBonusPercent() {
        return CrucibleConstants.AID_YIELD_BONUS_PERCENT;
    }

    public abstract boolean matches(ItemStack stack);

    public abstract String displayNameKey();

    public static @Nullable SmeltingAid forStack(ItemStack stack) {
        for (SmeltingAid aid : values()) {
            if (aid.matches(stack)) {
                return aid;
            }
        }
        return null;
    }
}
