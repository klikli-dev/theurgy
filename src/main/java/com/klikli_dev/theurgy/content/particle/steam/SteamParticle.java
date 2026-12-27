// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.particle.steam;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.Mth;

/**
 * Small, soft white steam wisp. {@code quadSize} is a half-extent (the quad is drawn from
 * {@code -quadSize} to {@code +quadSize}), so at 16 pixels per block a visible width of
 * {@code 2 * quadSize * 16} pixels needs {@code quadSize} 0.046875 for 1.5 px and 0.09375 for 3 px.
 */
public class SteamParticle extends SingleQuadParticle {

    public static final int LIFETIME = 22;
    /** Half-extent at spawn: 1.5 px visible width. */
    public static final float INITIAL_QUAD_SIZE = 0.046875f;
    /** Half-extent at the end of life: 3 px visible width, never exceeded. */
    public static final float MAX_QUAD_SIZE = 0.09375f;
    public static final float START_ALPHA = 0.6f;
    public static final float COLOR_R = 0.96f;
    public static final float COLOR_G = 0.97f;
    public static final float COLOR_B = 0.98f;
    /** Applied by {@link net.minecraft.client.particle.Particle#tick()} to every velocity each tick. */
    public static final float FRICTION = 0.92f;

    private final SpriteSet spriteSet;

    public SteamParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet spriteSet) {
        super(level, x, y, z, 0.0, 0.0, 0.0, spriteSet.first());
        this.hasPhysics = false;
        this.friction = FRICTION;
        this.lifetime = LIFETIME;
        this.quadSize = INITIAL_QUAD_SIZE;
        this.setColor(COLOR_R, COLOR_G, COLOR_B);
        this.setAlpha(START_ALPHA);
        // Assign directly: the velocity-taking constructor randomises and rescales speeds.
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.spriteSet = spriteSet;
        this.setSpriteFromAge(spriteSet);
    }

    @Override
    public SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.TRANSLUCENT;
    }

    @Override
    public float getQuadSize(float partialTick) {
        float progress = Mth.clamp((this.age + partialTick) / (float) this.lifetime, 0.0f, 1.0f);
        return Mth.lerp(progress, INITIAL_QUAD_SIZE, MAX_QUAD_SIZE);
    }

    @Override
    public void tick() {
        super.tick();
        float progress = Mth.clamp((float) this.age / this.lifetime, 0.0f, 1.0f);
        this.setAlpha(START_ALPHA * (1.0f - progress));
        this.setSpriteFromAge(this.spriteSet);
    }

    @Override
    public boolean isAlive() {
        return this.age < this.lifetime;
    }
}
