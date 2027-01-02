// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.logisticsconnectionnode;

import com.klikli_dev.magicparticleslib.premade.particle.glow.GlowParticleOptions;
import com.klikli_dev.theurgy.config.ClientConfig;
import com.klikli_dev.theurgy.content.apparatus.logistics.LogisticsConnectorEffectGeometry;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Sparse ambient glow motes around the mercury orb of a connection node. Client-side only, respecting both
 * {@code enableConnectorEffects} and the vanilla particle setting.
 */
public final class LogisticsConnectionNodeClientParticles {

    private LogisticsConnectionNodeClientParticles() {
    }

    public static void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!ClientConfig.get().rendering.enableConnectorEffects.get()) {
            return;
        }
        ParticleStatus setting = Minecraft.getInstance().options.particles().get();
        if (setting == ParticleStatus.MINIMAL) {
            return;
        }
        // Vanilla calls animateTick ~0.46 times/sec per nearby block; gate further to ~1 mote every 4-5s (ALL) or 8-9s (DECREASED).
        float chance = setting == ParticleStatus.DECREASED ? 0.25F : 0.5F;
        if (random.nextFloat() >= chance) {
            return;
        }

        Vec3 orbCenter = LogisticsConnectionNodeBlock.orbCenterLocal(state.getValue(LogisticsConnectionNodeBlock.FACING));
        double theta = random.nextDouble() * Math.PI * 2.0;
        double cosPhi = random.nextDouble() * 2.0 - 1.0;
        double sinPhi = Math.sqrt(Math.max(0.0, 1.0 - cosPhi * cosPhi));
        double dirX = Math.cos(theta) * sinPhi;
        double dirY = cosPhi;
        double dirZ = Math.sin(theta) * sinPhi;
        double radius = LogisticsConnectionNodeBlock.ORB_RADIUS * (0.95 + 0.4 * random.nextDouble());

        double x = pos.getX() + orbCenter.x + dirX * radius;
        double y = pos.getY() + orbCenter.y + dirY * radius;
        double z = pos.getZ() + orbCenter.z + dirZ * radius;

        int color = switch (random.nextInt(4)) {
            case 0 -> LogisticsConnectorEffectGeometry.VIOLET_FLUX;
            case 1, 2 -> LogisticsConnectorEffectGeometry.EDGE_FLUX;
            default -> LogisticsConnectorEffectGeometry.CORE_FLUX;
        };
        GlowParticleOptions options = GlowParticleOptions.of(
                        ARGB.color(165, (color >> 16) & 0xFF, (color >> 8) & 0xFF, color & 0xFF))
                .disableDepthTest(false)
                .shrinkWithAge(true)
                .size(0.045F + 0.03F * random.nextFloat())
                .age(18 + random.nextInt(14));

        double drift = 0.002 + 0.003 * random.nextDouble();
        level.addParticle(options, x, y, z, dirX * drift, dirY * drift + 0.004, dirZ * drift);
    }
}
