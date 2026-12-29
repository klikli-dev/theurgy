// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation;

import com.klikli_dev.magicparticleslib.premade.particle.glow.GlowParticleOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Sparse glowing wisps spiralling from the shard to the crystal of a running excitation coil. Client-side only,
 * rate-limited and respecting the vanilla particle setting; emits nothing while the coil is paused.
 */
public final class ExcitationCoilClientParticles {

    private static final int CYAN = 0x78E8FF;
    private static final int WHITE_CYAN = 0xE8FCFF;
    private static final int VIOLET = 0xB88CFF;

    private ExcitationCoilClientParticles() {
    }

    public static void tick(ExcitationCoilBlockEntity blockEntity) {
        Level level = blockEntity.getLevel();
        if (level == null || !level.isClientSide()) {
            return;
        }
        BlockState state = blockEntity.getBlockState();
        if (!state.hasProperty(ExcitationCoilBlock.ACTIVE) || !state.getValue(ExcitationCoilBlock.ACTIVE)) {
            return;
        }
        ParticleStatus setting = Minecraft.getInstance().options.particles().get();
        if (setting == ParticleStatus.MINIMAL) {
            return;
        }
        int interval = setting == ParticleStatus.DECREASED ? 10 : 4;
        long gameTime = level.getGameTime();
        if (gameTime % interval != 0) {
            return;
        }
        float chance = setting == ParticleStatus.DECREASED ? 0.35F : 0.65F;
        if (level.getRandom().nextFloat() > chance) {
            return;
        }

        Direction facing = state.hasProperty(ExcitationCoilBlock.FACING)
                ? state.getValue(ExcitationCoilBlock.FACING) : Direction.NORTH;
        Vec3 shard = ExcitationCoilGeometry.shardLocal(facing);
        Vec3 crystal = ExcitationCoilGeometry.crystalTipLocal(facing);
        Vec3 origin = Vec3.atLowerCornerOf(blockEntity.getBlockPos());
        double t = Math.min(0.95, 0.1 + level.getRandom().nextDouble() * 0.8);
        Vec3 center = shard.lerp(crystal, t);
        double spiralRadius = 0.09 * Math.sin(Math.PI * t);
        double angle = t * Math.PI * 4.0 + gameTime * 0.35;
        Vec3 axis = crystal.subtract(shard).normalize();
        Vec3 side = axis.cross(new Vec3(0.0, 1.0, 0.0));
        if (side.lengthSqr() < 1.0e-6) {
            side = axis.cross(new Vec3(1.0, 0.0, 0.0));
        }
        side = side.normalize();
        Vec3 up = axis.cross(side).normalize();
        Vec3 position = center.add(side.scale(Math.cos(angle) * spiralRadius))
                .add(up.scale(Math.sin(angle) * spiralRadius))
                .add(origin);

        var random = level.getRandom();
        int color = switch (random.nextInt(4)) {
            case 0 -> VIOLET;
            case 1, 2 -> CYAN;
            default -> WHITE_CYAN;
        };
        GlowParticleOptions options = GlowParticleOptions.of(ARGB.color(180, (color >> 16) & 0xFF, (color >> 8) & 0xFF, color & 0xFF))
                .disableDepthTest(false)
                .shrinkWithAge(true)
                .size(0.07F + 0.04F * random.nextFloat())
                .age(10 + random.nextInt(8));
        Vec3 drift = axis.scale(0.012 + 0.01 * random.nextDouble());
        level.addParticle(options, position.x, position.y, position.z,
                drift.x, drift.y + 0.01, drift.z);
    }
}
