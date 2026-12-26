// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.mixin;

import net.minecraft.core.Holder;
import net.minecraft.tags.TagKey;
import net.neoforged.neoforge.common.conditions.ConditionContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Makes {@link ConditionContext#getTag(TagKey)} prefer the pending tag contents over the registry tag, as NeoForge 26.4 does.
 * <p>
 * Tags that are bound to nothing at registry freeze (e.g. {@code c:ingots/silver}, which Occultism uses to repair its tools)
 * are still pending while recipes are first loaded. NeoForge 26.3 returns the registry tag whenever it is bound, even if it is
 * empty, so {@code not(tag_empty)} conditions fail and the recipes are dropped.
 * <p>
 * Reason: NeoForge #3824 (fixed in 26.4, not backported to 26.3 yet).
 * Remove this mixin once the minimum supported 26.3 NeoForge version includes the backport.
 */
@Mixin(ConditionContext.class)
public abstract class ConditionContextMixin {
    @Shadow
    @Final
    private Map<TagKey<?>, List<? extends Holder<?>>> pendingContents;

    @Inject(method = "getTag", at = @At("HEAD"), cancellable = true)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    private <T> void theurgy$preferPendingTags(TagKey<T> key, CallbackInfoReturnable<Collection<Holder<T>>> cir) {
        List<? extends Holder<?>> pending = this.pendingContents.get(key);
        if (pending != null) {
            cir.setReturnValue((Collection) pending);
        }
    }
}
