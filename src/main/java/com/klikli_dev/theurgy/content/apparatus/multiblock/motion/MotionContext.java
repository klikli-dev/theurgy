// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.motion;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.bellows.BellowsBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.boiler.BoilerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeMotorBlockEntity;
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
     * @return the bellows of the network, sorted by position
     */
    public List<BellowsBlockEntity> bellows() {
        return this.blockEntities(ApparatusRole.BELLOWS, BellowsBlockEntity.class);
    }

    /**
     * @return the centrifuge motors of the network, sorted by position
     */
    public List<CentrifugeMotorBlockEntity> centrifugeMotors() {
        return this.blockEntities(ApparatusRole.CENTRIFUGE_MOTOR, CentrifugeMotorBlockEntity.class);
    }

    /**
     * @return the first connected grinder (by position) that has something to grind, or null. Only this grinder works and
     * demands motion, so parallel grinders share the work instead of each demanding motion. Unconnected grinders never
     * take the place of a connected one.
     */
    public @Nullable GrinderBlockEntity firstGrinderWithWork() {
        return MotionWork.firstConnectedWithWork(this.level, this.grinders(), GrinderBlockEntity::hasWork);
    }

    /**
     * @return the total free capacity (mB) across all tanks that are empty or already hold {@code fluid}
     */
    public int fluidRoom(FluidStack fluid) {
        if (fluid.isEmpty()) {
            return 0;
        }
        int room = 0;
        for (TankBlockEntity tank : this.tanks()) {
            if (tank.tank.isEmpty() || FluidStack.isSameFluidSameComponents(tank.tank.getFluid(), fluid)) {
                room += tank.tank.getSpace();
            }
        }
        return room;
    }

    /**
     * @return true if some tank can take water: a water tank or an empty tank with room left
     */
    public boolean hasWaterRoom() {
        return this.fluidRoom(new FluidStack(Fluids.WATER, 1)) > 0;
    }

    /**
     * Fills {@code stack} evenly across all compatible network tanks (empty or holding the same fluid) by equalizing
     * their levels.
     *
     * @return the total amount inserted in mB, at most {@code stack.getAmount()}
     */
    public int fillFluidEvenly(FluidStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        int remaining = stack.getAmount();
        List<TankBlockEntity> eligible = new ArrayList<>();
        for (TankBlockEntity tankEntity : this.tanks()) {
            if ((tankEntity.tank.isEmpty() || FluidStack.isSameFluidSameComponents(tankEntity.tank.getFluid(), stack))
                    && tankEntity.tank.getSpace() > 0) {
                eligible.add(tankEntity);
            }
        }

        while (remaining > 0 && !eligible.isEmpty()) {
            eligible.removeIf(t -> t.tank.getSpace() <= 0);
            if (eligible.isEmpty()) {
                break;
            }

            int minLevel = Integer.MAX_VALUE;
            for (TankBlockEntity t : eligible) {
                minLevel = Math.min(minLevel, t.tank.getFluidAmount());
            }

            int nextLevel = Integer.MAX_VALUE;
            List<TankBlockEntity> lowest = new ArrayList<>();
            for (TankBlockEntity t : eligible) {
                int amt = t.tank.getFluidAmount();
                if (amt == minLevel) {
                    lowest.add(t);
                } else if (amt > minLevel) {
                    nextLevel = Math.min(nextLevel, amt);
                }
            }

            int count = lowest.size();
            int maxStep = nextLevel == Integer.MAX_VALUE ? remaining : (nextLevel - minLevel) * count;
            int budget = Math.min(remaining, maxStep);
            int base = budget / count;
            int extra = budget % count;

            int insertedThisRound = 0;
            for (int i = 0; i < count; i++) {
                int want = base + (i < extra ? 1 : 0);
                if (want <= 0) {
                    continue;
                }
                TankBlockEntity target = lowest.get(i);
                int filled = target.tank.fill(stack.copyWithAmount(want), false);
                remaining -= filled;
                insertedThisRound += filled;
            }
            if (insertedThisRound == 0) {
                break;
            }
        }

        return stack.getAmount() - remaining;
    }

    /**
     * Fills water evenly into compatible network tanks.
     *
     * @return the amount inserted in mB, at most {@code amount}
     */
    public int fillWater(int amount) {
        return amount <= 0 ? 0 : this.fillFluidEvenly(new FluidStack(Fluids.WATER, amount));
    }

    /**
     * @return the steam that can be drawn from boilers and steam tanks, in mB
     */
    public int availableSteam() {
        int total = 0;
        for (BoilerBlockEntity boiler : this.boilers()) {
            if (!boiler.isWaterBath()) {
                total += boiler.getSteamAmount();
            }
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
            if (!boiler.isWaterBath()) {
                remaining -= boiler.drainSteam(remaining);
            }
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
