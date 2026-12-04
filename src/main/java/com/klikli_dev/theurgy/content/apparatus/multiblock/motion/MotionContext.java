// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.motion;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.bellows.BellowsBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.boiler.BoilerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pump.PumpBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.tank.TankBlockEntity;
import com.klikli_dev.theurgy.registry.FluidTagRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * The fluid storage of one apparatus network, as seen by the motion system: boiler buffers and tanks.
 * <p>
 * Steam is taken from boilers first, then from tanks. Water is taken from boilers first, then from tanks.
 * Boilers and tanks are visited in position order, so draws are deterministic.
 *
 * @param level   the level the network is in
 * @param network the scanned network
 */
public record MotionContext(LevelReader level, ApparatusNetwork network) {

    /**
     * @return the boilers of the network, sorted by position
     */
    public List<BoilerBlockEntity> boilers() {
        return this.blockEntities(ApparatusRole.BOILER, BoilerBlockEntity.class);
    }

    /**
     * @return the tanks of the network, sorted by position
     */
    public List<TankBlockEntity> tanks() {
        return this.blockEntities(ApparatusRole.TANK, TankBlockEntity.class);
    }

    /**
     * @return the pumps of the network, sorted by position
     */
    public List<PumpBlockEntity> pumps() {
        return this.blockEntities(ApparatusRole.PUMP, PumpBlockEntity.class);
    }

    /**
     * @return the grinders of the network, sorted by position
     */
    public List<GrinderBlockEntity> grinders() {
        return this.blockEntities(ApparatusRole.GRINDER, GrinderBlockEntity.class);
    }

    /**
     * @return the first grinder (by position) that has something to grind, or null. Only this grinder works and demands
     * motion, so parallel grinders share the work instead of each demanding motion.
     */
    public @Nullable GrinderBlockEntity firstGrinderWithWork() {
        for (GrinderBlockEntity grinder : this.grinders()) {
            if (grinder.hasWork()) {
                return grinder;
            }
        }
        return null;
    }

    /**
     * @return true if some tank can take water: a water tank or an empty tank with room left
     */
    public boolean hasWaterRoom() {
        for (TankBlockEntity tank : this.tanks()) {
            if ((tank.tank.isEmpty() || tank.tank.getFluid().is(Tags.Fluids.WATER)) && tank.tank.getSpace() > 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * Fills water into the network tanks: tanks that already hold water first, then empty tanks.
     *
     * @return the amount inserted in mB, at most {@code amount}
     */
    public int fillWater(int amount) {
        int remaining = amount;
        for (boolean pass : new boolean[]{true, false}) {
            for (TankBlockEntity tankEntity : this.tanks()) {
                if (remaining <= 0) {
                    return amount - remaining;
                }
                boolean holdsWater = tankEntity.tank.getFluid().is(Tags.Fluids.WATER);
                if (holdsWater != pass || (!holdsWater && !tankEntity.tank.isEmpty())) {
                    continue;
                }
                remaining -= tankEntity.tank.fill(new FluidStack(Fluids.WATER, remaining), false);
            }
        }
        return amount - remaining;
    }

    /**
     * @return the steam that can be drawn from boilers and steam tanks, in mB
     */
    public int availableSteam() {
        int total = 0;
        for (BoilerBlockEntity boiler : this.boilers()) {
            total += boiler.getSteamAmount();
        }
        for (TankBlockEntity tank : this.tanks()) {
            if (tank.tank.getFluid().is(FluidTagRegistry.STEAM)) {
                total += tank.tank.getFluidAmount();
            }
        }
        return total;
    }

    /**
     * Draws steam from boilers first, then from steam tanks.
     *
     * @return the amount drawn in mB, at most {@code amount}
     */
    public int drainSteam(int amount) {
        int remaining = amount;
        for (BoilerBlockEntity boiler : this.boilers()) {
            remaining -= boiler.drainSteam(remaining);
        }
        for (TankBlockEntity tankEntity : this.tanks()) {
            if (remaining <= 0) {
                break;
            }
            if (tankEntity.tank.getFluid().is(FluidTagRegistry.STEAM)) {
                remaining -= tankEntity.tank.drain(remaining, false).getAmount();
            }
        }
        return amount - remaining;
    }

    /**
     * @return the water that can be drawn from boilers and water tanks, in mB
     */
    public int availableWater() {
        return this.available(fluid -> fluid.is(Tags.Fluids.WATER));
    }

    /**
     * Draws water from boilers first, then from water tanks.
     *
     * @return the amount drawn in mB, at most {@code amount}
     */
    public int drainWater(int amount) {
        int remaining = amount;
        for (BoilerBlockEntity boiler : this.boilers()) {
            remaining -= boiler.drainWater(remaining);
        }
        for (TankBlockEntity tankEntity : this.tanks()) {
            if (remaining <= 0) {
                break;
            }
            if (tankEntity.tank.getFluid().is(Tags.Fluids.WATER)) {
                remaining -= tankEntity.tank.drain(remaining, false).getAmount();
            }
        }
        return amount - remaining;
    }

    private int available(Predicate<FluidStack> filter) {
        int total = 0;
        for (BoilerBlockEntity boiler : this.boilers()) {
            total += boiler.getWaterAmount();
        }
        for (TankBlockEntity tank : this.tanks()) {
            if (filter.test(tank.tank.getFluid())) {
                total += tank.tank.getFluidAmount();
            }
        }
        return total;
    }

    private <T> List<T> blockEntities(ApparatusRole role, Class<T> type) {
        List<BlockPos> positions = new ArrayList<>(this.network.getPartsWithRole(role));
        positions.sort(Comparator.naturalOrder());
        List<T> result = new ArrayList<>(positions.size());
        for (BlockPos pos : positions) {
            BlockEntity blockEntity = this.level.getBlockEntity(pos);
            if (type.isInstance(blockEntity)) {
                result.add(type.cast(blockEntity));
            }
        }
        return result;
    }
}
