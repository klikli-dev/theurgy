// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock;

import com.klikli_dev.theurgy.content.apparatus.multiblock.bellows.BellowsBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.AbstractHeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.MercurialHeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.FluxCoilBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationConstants;
import com.klikli_dev.theurgy.content.principle.MercuryTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared heat-tier gates and mercury flux consumption for towers that purify mercury (incubation pedestal, aludel).
 * <p>
 * Crude work runs on any lit heater. Refined work needs a mercurial heater or a heater with powered bellows. Sublimated
 * work needs a mercurial heater and a flux coil facing the tower with enough flux, consumed per working tick.
 */
public final class MercuryTierHeating {

    private MercuryTierHeating() {
    }

    /**
     * @return all flux coils horizontally adjacent to {@code towerPos} that face the tower
     */
    public static List<FluxCoilBlockEntity> adjacentFluxCoils(Level level, BlockPos towerPos) {
        List<FluxCoilBlockEntity> coils = new ArrayList<>();
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos neighbour = towerPos.relative(direction);
            if (level.hasChunkAt(neighbour) && level.getBlockEntity(neighbour) instanceof FluxCoilBlockEntity coil
                    && coil.isFacing(towerPos)) {
                coils.add(coil);
            }
        }
        return coils;
    }

    public static @Nullable FluxCoilBlockEntity findFluxCoilWithFlux(Level level, BlockPos towerPos, int needed) {
        for (FluxCoilBlockEntity coil : adjacentFluxCoils(level, towerPos)) {
            if (coil.hasFlux(needed)) {
                return coil;
            }
        }
        return null;
    }

    public static void setFluxCoilsActive(Level level, BlockPos towerPos, boolean active) {
        for (FluxCoilBlockEntity coil : adjacentFluxCoils(level, towerPos)) {
            coil.setApparatusActive(active);
        }
    }

    /**
     * @return true if the heater has bellows pointing at it that are driven by motion, even before the heater was lit
     * long enough for the bellows to blow; once lit, {@link AbstractHeaterBlockEntity#getBellowsPower()} is positive.
     */
    public static boolean hasPoweredBellows(AbstractHeaterBlockEntity heater) {
        if (heater.getBellowsPower() > 0.0) {
            return true;
        }
        Level level = heater.getLevel();
        if (level == null) {
            return false;
        }
        BlockPos heaterPos = heater.getBlockPos();
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos neighbour = heaterPos.relative(direction);
            if (level.hasChunkAt(neighbour)
                    && level.getBlockEntity(neighbour) instanceof BellowsBlockEntity bellows
                    && bellows.isNozzleAt(heaterPos)
                    && bellows.getMotionRatio() > 0.0) {
                return true;
            }
        }
        return false;
    }

    /**
     * The single definition of REFINED heat: a mercurial heater, or a heater with powered bellows.
     * SUBLIMATED heat always satisfies this too because it requires a mercurial heater.
     */
    public static boolean providesRefinedHeat(@Nullable AbstractHeaterBlockEntity heater) {
        return heater != null && (heater instanceof MercurialHeaterBlockEntity || hasPoweredBellows(heater));
    }

    /**
     * @return true if the heater and its optional apparatus can run work of the given mercury tier right now,
     * without consuming anything
     */
    public static boolean isTierReady(Level level, BlockPos towerPos, @Nullable AbstractHeaterBlockEntity heater, MercuryTier tier) {
        if (heater == null || !heater.hasHeatSource()) {
            return false;
        }
        return switch (tier) {
            case CRUDE -> true;
            case REFINED -> providesRefinedHeat(heater);
            case SUBLIMATED -> heater instanceof MercurialHeaterBlockEntity
                    && findFluxCoilWithFlux(level, towerPos, IncubationConstants.FLUX_COIL_CONSUMPTION_PER_TICK) != null;
        };
    }

    /**
     * @return the hint describing why the tier cannot run, or null if the tier gate is satisfied (including a heat
     * source and, for sublimated tier, a charged flux coil)
     */
    public static @Nullable Component blocker(Level level, BlockPos towerPos, @Nullable AbstractHeaterBlockEntity heater, MercuryTier tier) {
        if (heater == null || !heater.hasHeatSource()) {
            return Component.translatable("theurgy.apparatus.incubation.blocked.cold");
        }
        boolean isMercurial = heater instanceof MercurialHeaterBlockEntity;
        if (tier == MercuryTier.REFINED && !providesRefinedHeat(heater)) {
            return Component.translatable("theurgy.apparatus.incubation.blocked.needs_heat_tier",
                    Component.translatable(tier.translationKey()));
        }
        if (tier == MercuryTier.SUBLIMATED) {
            if (!isMercurial) {
                return Component.translatable("theurgy.apparatus.incubation.blocked.needs_heat_tier",
                        Component.translatable(tier.translationKey()));
            }
            List<FluxCoilBlockEntity> coils = adjacentFluxCoils(level, towerPos);
            if (coils.isEmpty()) {
                return Component.translatable("theurgy.apparatus.incubation.blocked.needs_flux_coil");
            }
            if (coils.stream().noneMatch(coil -> coil.hasFlux(IncubationConstants.FLUX_COIL_CONSUMPTION_PER_TICK))) {
                return Component.translatable("theurgy.apparatus.incubation.blocked.needs_flux");
            }
        }
        return null;
    }

    /**
     * Consumes one working tick of heat and, for sublimated tier, flux. Does nothing and returns false if the tier gate
     * or heat source is missing.
     */
    public static boolean tryProvideTierHeat(Level level, BlockPos towerPos, AbstractHeaterBlockEntity heater, MercuryTier tier) {
        double bellowsPower = heater.getBellowsPower();
        boolean isMercurial = heater instanceof MercurialHeaterBlockEntity;

        if (tier == MercuryTier.REFINED && !providesRefinedHeat(heater)) {
            setFluxCoilsActive(level, towerPos, false);
            return false;
        }

        FluxCoilBlockEntity usedCoil = null;
        if (tier == MercuryTier.SUBLIMATED) {
            if (!isMercurial) {
                setFluxCoilsActive(level, towerPos, false);
                return false;
            }
            usedCoil = findFluxCoilWithFlux(level, towerPos, IncubationConstants.FLUX_COIL_CONSUMPTION_PER_TICK);
            if (usedCoil == null) {
                setFluxCoilsActive(level, towerPos, false);
                return false;
            }
        }

        if (!heater.tryProvideHeat(1 + AbstractHeaterBlockEntity.FUEL_RATE_PER_BELLOWS * bellowsPower)) {
            setFluxCoilsActive(level, towerPos, false);
            return false;
        }

        if (usedCoil != null) {
            if (!usedCoil.tryConsumeFlux(IncubationConstants.FLUX_COIL_CONSUMPTION_PER_TICK)) {
                setFluxCoilsActive(level, towerPos, false);
                return false;
            }
            usedCoil.setApparatusActive(true);
            for (FluxCoilBlockEntity other : adjacentFluxCoils(level, towerPos)) {
                if (other != usedCoil) {
                    other.setApparatusActive(false);
                }
            }
        } else {
            setFluxCoilsActive(level, towerPos, false);
        }
        return true;
    }
}
