// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryflux.render;

import com.klikli_dev.magicparticleslib.premade.particle.glow.GlowParticleOptions;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Sparse glowing sparks along an active transporter beam. Client-side only, rate-limited per transporter and
 * respecting the vanilla particle setting.
 */
public final class MercuryFluxTransporterClientParticles {

    private static final int CYAN = 0x78E8FF;
    private static final int WHITE_CYAN = 0xE8FCFF;
    private static final int VIOLET = 0xB88CFF;

    private MercuryFluxTransporterClientParticles() {
    }

    public static void tick(MercuryFluxTransporterBlockEntity blockEntity) {
        Level level = blockEntity.getLevel();
        if (level == null || !level.isClientSide() || !blockEntity.isBeaming()) {
            return;
        }
        ParticleStatus setting = Minecraft.getInstance().options.particles().get();
        if (setting == ParticleStatus.MINIMAL) {
            return;
        }
        int interval = setting == ParticleStatus.DECREASED ? 9 : 3;
        if (level.getGameTime() % interval != 0) {
            return;
        }
        float chance = setting == ParticleStatus.DECREASED ? 0.3F : 0.6F;
        if (level.getRandom().nextFloat() > chance) {
            return;
        }

        BlockPos targetPos = blockEntity.getBeamTargetPos();
        if (targetPos == null) {
            return;
        }
        double timeSeconds = level.getGameTime() / 20.0;
        Vec3 start = MercuryFluxTransporterBeamVisuals.originWorld(blockEntity, timeSeconds);
        Vec3 end = MercuryFluxTransporterBeamVisuals.targetWorld(level, targetPos, timeSeconds);
        if (end.distanceToSqr(start) < 1.0e-6) {
            return;
        }
        double t = 0.55 + level.getRandom().nextDouble() * 0.45;
        Vec3 center = start.lerp(end, t);
        var random = level.getRandom();
        double spread = 0.08 + 0.12 * random.nextDouble();
        double x = center.x + (random.nextDouble() - 0.5) * spread;
        double y = center.y + (random.nextDouble() - 0.5) * spread;
        double z = center.z + (random.nextDouble() - 0.5) * spread;
        int color = switch (random.nextInt(4)) {
            case 0 -> VIOLET;
            case 1, 2 -> CYAN;
            default -> WHITE_CYAN;
        };
        GlowParticleOptions options = GlowParticleOptions.of(ARGB.color(190, (color >> 16) & 0xFF, (color >> 8) & 0xFF, color & 0xFF))
                .disableDepthTest(false)
                .shrinkWithAge(true)
                .size(0.09F + 0.05F * random.nextFloat())
                .age(12 + random.nextInt(10));
        Vec3 drift = end.subtract(start).normalize().scale(0.015 + 0.015 * random.nextDouble());
        level.addParticle(options, x, y, z,
                drift.x + (random.nextDouble() - 0.5) * 0.01,
                drift.y + (random.nextDouble() - 0.5) * 0.01,
                drift.z + (random.nextDouble() - 0.5) * 0.01);
    }
}
