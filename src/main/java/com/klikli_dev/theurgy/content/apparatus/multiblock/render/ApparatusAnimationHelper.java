// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.render;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;

/**
 * Reusable GeckoLib animation handlers for state-driven and load-driven apparatus block entities.
 */
public final class ApparatusAnimationHelper {

    private ApparatusAnimationHelper() {
    }

    /**
     * Drives {@code animation.<name>.off}, {@code start}, {@code on}, {@code stop} from a boolean active state.
     */
    public static final class StateDriver<T extends GeoAnimatable> {
        private final RawAnimation offAnim;
        private final RawAnimation onAnim;
        private final RawAnimation startAndOnAnim;
        private final RawAnimation stopAndOffAnim;
        private boolean wasActive;

        public StateDriver(String name, boolean hasTransitions) {
            this.offAnim = RawAnimation.begin().thenLoop("animation." + name + ".off");
            this.onAnim = RawAnimation.begin().thenLoop("animation." + name + ".on");
            if (hasTransitions) {
                this.startAndOnAnim = RawAnimation.begin()
                        .thenPlay("animation." + name + ".start")
                        .thenLoop("animation." + name + ".on");
                this.stopAndOffAnim = RawAnimation.begin()
                        .thenPlay("animation." + name + ".stop")
                        .thenLoop("animation." + name + ".off");
            } else {
                this.startAndOnAnim = this.onAnim;
                this.stopAndOffAnim = this.offAnim;
            }
        }

        public PlayState handle(AnimationTest<T> event, boolean active) {
            AnimationController<T> controller = event.controller();
            if (this.wasActive && !active) {
                controller.setAnimation(this.stopAndOffAnim);
            } else if (!this.wasActive && active) {
                controller.setAnimation(this.startAndOnAnim);
            } else if (!this.wasActive && !active && !controller.isAnimatingBones()) {
                controller.setAnimation(this.offAnim);
            } else if (this.wasActive && active && !controller.isAnimatingBones()) {
                controller.setAnimation(this.onAnim);
            }
            this.wasActive = active;
            return PlayState.CONTINUE;
        }
    }

    /**
     * Drives {@code animation.<name>.off}, {@code on}, {@code stop} from a 0..100 load percentage,
     * scaling playback speed proportionally to load.
     */
    public static final class LoadDriver<T extends GeoAnimatable> {
        private final RawAnimation offAnim;
        private final RawAnimation onAnim;
        private final RawAnimation stopAndOffAnim;
        private boolean wasRunning;

        public LoadDriver(String name, boolean hasStopTransition) {
            this.offAnim = RawAnimation.begin().thenLoop("animation." + name + ".off");
            this.onAnim = RawAnimation.begin().thenLoop("animation." + name + ".on");
            this.stopAndOffAnim = hasStopTransition
                    ? RawAnimation.begin().thenPlay("animation." + name + ".stop").thenLoop("animation." + name + ".off")
                    : this.offAnim;
        }

        public PlayState handle(AnimationTest<T> event, int load) {
            AnimationController<T> controller = event.controller();
            boolean running = load > 0;
            controller.setAnimationSpeed(running ? Math.max(0.15, load / 100.0) : 1.0);

            if (this.wasRunning && !running) {
                controller.setAnimation(this.stopAndOffAnim);
            } else if (!this.wasRunning && running) {
                controller.setAnimation(this.onAnim);
            } else if (!this.wasRunning && !running && !controller.isAnimatingBones()) {
                controller.setAnimation(this.offAnim);
            } else if (this.wasRunning && running && !controller.isAnimatingBones()) {
                controller.setAnimation(this.onAnim);
            }
            this.wasRunning = running;
            return PlayState.CONTINUE;
        }
    }

    /**
     * Drives looping {@code animation.<name>.idle} and {@code animation.<name>.working} clips from a boolean active state.
     */
    public static final class IdleWorkingDriver<T extends GeoAnimatable> {
        private final RawAnimation idleAnim;
        private final RawAnimation workingAnim;
        private boolean wasActive;

        public IdleWorkingDriver(String name) {
            this.idleAnim = RawAnimation.begin().thenLoop("animation." + name + ".idle");
            this.workingAnim = RawAnimation.begin().thenLoop("animation." + name + ".working");
        }

        public PlayState handle(AnimationTest<T> event, boolean active) {
            AnimationController<T> controller = event.controller();
            if (active != this.wasActive || !controller.isAnimatingBones()) {
                controller.setAnimation(active ? this.workingAnim : this.idleAnim);
            }
            this.wasActive = active;
            return PlayState.CONTINUE;
        }
    }
}
