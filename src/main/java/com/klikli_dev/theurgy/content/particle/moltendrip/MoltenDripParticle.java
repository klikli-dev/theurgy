// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.particle.moltendrip;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/**
 * Small glowing molten drop that falls from the Crucible spout, reusing the vanilla drip sprite and falling
 * behaviour. Purely cosmetic and client-side.
 */
public class MoltenDripParticle extends SingleQuadParticle {

    private static final float GRAVITY = 0.06F;
    private static final float FRICTION = 0.98F;
    private static final int MAX_LIFETIME = 100;
    private static final int SMOKE_PUFF_PARTICLES = 3;
    private static final float LANDING_VOLUME = 0.18F;
    private static final float LANDING_PITCH_MIN = 1.25F;
    private static final float LANDING_PITCH_RANGE = 0.30F;

    public MoltenDripParticle(ClientLevel level, double x, double y, double z,
                              double xSpeed, double ySpeed, double zSpeed, TextureAtlasSprite sprite) {
        super(level, x, y, z, sprite);
        this.setSize(0.01F, 0.01F);
        this.xd = xSpeed;
        this.yd = ySpeed;
        this.zd = zSpeed;
        this.lifetime = MAX_LIFETIME;
        this.setColor(1.0F, 0.36F, 0.10F);
    }

    @Override
    public SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.OPAQUE;
    }

    @Override
    public int getLightCoords(float partialTick) {
        return LightCoordsUtil.withBlock(super.getLightCoords(partialTick), 15);
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }
        this.yd -= GRAVITY;
        this.move(this.xd, this.yd, this.zd);
        if (this.removed) {
            return;
        }
        if (this.handleEnvironment()) {
            return;
        }
        if (this.onGround) {
            this.landOnBlock();
            return;
        }
        this.xd *= FRICTION;
        this.yd *= FRICTION;
        this.zd *= FRICTION;
    }

    /**
     * Handles fluids and fire the drop falls into. Hot lava and fire consume it silently, water quenches it.
     *
     * @return true if the drop was consumed
     */
    private boolean handleEnvironment() {
        BlockPos pos = BlockPos.containing(this.x, this.y, this.z);
        BlockState state = this.level.getBlockState(pos);
        FluidState fluid = state.getFluidState();
        if (fluid.is(FluidTags.WATER) && this.y < pos.getY() + fluid.getHeight(this.level, pos)) {
            this.landInWater();
            return true;
        }
        if (fluid.is(FluidTags.LAVA) && this.y < pos.getY() + fluid.getHeight(this.level, pos)) {
            this.remove();
            return true;
        }
        if (state.is(Blocks.LAVA_CAULDRON)) {
            this.remove();
            return true;
        }
        if (state.is(Blocks.WATER_CAULDRON)) {
            this.landInWater();
            return true;
        }
        if (state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE)) {
            this.remove();
            return true;
        }
        if (state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT)) {
            this.remove();
            return true;
        }
        return false;
    }

    private void landOnBlock() {
        this.remove();
        this.playHiss();
        this.spawnSmokePuff();
    }

    private void landInWater() {
        this.remove();
        this.playHiss();
        this.spawnSmokePuff();
    }

    private void playHiss() {
        float pitch = LANDING_PITCH_MIN + this.random.nextFloat() * LANDING_PITCH_RANGE;
        this.level.playLocalSound(this.x, this.y, this.z, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS,
                LANDING_VOLUME, pitch, false);
    }

    private void spawnSmokePuff() {
        for (int i = 0; i < SMOKE_PUFF_PARTICLES; i++) {
            double dx = (this.random.nextDouble() - 0.5) * 0.12;
            double dz = (this.random.nextDouble() - 0.5) * 0.12;
            this.level.addParticle(ParticleTypes.SMOKE, this.x + dx, this.y + 0.02, this.z + dz,
                    dx * 0.25, 0.02 + this.random.nextDouble() * 0.02, dz * 0.25);
        }
    }
}
