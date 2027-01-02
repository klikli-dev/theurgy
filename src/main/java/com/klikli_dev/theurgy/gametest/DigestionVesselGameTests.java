// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.boiler.BoilerBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.boiler.BoilerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.collector.CollectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.digestionvessel.DigestionConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.digestionvessel.DigestionJob;
import com.klikli_dev.theurgy.content.apparatus.multiblock.digestionvessel.DigestionVesselBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.digestionvessel.DigestionVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.HeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHudSnapshot;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionContext;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanSiphonBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanVesselBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.tank.TankBlockEntity;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.principle.SaltDomain;
import com.klikli_dev.theurgy.content.recipe.SaltDigestionRecipe;
import com.klikli_dev.theurgy.recipe.TheurgyRecipeManager;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.FluidRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;

import java.util.List;
import java.util.Optional;

/**
 * Game tests for the Digestion Vessel multiblock apparatus.
 */
public class DigestionVesselGameTests {

    private static final BlockPos HEATER_POS = new BlockPos(1, 1, 1);
    private static final BlockPos BOILER_POS = new BlockPos(1, 2, 1);
    private static final BlockPos VESSEL_POS = new BlockPos(1, 3, 1);
    private static final BlockPos PIPE_1 = new BlockPos(1, 2, 2);
    private static final BlockPos PIPE_2 = new BlockPos(2, 2, 2);
    private static final BlockPos PIPE_3 = new BlockPos(3, 2, 2);
    private static final BlockPos TANK_POS = new BlockPos(0, 2, 2);
    private static final BlockPos COLLECTOR_POS = new BlockPos(4, 2, 2);
    private static final BlockPos PELICAN_VESSEL_POS = new BlockPos(1, 2, 3);
    private static final BlockPos PELICAN_SIPHON_POS = new BlockPos(0, 2, 3);
    private static final BlockPos CRYSTALLIZER_POS = new BlockPos(2, 2, 1);

    private static final BlockPos TOWER2_HEATER_POS = new BlockPos(3, 1, 1);
    private static final BlockPos TOWER2_BOILER_POS = new BlockPos(3, 2, 1);
    private static final BlockPos TOWER2_VESSEL_POS = new BlockPos(3, 3, 1);

    private static void buildRig(GameTestHelper helper, boolean withCrystallizer, boolean withSecondTower) {
        helper.setBlock(PIPE_1, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(PIPE_2, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(PIPE_3, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(PIPE_1.above(), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(HEATER_POS, BlockRegistry.HEATER.get());
        helper.setBlock(BOILER_POS, BlockRegistry.BOILER.get().defaultBlockState().setValue(BoilerBlock.FACING, Direction.NORTH));
        helper.setBlock(VESSEL_POS, BlockRegistry.DIGESTION_VESSEL.get().defaultBlockState().setValue(DigestionVesselBlock.FACING, Direction.NORTH));
        helper.setBlock(TANK_POS, BlockRegistry.TANK.get());
        helper.setBlock(COLLECTOR_POS, BlockRegistry.COLLECTOR.get());
        helper.setBlock(PELICAN_VESSEL_POS, BlockRegistry.PELICAN_VESSEL.get().defaultBlockState().setValue(PelicanVesselBlock.FACING, Direction.SOUTH));
        helper.setBlock(PELICAN_SIPHON_POS, BlockRegistry.PELICAN_SIPHON.get().defaultBlockState().setValue(PelicanSiphonBlock.FACING, Direction.SOUTH));
        if (withCrystallizer) {
            helper.setBlock(CRYSTALLIZER_POS, BlockRegistry.CRYSTALLIZER.get());
        }
        if (withSecondTower) {
            helper.setBlock(PIPE_3.above(), BlockRegistry.BRASS_PIPE.get());
            helper.setBlock(TOWER2_HEATER_POS, BlockRegistry.HEATER.get());
            helper.setBlock(TOWER2_BOILER_POS, BlockRegistry.BOILER.get().defaultBlockState().setValue(BoilerBlock.FACING, Direction.NORTH));
            helper.setBlock(TOWER2_VESSEL_POS, BlockRegistry.DIGESTION_VESSEL.get().defaultBlockState().setValue(DigestionVesselBlock.FACING, Direction.NORTH));
        }
    }

    private static void fillWater(GameTestHelper helper, int mb) {
        helper.getBlockEntity(TANK_POS, TankBlockEntity.class).tank.setFluid(new FluidStack(Fluids.WATER, mb));
    }

    private static void fuel(GameTestHelper helper, BlockPos pos, int count) {
        helper.getBlockEntity(pos, HeaterBlockEntity.class).fuel.set(0, ItemResource.of(new ItemStack(Items.COAL, count)), count);
    }

    private static void setInput(GameTestHelper helper, SaltDomain domain, int count) {
        ItemStack stack = new ItemStack(PrincipleLookup.itemFor(domain), count);
        helper.getBlockEntity(VESSEL_POS, DigestionVesselBlockEntity.class).input.set(0, ItemResource.of(stack), count);
    }

    private static void tickRig(GameTestHelper helper, int ticks) {
        for (int i = 0; i < ticks; i++) {
            helper.getBlockEntity(VESSEL_POS, DigestionVesselBlockEntity.class).tickServer();
            if (helper.getLevel().getBlockEntity(TOWER2_VESSEL_POS) instanceof DigestionVesselBlockEntity tower2) {
                tower2.tickServer();
            }
        }
    }

    private static int collectedCount(GameTestHelper helper, SaltDomain domain) {
        CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
        int total = 0;
        var item = PrincipleLookup.itemFor(domain);
        for (int i = 0; i < collector.output.size(); i++) {
            ItemStack s = ItemUtil.getStack(collector.output, i);
            if (s.is(item)) {
                total += s.getCount();
            }
        }
        return total;
    }

    private static String blockerKey(GameTestHelper helper) {
        DigestionVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, DigestionVesselBlockEntity.class);
        vessel.rescan();
        ApparatusNetwork scan = vessel.getLastScan();
        Optional<Component> blocker = vessel.getHudBlocker(scan, VESSEL_POS);
        return blocker.map(Component::getString).orElse("");
    }

    /** 1. All 16 directed salt_digestion recipes exist with exact ratios, times, and crystallizer flags. */
    public static void allSixteenRatios(GameTestHelper helper) {
        var recipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SALT_DIGESTION.get(), helper.getLevel());
        helper.assertTrue(recipes.size() == 16, "Expected 16 salt_digestion recipes, found " + recipes.size());

        int verified = 0;
        for (SaltDomain from : SaltDomain.values()) {
            for (SaltDomain to : SaltDomain.values()) {
                if (!DigestionConstants.isOneHop(from, to)) {
                    continue;
                }
                RecipeHolder<SaltDigestionRecipe> match = null;
                for (RecipeHolder<SaltDigestionRecipe> holder : recipes) {
                    SaltDigestionRecipe r = holder.value();
                    if (r.inputDomain().orElse(null) == from && r.outputDomain().orElse(null) == to) {
                        match = holder;
                        break;
                    }
                }
                helper.assertTrue(match != null, "Missing salt_digestion recipe " + from + " -> " + to);
                SaltDigestionRecipe r = match.value();
                int expectedIn = DigestionConstants.inputCountFor(from, to);
                int expectedOut = DigestionConstants.outputCountFor(from, to);
                int expectedTime = DigestionConstants.baseTimeFor(from, to);
                boolean expectedCryst = DigestionConstants.requiresCrystallizer(from, to);

                helper.assertTrue(r.getIngredientCount() == expectedIn,
                        from + " -> " + to + " input count: expected " + expectedIn + ", got " + r.getIngredientCount());
                helper.assertTrue(r.getResultItem(helper.getLevel().registryAccess()).getCount() == expectedOut,
                        from + " -> " + to + " output count: expected " + expectedOut);
                helper.assertTrue(r.getTime() == expectedTime,
                        from + " -> " + to + " time: expected " + expectedTime + ", got " + r.getTime());
                helper.assertTrue(r.requiresCrystallizer() == expectedCryst,
                        from + " -> " + to + " requiresCrystallizer mismatch");
                verified++;
            }
        }
        helper.assertTrue(verified == 16, "Verified count mismatch: " + verified);
        helper.succeed();
    }

    /** 2. Multi-hop targets are refused and leave input untouched. */
    public static void multiHopRefused(GameTestHelper helper) {
        buildRig(helper, true, false);
        fillWater(helper, 1000);
        fuel(helper, HEATER_POS, 4);
        DigestionVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, DigestionVesselBlockEntity.class);
        vessel.setTargetDomain(SaltDomain.AETHERIC);
        setInput(helper, SaltDomain.VEGETAL, 8);
        tickRig(helper, 5);

        helper.assertTrue(vessel.getDigestionJob() == null, "Multi-hop conversion must not start");
        helper.assertTrue(ItemUtil.getStack(vessel.input, 0).getCount() == 8, "Input must not be consumed on multi-hop");
        helper.assertTrue(blockerKey(helper).contains("one hop max"), "Expected multi-hop blocker, got: " + blockerKey(helper));
        helper.succeed();
    }

    /** 3. With no target selected, nothing starts. */
    public static void noTargetBlocks(GameTestHelper helper) {
        buildRig(helper, true, false);
        fillWater(helper, 1000);
        fuel(helper, HEATER_POS, 4);
        DigestionVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, DigestionVesselBlockEntity.class);
        setInput(helper, SaltDomain.VEGETAL, 4);
        tickRig(helper, 5);

        helper.assertTrue(vessel.getDigestionJob() == null, "Must not start without a target domain");
        helper.assertTrue(ItemUtil.getStack(vessel.input, 0).getCount() == 4, "Input must not be consumed without target");
        helper.assertTrue(blockerKey(helper).contains("No target salt"), "Expected no-target blocker, got: " + blockerKey(helper));
        helper.succeed();
    }

    /** 4. Cold heater leaves input and water untouched. */
    public static void coldDoesNotStart(GameTestHelper helper) {
        buildRig(helper, true, false);
        fillWater(helper, 1000);
        DigestionVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, DigestionVesselBlockEntity.class);
        vessel.setTargetDomain(SaltDomain.STRATA);
        setInput(helper, SaltDomain.VEGETAL, 4);
        tickRig(helper, 10);

        helper.assertTrue(vessel.getDigestionJob() == null, "Cold vessel must not start a job");
        helper.assertTrue(ItemUtil.getStack(vessel.input, 0).getCount() == 4, "Cold vessel must not consume input");
        helper.assertTrue(helper.getBlockEntity(TANK_POS, TankBlockEntity.class).tank.getFluidAmount() == 1000,
                "Cold vessel must not consume water");
        helper.assertTrue(blockerKey(helper).contains("no heat"), "Expected no-heat blocker, got: " + blockerKey(helper));
        helper.succeed();
    }

    /** 5. Dry water bath leaves input untouched. */
    public static void dryDoesNotStart(GameTestHelper helper) {
        buildRig(helper, true, false);
        fuel(helper, HEATER_POS, 4);
        DigestionVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, DigestionVesselBlockEntity.class);
        vessel.setTargetDomain(SaltDomain.STRATA);
        setInput(helper, SaltDomain.VEGETAL, 4);
        tickRig(helper, 10);

        helper.assertTrue(vessel.getDigestionJob() == null, "Dry vessel must not start a job");
        helper.assertTrue(ItemUtil.getStack(vessel.input, 0).getCount() == 4, "Dry vessel must not consume input");
        helper.assertTrue(blockerKey(helper).contains("no water"), "Expected no-water blocker, got: " + blockerKey(helper));
        helper.succeed();
    }

    /** 6. Missing crystallizer blocks tier 3-4 conversions, while tier 1-2 works without one. */
    public static void missingCrystallizerBlocksTier34(GameTestHelper helper) {
        buildRig(helper, false, false);
        fillWater(helper, 1000);
        fuel(helper, HEATER_POS, 8);
        DigestionVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, DigestionVesselBlockEntity.class);

        // Tier 2 -> 3 blocked without crystallizer
        vessel.setTargetDomain(SaltDomain.METALLIC);
        setInput(helper, SaltDomain.STRATA, 4);
        tickRig(helper, 5);
        helper.assertTrue(vessel.getDigestionJob() == null, "Tier 2->3 must not start without crystallizer");
        helper.assertTrue(blockerKey(helper).contains("Crystallizer"), "Expected crystallizer blocker, got: " + blockerKey(helper));

        // Tier 1 -> 2 runs without crystallizer
        vessel.setTargetDomain(SaltDomain.STRATA);
        setInput(helper, SaltDomain.VEGETAL, 4);
        tickRig(helper, 5);
        helper.assertTrue(vessel.getDigestionJob() != null, "Tier 1->2 should start without crystallizer");
        helper.succeed();
    }

    /** 7. Full collector blocks job start and preserves input. */
    public static void fullCollectorBlocksStart(GameTestHelper helper) {
        buildRig(helper, true, false);
        fillWater(helper, 1000);
        fuel(helper, HEATER_POS, 4);
        CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
        for (int i = 0; i < collector.output.size(); i++) {
            collector.output.set(i, ItemResource.of(new ItemStack(Items.COBBLESTONE, 64)), 64);
        }
        DigestionVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, DigestionVesselBlockEntity.class);
        vessel.setTargetDomain(SaltDomain.STRATA);
        setInput(helper, SaltDomain.VEGETAL, 4);
        tickRig(helper, 5);

        helper.assertTrue(vessel.getDigestionJob() == null, "Must not start when collector is full");
        helper.assertTrue(ItemUtil.getStack(vessel.input, 0).getCount() == 4, "Must not consume input when collector is full");
        helper.assertTrue(blockerKey(helper).contains("full"), "Expected collector-full blocker, got: " + blockerKey(helper));
        helper.succeed();
    }

    /** 8. Losing heat mid-job pauses and keeps progress; restoring heat finishes the job. */
    public static void pauseAndResumeOnHeatLoss(GameTestHelper helper) {
        buildRig(helper, false, false);
        fillWater(helper, 1000);
        fuel(helper, HEATER_POS, 4);
        DigestionVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, DigestionVesselBlockEntity.class);
        vessel.setTargetDomain(SaltDomain.ANIMUS);
        setInput(helper, SaltDomain.VEGETAL, 2);

        tickRig(helper, 25);
        DigestionJob job = vessel.getDigestionJob();
        helper.assertTrue(job != null && job.progress > 0, "Job should be progressing after 25 ticks");
        double progressBeforePause = job.progress;

        // Kill heat completely
        HeaterBlockEntity heater = helper.getBlockEntity(HEATER_POS, HeaterBlockEntity.class);
        heater.fuel.set(0, ItemResource.EMPTY, 0);
        CompoundTag emptyBurn = heater.saveWithoutMetadata(helper.getLevel().registryAccess());
        emptyBurn.putDouble("remainingBurn", 0);
        heater.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), emptyBurn));

        tickRig(helper, 20);
        helper.assertTrue(vessel.getDigestionJob() != null, "Paused job must be kept");
        helper.assertTrue(Math.abs(vessel.getDigestionJob().progress - progressBeforePause) < 1e-6,
                "Paused job must not advance without heat");

        // Restore heat and finish
        fuel(helper, HEATER_POS, 4);
        tickRig(helper, 250);
        helper.assertTrue(collectedCount(helper, SaltDomain.ANIMUS) == 1,
                "Resumed lateral job should produce 1 animus salt, got " + collectedCount(helper, SaltDomain.ANIMUS));
        helper.succeed();
    }

    /** 9. Breaking a vessel drops both waiting input and in-flight ingredients without loss or duplication. */
    public static void breakDropsContents(GameTestHelper helper) {
        buildRig(helper, false, false);
        fillWater(helper, 1000);
        fuel(helper, HEATER_POS, 4);
        DigestionVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, DigestionVesselBlockEntity.class);
        vessel.setTargetDomain(SaltDomain.STRATA);
        setInput(helper, SaltDomain.VEGETAL, 6);

        tickRig(helper, 5);
        helper.assertTrue(vessel.getDigestionJob() != null, "Job should have started consuming 4 vegetal salt");
        helper.assertTrue(ItemUtil.getStack(vessel.input, 0).getCount() == 2, "2 vegetal salt should remain in input");

        // Break the vessel block
        helper.setBlock(VESSEL_POS, Blocks.AIR.defaultBlockState());
        BlockPos absPos = helper.absolutePos(VESSEL_POS);
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(absPos).inflate(2.0));
        int droppedVegetal = 0;
        for (ItemEntity entity : drops) {
            if (entity.getItem().is(PrincipleLookup.itemFor(SaltDomain.VEGETAL))) {
                droppedVegetal += entity.getItem().getCount();
            }
        }
        helper.assertTrue(droppedVegetal == 6, "Expected exactly 6 vegetal salt dropped (2 input + 4 in-flight), got " + droppedVegetal);
        helper.succeed();
    }

    /** 10. Save/load mid-job preserves target, input, stage, and progress. */
    public static void saveLoadMidJob(GameTestHelper helper) {
        buildRig(helper, true, false);
        fillWater(helper, 1000);
        fuel(helper, HEATER_POS, 4);
        DigestionVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, DigestionVesselBlockEntity.class);
        vessel.setTargetDomain(SaltDomain.STRATA);
        setInput(helper, SaltDomain.VEGETAL, 8);

        tickRig(helper, 30);
        helper.assertTrue(vessel.getDigestionJob() != null, "Job should be active before save");
        double savedProgress = vessel.getDigestionJob().progress;

        CompoundTag saved = vessel.saveWithoutMetadata(helper.getLevel().registryAccess());
        DigestionVesselBlockEntity reloaded = new DigestionVesselBlockEntity(VESSEL_POS, vessel.getBlockState());
        reloaded.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));

        helper.assertTrue(reloaded.getTargetDomain() == SaltDomain.STRATA, "Target domain must survive save/load");
        helper.assertTrue(ItemUtil.getStack(reloaded.input, 0).getCount() == 4, "Remaining input must survive save/load");
        helper.assertTrue(reloaded.getDigestionJob() != null, "In-flight job must survive save/load");
        helper.assertTrue(Math.abs(reloaded.getDigestionJob().progress - savedProgress) < 1e-6,
                "Job progress must survive save/load");
        helper.succeed();
    }

    /** 11. Two heater+boiler+vessel towers run in parallel in the same network. */
    public static void parallelTowers(GameTestHelper helper) {
        buildRig(helper, false, true);
        fillWater(helper, 2000);
        fuel(helper, HEATER_POS, 4);
        fuel(helper, TOWER2_HEATER_POS, 4);
        DigestionVesselBlockEntity master = helper.getBlockEntity(VESSEL_POS, DigestionVesselBlockEntity.class);
        DigestionVesselBlockEntity tower2 = helper.getBlockEntity(TOWER2_VESSEL_POS, DigestionVesselBlockEntity.class);
        master.setTargetDomain(SaltDomain.STRATA);
        setInput(helper, SaltDomain.VEGETAL, 8);

        tickRig(helper, 5);
        helper.assertTrue(master.getDigestionJob() != null, "Master tower should start a job");
        helper.assertTrue(tower2.getDigestionJob() != null, "Second tower should start a parallel job");
        helper.assertTrue(ItemUtil.getStack(master.input, 0).isEmpty(), "All 8 input salts should be claimed across 2 towers");
        helper.succeed();
    }

    /** 12. Boilers under digestion vessels act as water baths and are skipped by steam engines; standalone boilers remain unchanged. */
    public static void boilerElsewhereUnchanged(GameTestHelper helper) {
        buildRig(helper, false, false);
        fillWater(helper, 1000);
        fuel(helper, HEATER_POS, 4);

        BoilerBlockEntity bathBoiler = helper.getBlockEntity(BOILER_POS, BoilerBlockEntity.class);
        helper.assertTrue(bathBoiler.isWaterBath(), "Boiler under digestion vessel must be a water bath");
        // Put steam directly into the bath boiler buffer to verify MotionContext still skips it
        bathBoiler.tanks.set(BoilerBlockEntity.STEAM_SLOT, FluidResource.of(new FluidStack(FluidRegistry.STEAM.get(), 1)), 500);
        DigestionVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, DigestionVesselBlockEntity.class);
        vessel.rescan();
        MotionContext bathContext = new MotionContext(helper.getLevel(), vessel.getLastScan());
        helper.assertTrue(bathContext.availableSteam() == 0, "Water-bath boiler must not expose steam to MotionContext");
        helper.assertTrue(bathContext.drainSteam(100) == 0, "Water-bath boiler must not let MotionContext drain steam");

        // Standalone boiler at (0, 2, 0) on its own heater at (0, 1, 0)
        BlockPos freeHeater = new BlockPos(0, 1, 0);
        BlockPos freeBoilerPos = new BlockPos(0, 2, 0);
        helper.setBlock(freeHeater, BlockRegistry.HEATER.get());
        helper.setBlock(freeBoilerPos, BlockRegistry.BOILER.get());
        fuel(helper, freeHeater, 4);
        BoilerBlockEntity freeBoiler = helper.getBlockEntity(freeBoilerPos, BoilerBlockEntity.class);
        helper.assertTrue(!freeBoiler.isWaterBath(), "Standalone boiler must NOT be a water bath");
        freeBoiler.tanks.set(BoilerBlockEntity.WATER_SLOT, FluidResource.of(new FluidStack(Fluids.WATER, 1)), 500);
        freeBoiler.serverTick();
        helper.assertTrue(freeBoiler.getSteamAmount() > 0, "Standalone boiler must still produce steam normally");
        helper.succeed();
    }

    /** 13. Adding an unconfigured tower at a lower BlockPos keeps the existing target; deliberate clear still clears all. */
    public static void lowerTowerKeepsTargetAndClear(GameTestHelper helper) {
        buildRig(helper, false, false);
        fillWater(helper, 1000);
        fuel(helper, HEATER_POS, 4);
        DigestionVesselBlockEntity original = helper.getBlockEntity(VESSEL_POS, DigestionVesselBlockEntity.class);
        original.rescan();
        original.setTargetDomainFromPlayer(SaltDomain.STRATA);

        // Place a brand-new unconfigured tower at a lower BlockPos (0, 3, 1) connected via pipe (0, 3, 2) -> (1, 3, 2).
        BlockPos lowerHeaterPos = new BlockPos(0, 1, 1);
        BlockPos lowerBoilerPos = new BlockPos(0, 2, 1);
        BlockPos lowerVesselPos = new BlockPos(0, 3, 1);
        helper.setBlock(new BlockPos(0, 3, 2), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(lowerHeaterPos, BlockRegistry.HEATER.get());
        helper.setBlock(lowerBoilerPos, BlockRegistry.BOILER.get().defaultBlockState().setValue(BoilerBlock.FACING, Direction.NORTH));
        helper.setBlock(lowerVesselPos, BlockRegistry.DIGESTION_VESSEL.get().defaultBlockState().setValue(DigestionVesselBlock.FACING, Direction.NORTH));

        DigestionVesselBlockEntity lower = helper.getBlockEntity(lowerVesselPos, DigestionVesselBlockEntity.class);
        lower.rescan();
        original.rescan();
        helper.assertTrue(lower.isMaster(), "Lower BlockPos tower should become master");
        helper.assertTrue(lower.getTargetDomain() == null, "New lower tower starts unconfigured");

        lower.tickServer();
        original.tickServer();
        helper.assertTrue(lower.getTargetDomain() == SaltDomain.STRATA,
                "Newly elected lower master must adopt previous target, got " + lower.getTargetDomain());
        helper.assertTrue(original.getTargetDomain() == SaltDomain.STRATA,
                "Original tower must keep its target");

        // Deliberate clear clears both towers and stays cleared across ticks
        lower.setTargetDomainFromPlayer(null);
        lower.tickServer();
        original.tickServer();
        helper.assertTrue(lower.getTargetDomain() == null && original.getTargetDomain() == null,
                "Deliberate clear must clear all towers and not be undone");
        helper.succeed();
    }

    /** 14. End-to-end lateral (2:1), down (1:3), up (4:1), and tier 3->4 (4:1 through crystallizer) real outputs. */
    public static void endToEndConversions(GameTestHelper helper) {
        buildRig(helper, true, false);
        fillWater(helper, 4000);
        fuel(helper, HEATER_POS, 16);
        DigestionVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, DigestionVesselBlockEntity.class);

        // Lateral: 2 VEGETAL -> 1 ANIMUS
        vessel.setTargetDomain(SaltDomain.ANIMUS);
        setInput(helper, SaltDomain.VEGETAL, 2);
        tickRig(helper, 260);
        helper.assertTrue(collectedCount(helper, SaltDomain.ANIMUS) == 1,
                "Lateral 2->1 failed: got " + collectedCount(helper, SaltDomain.ANIMUS));

        // Down: 1 STRATA -> 3 VEGETAL
        vessel.setTargetDomain(SaltDomain.VEGETAL);
        setInput(helper, SaltDomain.STRATA, 1);
        tickRig(helper, 260);
        helper.assertTrue(collectedCount(helper, SaltDomain.VEGETAL) == 3,
                "Down 1->3 failed: got " + collectedCount(helper, SaltDomain.VEGETAL));

        // Up: 4 VEGETAL -> 1 STRATA
        vessel.setTargetDomain(SaltDomain.STRATA);
        setInput(helper, SaltDomain.VEGETAL, 4);
        tickRig(helper, 460);
        helper.assertTrue(collectedCount(helper, SaltDomain.STRATA) == 1,
                "Up 4->1 failed: got " + collectedCount(helper, SaltDomain.STRATA));

        // Tier 3->4 through crystallizer: 4 METALLIC -> 1 AETHERIC
        vessel.setTargetDomain(SaltDomain.AETHERIC);
        setInput(helper, SaltDomain.METALLIC, 4);
        tickRig(helper, 460);
        helper.assertTrue(collectedCount(helper, SaltDomain.AETHERIC) == 1,
                "Tier 3->4 4->1 failed: got " + collectedCount(helper, SaltDomain.AETHERIC));
        helper.succeed();
    }

    /** 15. Tier 1->2 job with a crystallizer present never uses a crystallization stage and finishes even if crystallizer is removed. */
    public static void tier12SkipsCrystallizer(GameTestHelper helper) {
        buildRig(helper, true, false);
        fillWater(helper, 1000);
        fuel(helper, HEATER_POS, 4);
        DigestionVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, DigestionVesselBlockEntity.class);
        vessel.setTargetDomain(SaltDomain.STRATA);
        setInput(helper, SaltDomain.VEGETAL, 4);

        tickRig(helper, 5);
        DigestionJob job = vessel.getDigestionJob();
        helper.assertTrue(job != null, "Tier 1->2 job should start");
        helper.assertTrue(job.crystallizationTicks == 0,
                "Tier 1->2 job must not add crystallization stage even when crystallizer is present");

        // Remove crystallizer mid-job
        helper.setBlock(CRYSTALLIZER_POS, Blocks.AIR.defaultBlockState());
        vessel.rescan();
        tickRig(helper, 460);
        helper.assertTrue(collectedCount(helper, SaltDomain.STRATA) == 1,
                "Tier 1->2 job must complete after crystallizer is removed");
        helper.succeed();
    }

    /** 16. Breaking vessel mid-circulation drops exact ingredients and deactivates the pelican. */
    public static void breakVesselDuringCirculation(GameTestHelper helper) {
        buildRig(helper, false, false);
        fillWater(helper, 1000);
        fuel(helper, HEATER_POS, 4);
        DigestionVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, DigestionVesselBlockEntity.class);
        vessel.setTargetDomain(SaltDomain.ANIMUS);
        setInput(helper, SaltDomain.VEGETAL, 2);

        // Advance until the job moves into pelican circulation
        for (int i = 0; i < 200 && vessel.getCirculationJobs().isEmpty(); i++) {
            vessel.tickServer();
        }
        helper.assertTrue(!vessel.getCirculationJobs().isEmpty(), "Job should be in pelican circulation");
        helper.assertTrue(helper.getBlockState(PELICAN_VESSEL_POS).getValue(PelicanVesselBlock.ACTIVE),
                "Pelican should be active during circulation");

        helper.setBlock(VESSEL_POS, Blocks.AIR.defaultBlockState());
        helper.assertTrue(!helper.getBlockState(PELICAN_VESSEL_POS).getValue(PelicanVesselBlock.ACTIVE),
                "Pelican must be deactivated when vessel breaks mid-circulation");

        BlockPos absPos = helper.absolutePos(VESSEL_POS);
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(absPos).inflate(2.0));
        int dropped = 0;
        for (ItemEntity entity : drops) {
            if (entity.getItem().is(PrincipleLookup.itemFor(SaltDomain.VEGETAL))) {
                dropped += entity.getItem().getCount();
            }
        }
        helper.assertTrue(dropped == 2, "Expected 2 vegetal salt dropped on break mid-circulation, got " + dropped);
        helper.succeed();
    }

    /** 17. Breaking a pelican mid-circulation drops the exact in-flight ingredients with no loss or duplication. */
    public static void breakPelicanDuringCirculation(GameTestHelper helper) {
        buildRig(helper, false, false);
        fillWater(helper, 1000);
        fuel(helper, HEATER_POS, 4);
        DigestionVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, DigestionVesselBlockEntity.class);
        vessel.setTargetDomain(SaltDomain.ANIMUS);
        setInput(helper, SaltDomain.VEGETAL, 2);

        for (int i = 0; i < 200 && vessel.getCirculationJobs().isEmpty(); i++) {
            vessel.tickServer();
        }
        helper.assertTrue(!vessel.getCirculationJobs().isEmpty(), "Job should be in pelican circulation");

        helper.setBlock(PELICAN_VESSEL_POS, Blocks.AIR.defaultBlockState());
        vessel.rescan();
        vessel.tickServer();
        helper.assertTrue(vessel.getCirculationJobs().isEmpty(), "Orphaned circulation job must be reconciled");

        BlockPos absPos = helper.absolutePos(VESSEL_POS);
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(absPos).inflate(2.0));
        int dropped = 0;
        for (ItemEntity entity : drops) {
            if (entity.getItem().is(PrincipleLookup.itemFor(SaltDomain.VEGETAL))) {
                dropped += entity.getItem().getCount();
            }
        }
        helper.assertTrue(dropped == 2, "Expected 2 vegetal salt dropped on pelican break, got " + dropped);
        helper.succeed();
    }

    /** 18. Save/load during circulation and during crystallization preserves all in-flight jobs cleanly. */
    public static void saveLoadCircAndCryst(GameTestHelper helper) {
        buildRig(helper, true, false);
        fillWater(helper, 1000);
        fuel(helper, HEATER_POS, 8);
        DigestionVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, DigestionVesselBlockEntity.class);
        vessel.setTargetDomain(SaltDomain.AETHERIC);
        setInput(helper, SaltDomain.METALLIC, 4);

        // Wait for circulation
        for (int i = 0; i < 300 && vessel.getCirculationJobs().isEmpty(); i++) {
            vessel.tickServer();
        }
        helper.assertTrue(!vessel.getCirculationJobs().isEmpty(), "Job should reach circulation");
        CompoundTag circSaved = vessel.saveWithoutMetadata(helper.getLevel().registryAccess());
        DigestionVesselBlockEntity reloadedCirc = new DigestionVesselBlockEntity(VESSEL_POS, vessel.getBlockState());
        reloadedCirc.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), circSaved));
        helper.assertTrue(reloadedCirc.getCirculationJobs().size() == 1, "Circulation job must survive save/load");

        // Wait for crystallization
        for (int i = 0; i < 200 && vessel.getCrystallizationJobs().isEmpty(); i++) {
            vessel.tickServer();
        }
        helper.assertTrue(!vessel.getCrystallizationJobs().isEmpty(), "Job should reach crystallization");
        CompoundTag crystSaved = vessel.saveWithoutMetadata(helper.getLevel().registryAccess());
        DigestionVesselBlockEntity reloadedCryst = new DigestionVesselBlockEntity(VESSEL_POS, vessel.getBlockState());
        reloadedCryst.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), crystSaved));
        helper.assertTrue(reloadedCryst.getCrystallizationJobs().size() == 1, "Crystallization job must survive save/load");
        helper.succeed();
    }

    /** 19. Two finished jobs with collector room for only one: first deposits, second waits and reports collector full. */
    public static void twoFinishedJobsCollectorBackpressure(GameTestHelper helper) {
        buildRig(helper, true, false);
        fillWater(helper, 1000);
        fuel(helper, HEATER_POS, 4);
        CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
        // Fill all slots except leaving space for exactly 1 AETHERIC salt
        for (int i = 0; i < collector.output.size(); i++) {
            collector.output.set(i, ItemResource.of(new ItemStack(Items.COBBLESTONE, 64)), 64);
        }
        collector.output.set(0, ItemResource.of(new ItemStack(PrincipleLookup.itemFor(SaltDomain.AETHERIC), 63)), 63);

        DigestionVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, DigestionVesselBlockEntity.class);
        DigestionJob j1 = DigestionJob.create(new ItemStack(PrincipleLookup.itemFor(SaltDomain.METALLIC), 4),
                new ItemStack(PrincipleLookup.itemFor(SaltDomain.AETHERIC), 1), SaltDomain.METALLIC, SaltDomain.AETHERIC, 400);
        j1.stage = DigestionJob.Stage.DONE;
        DigestionJob j2 = DigestionJob.create(new ItemStack(PrincipleLookup.itemFor(SaltDomain.METALLIC), 4),
                new ItemStack(PrincipleLookup.itemFor(SaltDomain.AETHERIC), 1), SaltDomain.METALLIC, SaltDomain.AETHERIC, 400);
        j2.stage = DigestionJob.Stage.DONE;
        vessel.getCrystallizationJobs().add(j1);
        vessel.getCrystallizationJobs().add(j2);

        vessel.rescan();
        vessel.tickServer();
        helper.assertTrue(collectedCount(helper, SaltDomain.AETHERIC) == 64, "First finished job should fill the remaining slot");
        helper.assertTrue(vessel.getCrystallizationJobs().size() == 1, "Second finished job must stay queued with no loss");
        helper.assertTrue(blockerKey(helper).contains("full"), "Blocker must report collector full for stuck finished job, got: " + blockerKey(helper));
        helper.succeed();
    }

    /** 20. Non-master ACTIVE state and boiler waterBathActive must not flip every tick while driven by a valid master. */
    public static void nonMasterActiveStable(GameTestHelper helper) {
        buildRig(helper, false, true);
        fillWater(helper, 2000);
        fuel(helper, HEATER_POS, 4);
        fuel(helper, TOWER2_HEATER_POS, 4);
        DigestionVesselBlockEntity t1 = helper.getBlockEntity(VESSEL_POS, DigestionVesselBlockEntity.class);
        DigestionVesselBlockEntity t2 = helper.getBlockEntity(TOWER2_VESSEL_POS, DigestionVesselBlockEntity.class);
        BoilerBlockEntity b2 = helper.getBlockEntity(TOWER2_BOILER_POS, BoilerBlockEntity.class);
        t1.setTargetDomainFromPlayer(SaltDomain.ANIMUS);
        setInput(helper, SaltDomain.VEGETAL, 4);
        t1.rescan();
        t2.rescan();
        // Run until both towers are actively digesting.
        for (int i = 0; i < 5; i++) {
            t1.tickServer();
            t2.tickServer();
        }
        helper.assertTrue(t2.getBlockState().getValue(DigestionVesselBlock.ACTIVE), "Non-master digestion vessel should be active");
        helper.assertTrue(b2.getBlockState().getValue(BoilerBlock.ACTIVE), "Non-master boiler water bath should be active");

        int vesselFlips = 0;
        int boilerFlips = 0;
        boolean prevV = t2.getBlockState().getValue(DigestionVesselBlock.ACTIVE);
        boolean prevB = b2.getBlockState().getValue(BoilerBlock.ACTIVE);
        for (int i = 0; i < 10; i++) {
            t2.tickServer();
            boolean vAfterT2 = t2.getBlockState().getValue(DigestionVesselBlock.ACTIVE);
            boolean bAfterT2 = b2.getBlockState().getValue(BoilerBlock.ACTIVE);
            if (vAfterT2 != prevV) {
                vesselFlips++;
                prevV = vAfterT2;
            }
            if (bAfterT2 != prevB) {
                boilerFlips++;
                prevB = bAfterT2;
            }
            t1.tickServer();
            boolean vAfterT1 = t2.getBlockState().getValue(DigestionVesselBlock.ACTIVE);
            boolean bAfterT1 = b2.getBlockState().getValue(BoilerBlock.ACTIVE);
            if (vAfterT1 != prevV) {
                vesselFlips++;
                prevV = vAfterT1;
            }
            if (bAfterT1 != prevB) {
                boilerFlips++;
                prevB = bAfterT1;
            }
        }
        helper.assertTrue(vesselFlips == 0, "Expected 0 ACTIVE flips on running non-master digestion vessel, got " + vesselFlips);
        helper.assertTrue(boilerFlips == 0, "Expected 0 waterBathActive flips on non-master boiler, got " + boilerFlips);
        helper.succeed();
    }

    /** 21. Disconnecting a non-master digestion vessel deactivates both it and its boiler water bath. */
    public static void disconnectedNonMasterGoesInactive(GameTestHelper helper) {
        buildRig(helper, false, true);
        fillWater(helper, 2000);
        fuel(helper, HEATER_POS, 4);
        fuel(helper, TOWER2_HEATER_POS, 4);
        DigestionVesselBlockEntity t1 = helper.getBlockEntity(VESSEL_POS, DigestionVesselBlockEntity.class);
        DigestionVesselBlockEntity t2 = helper.getBlockEntity(TOWER2_VESSEL_POS, DigestionVesselBlockEntity.class);
        BoilerBlockEntity b2 = helper.getBlockEntity(TOWER2_BOILER_POS, BoilerBlockEntity.class);
        t1.setTargetDomainFromPlayer(SaltDomain.ANIMUS);
        setInput(helper, SaltDomain.VEGETAL, 4);
        t1.rescan();
        t2.rescan();
        for (int i = 0; i < 5; i++) {
            t1.tickServer();
            t2.tickServer();
        }
        helper.assertTrue(t2.getBlockState().getValue(DigestionVesselBlock.ACTIVE), "Non-master digestion vessel should start active");

        // Disconnect tower 2 completely by removing both pipes connecting it and its boiler to the network.
        helper.getLevel().setBlock(helper.absolutePos(PIPE_3.above()), Blocks.AIR.defaultBlockState(), 3);
        helper.getLevel().setBlock(helper.absolutePos(PIPE_3), Blocks.AIR.defaultBlockState(), 3);
        t2.rescan();
        t2.tickServer();
        helper.assertTrue(!t2.getBlockState().getValue(DigestionVesselBlock.ACTIVE),
                "Disconnected non-master digestion vessel must go inactive");
        helper.assertTrue(!b2.getBlockState().getValue(BoilerBlock.ACTIVE),
                "Disconnected non-master boiler water bath must go inactive");
        helper.succeed();
    }

    /** 22. Hermetica placement/digestion_apparatus layout is valid and its boiler HUD reports a water bath. */
    public static void previewLayoutValidAndWaterBathHud(GameTestHelper helper) {
        BlockPos h = new BlockPos(1, 1, 0);
        BlockPos b = new BlockPos(1, 2, 0);
        BlockPos x = new BlockPos(2, 2, 0);
        BlockPos t = new BlockPos(0, 2, 1);
        BlockPos p1 = new BlockPos(1, 2, 1);
        BlockPos p2 = new BlockPos(2, 2, 1);
        BlockPos p3 = new BlockPos(3, 2, 1);
        BlockPos c = new BlockPos(4, 2, 1);
        BlockPos k = new BlockPos(0, 2, 2);
        BlockPos v = new BlockPos(1, 2, 2);
        BlockPos pRiser = new BlockPos(1, 3, 1);
        BlockPos vesselPos = new BlockPos(1, 3, 0);

        helper.setBlock(h, BlockRegistry.HEATER.get());
        helper.setBlock(b, BlockRegistry.BOILER.get());
        helper.setBlock(x, BlockRegistry.CRYSTALLIZER.get());
        helper.setBlock(t, BlockRegistry.TANK.get());
        helper.setBlock(p1, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(p2, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(p3, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(c, BlockRegistry.COLLECTOR.get());
        helper.setBlock(k, BlockRegistry.PELICAN_SIPHON.get().defaultBlockState().setValue(PelicanSiphonBlock.FACING, Direction.SOUTH));
        helper.setBlock(v, BlockRegistry.PELICAN_VESSEL.get().defaultBlockState().setValue(PelicanVesselBlock.FACING, Direction.SOUTH));
        helper.setBlock(pRiser, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(vesselPos, BlockRegistry.DIGESTION_VESSEL.get().defaultBlockState().setValue(DigestionVesselBlock.FACING, Direction.NORTH));

        helper.getBlockEntity(t, TankBlockEntity.class).tank.setFluid(new FluidStack(Fluids.WATER, 2500));

        DigestionVesselBlockEntity vessel = helper.getBlockEntity(vesselPos, DigestionVesselBlockEntity.class);
        vessel.rescan();
        ApparatusNetwork scan = vessel.getLastScan();
        helper.assertTrue(vessel.evaluate(scan).valid(), "Digestion preview layout must form a valid apparatus");

        ApparatusHudSnapshot hud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(b));
        helper.assertTrue(hud.valid(), "Water-bath boiler HUD must be valid");
        helper.assertTrue(hud.part().status().map(Component::getString).orElse("").equals("Water Bath"),
                "Water-bath boiler HUD must label itself 'Water Bath', got: " + hud.part().status());
        helper.assertTrue(hud.contents().fluids().size() == 1,
                "Water-bath boiler HUD must show 1 network water fluid entry, got: " + hud.contents().fluids().size());
        var water = hud.contents().fluids().getFirst();
        helper.assertTrue(water.fluid().is(Fluids.WATER) && water.fluid().getAmount() == 2500,
                "Water-bath boiler HUD must report 2500 mB network water, got: " + water.fluid());
        helper.succeed();
    }

    /** 23. Empty-hand front click cycles targets (all 6 or reachable only), sneak clears, front salt inserts. */
    public static void targetCyclingAndFrontSaltInsert(GameTestHelper helper) {
        buildRig(helper, false, true);
        DigestionVesselBlockEntity t1 = helper.getBlockEntity(VESSEL_POS, DigestionVesselBlockEntity.class);
        DigestionVesselBlockEntity t2 = helper.getBlockEntity(TOWER2_VESSEL_POS, DigestionVesselBlockEntity.class);
        t1.rescan();
        t2.rescan();

        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos absPos = helper.absolutePos(VESSEL_POS);
        var state = helper.getLevel().getBlockState(absPos);
        var frontHit = new BlockHitResult(Vec3.atCenterOf(absPos), Direction.NORTH, absPos, false);

        // 1. Without input, empty-hand front click cycles through all 6 domains in tier order and wraps around.
        SaltDomain[] expectedAll = {
                SaltDomain.VEGETAL, SaltDomain.ANIMUS, SaltDomain.STRATA,
                SaltDomain.METALLIC, SaltDomain.CRYSTALLINE, SaltDomain.AETHERIC,
                SaltDomain.VEGETAL
        };
        for (SaltDomain expected : expectedAll) {
            player.setShiftKeyDown(false);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            state.useWithoutItem(helper.getLevel(), player, frontHit);
            helper.assertTrue(t1.getTargetDomain() == expected,
                    "Expected cycled target " + expected + ", got " + t1.getTargetDomain());
            helper.assertTrue(t2.getTargetDomain() == expected,
                    "Second tower must follow target " + expected + ", got " + t2.getTargetDomain());
        }

        // Advance to AETHERIC without owning any Aetheric Salt.
        for (int i = 0; i < 5; i++) {
            state.useWithoutItem(helper.getLevel(), player, frontHit);
        }
        helper.assertTrue(t1.getTargetDomain() == SaltDomain.AETHERIC,
                "Aetheric must be selectable without owning any");

        // 2. Clicking the front with a salt INSERTS it into input and leaves target alone.
        ItemStack vegetal = new ItemStack(PrincipleLookup.itemFor(SaltDomain.VEGETAL), 8);
        player.setItemInHand(InteractionHand.MAIN_HAND, vegetal);
        state.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, frontHit);
        helper.assertTrue(ItemUtil.getStack(t1.input, 0).getCount() == 8,
                "Front click with salt must insert into input, got " + ItemUtil.getStack(t1.input, 0));
        helper.assertTrue(player.getMainHandItem().isEmpty(),
                "Inserted salt stack must be taken from player hand");
        helper.assertTrue(t1.getTargetDomain() == SaltDomain.AETHERIC,
                "Front click with salt must NOT change target, got " + t1.getTargetDomain());

        // 3. With VEGETAL in input and current target AETHERIC (unreachable), cycling starts at first reachable (ANIMUS),
        // then STRATA, then wraps back to ANIMUS.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        state.useWithoutItem(helper.getLevel(), player, frontHit);
        helper.assertTrue(t1.getTargetDomain() == SaltDomain.ANIMUS && t2.getTargetDomain() == SaltDomain.ANIMUS,
                "Unreachable current target must jump to first reachable (ANIMUS), got " + t1.getTargetDomain());
        state.useWithoutItem(helper.getLevel(), player, frontHit);
        helper.assertTrue(t1.getTargetDomain() == SaltDomain.STRATA && t2.getTargetDomain() == SaltDomain.STRATA,
                "Second reachable target from VEGETAL must be STRATA, got " + t1.getTargetDomain());
        state.useWithoutItem(helper.getLevel(), player, frontHit);
        helper.assertTrue(t1.getTargetDomain() == SaltDomain.ANIMUS && t2.getTargetDomain() == SaltDomain.ANIMUS,
                "Reachable cycle from VEGETAL must wrap back to ANIMUS, got " + t1.getTargetDomain());

        // 4. Sneak + empty-hand front click clears target on all towers.
        player.setShiftKeyDown(true);
        state.useWithoutItem(helper.getLevel(), player, frontHit);
        helper.assertTrue(t1.getTargetDomain() == null && t2.getTargetDomain() == null,
                "Sneak + empty-hand front click must clear target on all towers");
        helper.succeed();
    }

    private static Component vesselHudStatus(GameTestHelper helper) {
        ApparatusHudSnapshot hud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(VESSEL_POS));
        return hud.part().status().orElse(Component.empty());
    }

    /** 24. The HUD always shows the digestion target salt (or none), on valid, blocked, invalid and incomplete vessels. */
    public static void targetSaltAlwaysInHud(GameTestHelper helper) {
        buildRig(helper, false, false);
        DigestionVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, DigestionVesselBlockEntity.class);
        vessel.rescan();
        ApparatusNetwork scan = vessel.getLastScan();
        helper.assertTrue(vessel.evaluate(scan).valid(), "Setup rig must be a valid digestion vessel");

        // Unset target is shown too.
        Component noneStatus = vesselHudStatus(helper);
        helper.assertTrue(noneStatus.getString().equals("No target salt set"),
                "HUD must say that no target salt is set, got: " + noneStatus.getString());

        // Valid vessel: target salt is shown.
        vessel.setTargetDomain(SaltDomain.STRATA);
        vessel.rescan();
        ApparatusHudSnapshot validHud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(VESSEL_POS));
        helper.assertTrue(validHud.valid(), "Setup rig must have a valid HUD");
        String strataName = Component.translatable(SaltDomain.STRATA.translationKey()).getString();
        helper.assertTrue(validHud.part().status().isPresent()
                        && validHud.part().status().get().getString().contains(strataName),
                "Valid vessel HUD must show the target salt, got: " + validHud.part().status());

        // Blocked (valid but no water) still shows the target salt plus the blocker.
        ApparatusHudSnapshot blockedHud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(VESSEL_POS));
        helper.assertTrue(blockedHud.valid() && blockedHud.blocker().isPresent(),
                "Dry vessel must be valid but blocked");
        helper.assertTrue(blockedHud.part().status().isPresent()
                        && blockedHud.part().status().get().getString().contains(strataName),
                "Blocked vessel HUD must still show the target salt, got: " + blockedHud.part().status());

        // Invalid (missing collector) still shows the target salt.
        BlockState collectorState = helper.getBlockState(COLLECTOR_POS);
        helper.setBlock(COLLECTOR_POS, Blocks.AIR);
        vessel.rescan();
        ApparatusNetwork invalidScan = vessel.getLastScan();
        helper.assertTrue(!vessel.evaluate(invalidScan).valid(), "Missing collector must make the vessel invalid");
        ApparatusHudSnapshot invalidHud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(VESSEL_POS));
        helper.assertTrue(!invalidHud.valid(), "Invalid vessel HUD must report invalid");
        helper.assertTrue(invalidHud.part().status().isPresent()
                        && invalidHud.part().status().get().getString().contains(strataName),
                "Invalid vessel HUD must still show the target salt, got: " + invalidHud.part().status());
        helper.setBlock(COLLECTOR_POS, collectorState);

        // Incomplete (only the vessel remains) still shows the target salt.
        for (BlockPos pos : List.of(PIPE_1, PIPE_2, PIPE_3, HEATER_POS, BOILER_POS, TANK_POS,
                PELICAN_VESSEL_POS, PELICAN_SIPHON_POS)) {
            helper.setBlock(pos, Blocks.AIR);
        }
        helper.setBlock(PIPE_1.above(), Blocks.AIR);
        vessel.rescan();
        ApparatusHudSnapshot incompleteHud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(VESSEL_POS));
        helper.assertTrue(!incompleteHud.valid(), "Incomplete vessel HUD must report invalid");
        helper.assertTrue(incompleteHud.part().status().isPresent()
                        && incompleteHud.part().status().get().getString().contains(strataName),
                "Incomplete vessel HUD must still show the target salt, got: " + incompleteHud.part().status());
        helper.succeed();
    }
}
