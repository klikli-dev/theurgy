// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;

/**
 * Looping working sound for an apparatus block. Fades in smoothly, stops when the block stops working or is removed,
 * and supports optional dynamic pitch (e.g. scaled by motion load).
 */
public final class ApparatusWorkingSound extends AbstractTickableSoundInstance {

    private static final Map<BlockPos, ApparatusWorkingSound> ACTIVE = new HashMap<>();
    private static final float VOLUME = 1.0F;
    private static final int FADE_IN_TICKS = 20;

    private final ClientLevel level;
    private final BlockPos pos;
    private final BooleanSupplier stillActive;
    private final DoubleSupplier pitchSupplier;
    private int age;

    private ApparatusWorkingSound(
            SoundEvent sound,
            ClientLevel level,
            BlockPos pos,
            BooleanSupplier stillActive,
            DoubleSupplier pitchSupplier
    ) {
        super(sound, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.level = level;
        this.pos = pos.immutable();
        this.stillActive = stillActive;
        this.pitchSupplier = pitchSupplier;
        this.looping = true;
        this.delay = 0;
        this.relative = false;
        this.volume = 0.0F;
        this.x = pos.getX() + 0.5D;
        this.y = pos.getY() + 0.5D;
        this.z = pos.getZ() + 0.5D;
    }

    public static void ensurePlaying(ClientLevel level, BlockPos pos, SoundEvent sound, BooleanSupplier stillActive) {
        ensurePlaying(level, pos, sound, stillActive, () -> 1.0D);
    }

    public static void ensurePlaying(
            ClientLevel level,
            BlockPos pos,
            SoundEvent sound,
            BooleanSupplier stillActive,
            DoubleSupplier pitchSupplier
    ) {
        if (!stillActive.getAsBoolean()) {
            return;
        }
        SoundManager soundManager = Minecraft.getInstance().getSoundManager();
        ApparatusWorkingSound active = ACTIVE.get(pos);
        if (active != null && active.level == level && !active.isStopped() && soundManager.isActive(active)) {
            return;
        }
        if (active != null) {
            active.stop();
        }
        ApparatusWorkingSound instance = new ApparatusWorkingSound(sound, level, pos, stillActive, pitchSupplier);
        ACTIVE.put(pos.immutable(), instance);
        soundManager.play(instance);
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        if (this.level.getBlockEntity(this.pos) == null || !this.stillActive.getAsBoolean()) {
            this.stop();
            ACTIVE.remove(this.pos, this);
            return;
        }

        this.age++;
        this.volume = VOLUME * Mth.clamp(this.age / (float) FADE_IN_TICKS, 0.0F, 1.0F);
        this.pitch = (float) Mth.clamp(this.pitchSupplier.getAsDouble(), 0.5D, 2.0D);
    }
}
