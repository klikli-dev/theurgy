// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusControllerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.MercuryTierHeating;
import com.klikli_dev.theurgy.content.apparatus.multiblock.collector.CollectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.crystallizer.CrystallizerBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.crystallizer.CrystallizerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.exaltation.AludelBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.exaltation.AludelBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.HeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHudSnapshot;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.FluxCoilBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.FluxCoilBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.reformation.ReformationConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.reformation.ReformationJob;
import com.klikli_dev.theurgy.content.apparatus.multiblock.reformation.ReformationStillBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.reformation.ReformationStillBlockEntity;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import com.klikli_dev.theurgy.content.recipe.SulfurReformationRecipe;
import com.klikli_dev.theurgy.recipe.TheurgyRecipeManager;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.CapabilityRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.List;
import java.util.Optional;

/**
 * Game tests for the Reformation multiblock apparatus (reformation still).
 */
public final class ReformationStillGameTests {

    private static final BlockPos COIL_POS = new BlockPos(2, 1, 2);
    private static final BlockPos STILL_POS = new BlockPos(2, 2, 2);
    private static final BlockPos PIPE_POS = new BlockPos(3, 2, 2);
    private static final BlockPos HUB_POS = new BlockPos(4, 2, 2);
    private static final BlockPos COLLECTOR_POS = new BlockPos(5, 2, 2);
    private static final BlockPos CRYSTALLIZER_POS = new BlockPos(4, 1, 2);

    private static final BlockPos TOWER2_COIL_POS = new BlockPos(2, 1, 4);
    private static final BlockPos TOWER2_STILL_POS = new BlockPos(2, 2, 4);
    private static final BlockPos TOWER2_PIPE_POS = new BlockPos(3, 2, 4);
    private static final BlockPos TOWER2_HUB_POS = new BlockPos(4, 2, 4);
    private static final BlockPos BRIDGE_POS = new BlockPos(4, 2, 3);

    private ReformationStillGameTests() {
    }

    private static void buildRig(GameTestHelper helper) {
        helper.setBlock(COIL_POS, BlockRegistry.FLUX_COIL.get().defaultBlockState().setValue(FluxCoilBlock.FACING, Direction.NORTH));
        helper.setBlock(STILL_POS, BlockRegistry.REFORMATION_STILL.get().defaultBlockState()
                .setValue(ReformationStillBlock.FACING, Direction.NORTH));
        helper.setBlock(PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(HUB_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(COLLECTOR_POS, BlockRegistry.COLLECTOR.get());
        helper.setBlock(CRYSTALLIZER_POS, BlockRegistry.CRYSTALLIZER.get().defaultBlockState()
                .setValue(CrystallizerBlock.FACING, Direction.NORTH));
        rescan(helper);
    }

    private static void addSecondTower(GameTestHelper helper) {
        helper.setBlock(TOWER2_COIL_POS, BlockRegistry.FLUX_COIL.get().defaultBlockState().setValue(FluxCoilBlock.FACING, Direction.NORTH));
        helper.setBlock(TOWER2_STILL_POS, BlockRegistry.REFORMATION_STILL.get().defaultBlockState()
                .setValue(ReformationStillBlock.FACING, Direction.NORTH));
        helper.setBlock(TOWER2_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(TOWER2_HUB_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(BRIDGE_POS, BlockRegistry.BRASS_PIPE.get());
        rescan(helper);
    }

    private static ReformationStillBlockEntity still(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockEntity(pos, ReformationStillBlockEntity.class);
    }

    private static ReformationStillBlockEntity master(GameTestHelper helper) {
        ReformationStillBlockEntity still = still(helper, STILL_POS);
        ReformationStillBlockEntity master = still.getMasterStill();
        return master != null ? master : still;
    }

    private static CrystallizerBlockEntity crystallizer(GameTestHelper helper) {
        return helper.getBlockEntity(CRYSTALLIZER_POS, CrystallizerBlockEntity.class);
    }

    private static void rescan(GameTestHelper helper) {
        for (BlockPos pos : List.of(STILL_POS, TOWER2_STILL_POS)) {
            if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof ReformationStillBlockEntity still) {
                still.rescan();
            }
        }
    }

    private static void tickRig(GameTestHelper helper, int ticks) {
        for (int i = 0; i < ticks; i++) {
            for (BlockPos pos : List.of(STILL_POS, TOWER2_STILL_POS)) {
                if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof ReformationStillBlockEntity still) {
                    still.tickServer();
                }
            }
        }
    }

    private static FluxCoilBlockEntity coil(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockEntity(pos, FluxCoilBlockEntity.class);
    }

    private static void setFlux(GameTestHelper helper, BlockPos pos, int flux) {
        coil(helper, pos).mercuryFlux.set(flux);
    }

    private static void setTarget(GameTestHelper helper, SulfurAspect aspect) {
        master(helper).setTargetAspectFromPlayer(aspect);
    }

    private static void insertInput(GameTestHelper helper, Item item, int count) {
        master(helper).input.set(0, ItemResource.of(new ItemStack(item, count)), count);
    }

    private static int collected(GameTestHelper helper, Item item) {
        CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
        int total = 0;
        for (int i = 0; i < collector.output.size(); i++) {
            ItemStack stack = ItemUtil.getStack(collector.output, i);
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static int collectedTotal(GameTestHelper helper) {
        CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
        int total = 0;
        for (int i = 0; i < collector.output.size(); i++) {
            total += ItemUtil.getStack(collector.output, i).getCount();
        }
        return total;
    }

    private static void clearCollector(GameTestHelper helper) {
        CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
        for (int i = 0; i < collector.output.size(); i++) {
            collector.output.set(i, ItemResource.EMPTY, 0);
        }
    }

    private static void fillCollector(GameTestHelper helper, Item filler) {
        CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
        for (int i = 0; i < collector.output.size(); i++) {
            ItemStack stack = new ItemStack(filler, filler.getDefaultMaxStackSize());
            collector.output.set(i, ItemResource.of(stack), stack.getCount());
        }
    }

    private static String blockerKey(Optional<Component> blocker) {
        if (blocker.isEmpty()) {
            return "";
        }
        if (blocker.get().getContents() instanceof TranslatableContents contents) {
            return contents.getKey();
        }
        return blocker.get().getString();
    }

    private static String blockerKey(ReformationStillBlockEntity master) {
        ApparatusNetwork scan = master.getLastScan();
        if (scan == null) {
            return "";
        }
        return blockerKey(master.computeBlocker(scan, null));
    }

    private static int droppedCount(GameTestHelper helper, BlockPos around, Item item) {
        BlockPos abs = helper.absolutePos(around);
        AABB box = new AABB(abs).inflate(3.0);
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, box).stream()
                .filter(entity -> entity.getItem().is(item))
                .mapToInt(entity -> entity.getItem().getCount())
                .sum();
    }

    private static boolean hasTranslationKey(Component component, String key) {
        return component.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key);
    }

    // 1. All 30 source/target recipes exist with exact steps, time and flux, 1:1, and the still is craftable without
    // anything reformation-only.
    public static void recipesCoverAllPairs(GameTestHelper helper) {
        var level = helper.getLevel();
        var recipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SULFUR_REFORMATION.get(), level);
        helper.assertTrue(recipes.size() == 30, "Expected 30 sulfur_reformation recipes, found " + recipes.size());

        boolean[][] seen = new boolean[SulfurAspect.values().length][SulfurAspect.values().length];
        for (var holder : recipes) {
            SulfurReformationRecipe recipe = holder.value();
            SulfurAspect source = recipe.source();
            SulfurAspect target = recipe.target();
            helper.assertTrue(source != null && target != null, "Recipe " + holder.id().identifier() + " must declare source and target");
            helper.assertTrue(source != target, "Recipe " + holder.id().identifier() + " must not map an aspect to itself");
            helper.assertTrue(!seen[source.ordinal()][target.ordinal()],
                    "Duplicate recipe for " + source + " -> " + target);
            seen[source.ordinal()][target.ordinal()] = true;

            int steps = ReformationConstants.wheelSteps(source, target);
            helper.assertTrue(steps >= 1 && steps <= 3, "Steps must be 1..3 for " + source + " -> " + target);
            helper.assertTrue(recipe.steps() == steps, "Recipe steps must follow the shorter way around the wheel");
            helper.assertTrue(recipe.getTime() == ReformationConstants.timeForSteps(steps),
                    "Recipe time must be " + ReformationConstants.TICKS_PER_STEP + " ticks per step");
            helper.assertTrue(recipe.getFlux() == ReformationConstants.fluxForSteps(steps),
                    "Recipe flux must be " + ReformationConstants.FLUX_PER_STEP + " flux per step");
            helper.assertTrue(recipe.getFluxPerTick() == ReformationConstants.fluxPerTickForSteps(steps),
                    "Recipe flux per tick must be " + ReformationConstants.FLUX_PER_TICK + " per working tick");
            ItemStack result = recipe.getResultItem(level.registryAccess());
            helper.assertTrue(result.is(PrincipleLookup.itemFor(target)) && result.getCount() == 1,
                    "Recipe must produce exactly 1 sulfur of the target aspect, got " + result);
            ItemStack sourceStack = new ItemStack(PrincipleLookup.itemFor(source));
            helper.assertTrue(recipe.getIngredients().size() == 1
                            && recipe.getIngredients().getFirst().test(sourceStack),
                    "Recipe must take exactly the source sulfur");
        }
        for (SulfurAspect source : SulfurAspect.values()) {
            for (SulfurAspect target : SulfurAspect.values()) {
                helper.assertTrue(seen[source.ordinal()][target.ordinal()] == (source != target),
                        "Expected recipe presence mismatch for " + source + " -> " + target);
            }
        }

        // Progression: craftable from early materials, no sulfur or reformation-only product required.
        var craftingRecipes = level.getServer().getRecipeManager().recipeMap().byType(RecipeType.CRAFTING);
        boolean foundStillRecipe = false;
        for (var holder : craftingRecipes) {
            if (holder.value() instanceof ShapedRecipe shaped
                    && shaped.assemble(CraftingInput.EMPTY).is(ItemRegistry.REFORMATION_STILL.get())) {
                foundStillRecipe = true;
                for (var optionalIngredient : shaped.getIngredients()) {
                    if (optionalIngredient.isPresent()) {
                        var ingredient = optionalIngredient.get();
                        for (SulfurAspect aspect : SulfurAspect.values()) {
                            helper.assertTrue(!ingredient.test(new ItemStack(PrincipleLookup.itemFor(aspect))),
                                    "Reformation still crafting recipe must not require sulfurs");
                        }
                        helper.assertTrue(!ingredient.test(new ItemStack(ItemRegistry.REFORMATION_STILL.get())),
                                "Reformation still crafting recipe must not require itself");
                        helper.assertTrue(!ingredient.test(new ItemStack(ItemRegistry.REFINED_MERCURY.get()))
                                        && !ingredient.test(new ItemStack(ItemRegistry.SUBLIMATED_MERCURY.get())),
                                "Reformation still crafting recipe must not require refined or sublimated mercury");
                    }
                }
            }
        }
        helper.assertTrue(foundStillRecipe, "Expected a crafting recipe for the reformation still");
        helper.succeed();
    }

    // 2. Assembly and missing required parts.
    public static void assemblyAndMissingParts(GameTestHelper helper) {
        buildRig(helper);
        ReformationStillBlockEntity master = master(helper);
        ApparatusNetwork scan = master.getLastScan();
        helper.assertTrue(scan != null && master.evaluate(scan).valid(),
                "Minimal reformation rig should be valid, problems: " + (scan == null ? "null scan" : master.evaluate(scan).problems()));

        for (BlockPos missing : List.of(CRYSTALLIZER_POS, COLLECTOR_POS, PIPE_POS, COIL_POS)) {
            BlockState saved = helper.getBlockState(missing);
            helper.setBlock(missing, Blocks.AIR);
            master.rescan();
            ApparatusNetwork brokenScan = master.getLastScan();
            helper.assertTrue(brokenScan == null || !master.evaluate(brokenScan).valid(),
                    "Rig missing " + missing + " should be invalid");
            helper.setBlock(missing, saved);
            master.rescan();
            helper.assertTrue(master.evaluate(master.getLastScan()).valid(),
                    "Restored rig should be valid again after restoring " + missing);
        }
        helper.succeed();
    }

    // 3. Placement only on a flux coil and drops when the coil is removed.
    public static void placementOnlyOnCoil(GameTestHelper helper) {
        BlockPos coilPos = new BlockPos(3, 1, 5);
        helper.setBlock(coilPos, BlockRegistry.FLUX_COIL.get());
        BlockPos onCoil = coilPos.above();
        helper.setBlock(onCoil, BlockRegistry.REFORMATION_STILL.get().defaultBlockState()
                .setValue(ReformationStillBlock.FACING, Direction.NORTH));
        helper.assertTrue(helper.getBlockState(onCoil).canSurvive(helper.getLevel(), helper.absolutePos(onCoil)),
                "Reformation still should survive on top of a flux coil");

        BlockPos stonePos = new BlockPos(6, 2, 6);
        helper.setBlock(stonePos.below(), Blocks.STONE);
        helper.setBlock(stonePos, BlockRegistry.REFORMATION_STILL.get().defaultBlockState()
                .setValue(ReformationStillBlock.FACING, Direction.NORTH));
        helper.assertTrue(!helper.getBlockState(stonePos).canSurvive(helper.getLevel(), helper.absolutePos(stonePos)),
                "Reformation still must not survive on a plain block");

        BlockPos heaterPos = new BlockPos(9, 2, 6);
        helper.setBlock(heaterPos.below(), BlockRegistry.HEATER.get());
        helper.setBlock(heaterPos, BlockRegistry.REFORMATION_STILL.get().defaultBlockState()
                .setValue(ReformationStillBlock.FACING, Direction.NORTH));
        helper.assertTrue(!helper.getBlockState(heaterPos).canSurvive(helper.getLevel(), helper.absolutePos(heaterPos)),
                "Reformation still must not survive on a heater");

        buildRig(helper);
        helper.destroyBlock(COIL_POS);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(helper.getBlockState(STILL_POS).isAir(), "Reformation still should break when its flux coil is removed");
            int droppedStills = 0;
            for (ItemEntity entity : helper.getEntities(EntityType.ITEM, STILL_POS, 2.0)) {
                if (entity.getItem().is(ItemRegistry.REFORMATION_STILL.get())) {
                    droppedStills += entity.getItem().getCount();
                }
            }
            helper.assertTrue(droppedStills == 1, "Expected exactly 1 dropped reformation still, got " + droppedStills);
            helper.succeed();
        });
    }

    // 4. All 30 source/target pairs: exact output aspect, exact steps/time, flux, and 1:1 amounts.
    public static void allThirtyPairsAndRatios(GameTestHelper helper) {
        buildRig(helper);
        ReformationStillBlockEntity master = master(helper);
        int initialFlux = 1_000_000;
        for (SulfurAspect source : SulfurAspect.values()) {
            for (SulfurAspect target : SulfurAspect.values()) {
                if (source == target) {
                    continue;
                }
                clearCollector(helper);
                setFlux(helper, COIL_POS, initialFlux);
                setTarget(helper, target);
                insertInput(helper, PrincipleLookup.itemFor(source), 1);
                int steps = ReformationConstants.wheelSteps(source, target);
                int time = ReformationConstants.timeForSteps(steps);
                int flux = ReformationConstants.fluxForSteps(steps);

                tickRig(helper, time - 1);
                helper.assertTrue(collectedTotal(helper) == 0,
                        "No output before the exact time for " + source + " -> " + target);
                helper.assertTrue(master.getLastScan().getPartsWithRole(ApparatusRole.REFORMATION_STILL).size() == 1,
                        "Rig should contain one still");
                tickRig(helper, 1);
                helper.assertTrue(collected(helper, PrincipleLookup.itemFor(target)) == 1
                                && collectedTotal(helper) == 1,
                        "Expected exactly 1 " + target + " sulfur from " + source + ", got total " + collectedTotal(helper));
                helper.assertTrue(ItemUtil.getStack(master.input, 0).isEmpty(),
                        "Input sulfur should be consumed exactly once");
                helper.assertTrue(still(helper, STILL_POS).getJob() == null, "Job should clear after completion");
                helper.assertTrue(coil(helper, COIL_POS).mercuryFlux.getAmountAsInt() == initialFlux - flux,
                        "Expected exactly " + flux + " flux consumed for " + steps + " steps, left "
                                + coil(helper, COIL_POS).mercuryFlux.getAmountAsInt());
            }
        }
        helper.succeed();
    }

    // 5. Sulfur that already has the target aspect is not taken in.
    public static void sameAspectRefused(GameTestHelper helper) {
        buildRig(helper);
        setTarget(helper, SulfurAspect.FERMENTATIVE);
        setFlux(helper, COIL_POS, 1000);
        insertInput(helper, ItemRegistry.FERMENTATIVE_SULFUR.get(), 1);
        tickRig(helper, 200);
        ReformationStillBlockEntity master = master(helper);
        helper.assertTrue(still(helper, STILL_POS).getJob() == null, "Same-aspect sulfur must not start a job");
        helper.assertTrue(ItemUtil.getStack(master.input, 0).is(ItemRegistry.FERMENTATIVE_SULFUR.get())
                        && ItemUtil.getStack(master.input, 0).getCount() == 1,
                "Same-aspect sulfur must stay in the input slot");
        helper.assertTrue(collectedTotal(helper) == 0, "Same-aspect sulfur must not produce output");
        helper.assertTrue(coil(helper, COIL_POS).mercuryFlux.getAmountAsInt() == 1000, "Same-aspect sulfur must not consume flux");
        helper.assertTrue("theurgy.apparatus.reformation.blocked.same_aspect".equals(blockerKey(master)),
                "Expected same_aspect blocker, got " + blockerKey(master));
        helper.succeed();
    }

    // 6. No target blocks without consuming input or flux.
    public static void noTargetBlocks(GameTestHelper helper) {
        buildRig(helper);
        setFlux(helper, COIL_POS, 1000);
        insertInput(helper, ItemRegistry.FERMENTATIVE_SULFUR.get(), 1);
        tickRig(helper, 10);
        ReformationStillBlockEntity master = master(helper);
        helper.assertTrue(still(helper, STILL_POS).getJob() == null, "No target must not start a job");
        helper.assertTrue(ItemUtil.getStack(master.input, 0).getCount() == 1, "Input must not be consumed without a target");
        helper.assertTrue(collectedTotal(helper) == 0, "Nothing should be produced without a target");
        helper.assertTrue(coil(helper, COIL_POS).mercuryFlux.getAmountAsInt() == 1000, "No flux consumed without target");
        helper.assertTrue("theurgy.apparatus.reformation.blocked.no_target".equals(blockerKey(master)),
                "Expected no_target blocker, got " + blockerKey(master));
        helper.succeed();
    }

    // 7. Missing flux blocks start without taking input, and pauses/resumes mid-job without loss or duplication.
    public static void noFluxPausesAndResumes(GameTestHelper helper) {
        buildRig(helper);
        setTarget(helper, SulfurAspect.CALORIC);
        setFlux(helper, COIL_POS, 0);
        insertInput(helper, ItemRegistry.FERMENTATIVE_SULFUR.get(), 1);
        tickRig(helper, 5);
        ReformationStillBlockEntity master = master(helper);
        helper.assertTrue(still(helper, STILL_POS).getJob() == null, "Empty flux coil must not start a job");
        helper.assertTrue(ItemUtil.getStack(master.input, 0).getCount() == 1,
                "Input must not be taken while no flux is available");
        helper.assertTrue("theurgy.apparatus.reformation.blocked.needs_flux".equals(blockerKey(master)),
                "Expected needs_flux blocker, got " + blockerKey(master));

        setFlux(helper, COIL_POS, 20);
        tickRig(helper, 10);
        ReformationJob job = still(helper, STILL_POS).getJob();
        helper.assertTrue(job != null && job.progress == 10.0, "Expected a running job at progress 10, got " + (job == null ? "null" : job.progress));
        helper.assertTrue(coil(helper, COIL_POS).mercuryFlux.getAmountAsInt() == 0, "Coil should be drained after 10 working ticks");
        helper.assertTrue(ItemUtil.getStack(master.input, 0).isEmpty(), "One sulfur should have been taken into the job");
        helper.assertTrue(job.ingredient.is(ItemRegistry.FERMENTATIVE_SULFUR.get()) && job.ingredient.getCount() == 1,
                "Job ingredient must be the consumed sulfur");

        tickRig(helper, 20);
        helper.assertTrue(still(helper, STILL_POS).getJob() == job && job.progress == 10.0,
                "Job must pause without flux and keep progress");
        helper.assertTrue(!still(helper, STILL_POS).getBlockState().getValue(ReformationStillBlock.ACTIVE),
                "Paused still must not be active");
        helper.assertTrue(!coil(helper, COIL_POS).getBlockState().getValue(FluxCoilBlock.ACTIVE),
                "Paused flux coil must not be active");
        helper.assertTrue(collectedTotal(helper) == 0, "Paused job must not produce output");
        helper.assertTrue("theurgy.apparatus.reformation.blocked.needs_flux".equals(blockerKey(master)),
                "Expected needs_flux blocker while paused, got " + blockerKey(master));

        setFlux(helper, COIL_POS, 1000);
        tickRig(helper, 100);
        helper.assertTrue(collected(helper, ItemRegistry.CALORIC_SULFUR.get()) == 1 && collectedTotal(helper) == 1,
                "Resumed job must produce exactly 1 sulfur of the target aspect");
        helper.assertTrue(still(helper, STILL_POS).getJob() == null, "Job must clear after completion");
        helper.assertTrue(coil(helper, COIL_POS).mercuryFlux.getAmountAsInt() == 1000 - 180,
                "Resumed job must consume exactly the remaining 90 working ticks of flux, left "
                        + coil(helper, COIL_POS).mercuryFlux.getAmountAsInt());
        helper.succeed();
    }

    // 8. Target is fixed when a job starts; changing it later only affects the next job.
    public static void targetFixedWhenChangedMidJob(GameTestHelper helper) {
        buildRig(helper);
        setTarget(helper, SulfurAspect.SOLAR); // fermentative -> solar is 2 steps
        setFlux(helper, COIL_POS, 10_000);
        insertInput(helper, ItemRegistry.FERMENTATIVE_SULFUR.get(), 2);
        tickRig(helper, 20);
        ReformationJob first = still(helper, STILL_POS).getJob();
        helper.assertTrue(first != null && first.target == SulfurAspect.SOLAR && first.steps() == 2,
                "First job must be fixed to SOLAR with 2 steps");

        setTarget(helper, SulfurAspect.UMBRAL); // fermentative -> umbral is 1 step via the shorter way
        tickRig(helper, 1);
        helper.assertTrue(still(helper, STILL_POS).getJob() == first && first.target == SulfurAspect.SOLAR,
                "Changing the target must not alter the running job");
        tickRig(helper, 179);
        helper.assertTrue(collected(helper, ItemRegistry.SOLAR_SULFUR.get()) == 1,
                "First job must produce SOLAR sulfur despite the later target change");
        helper.assertTrue(ItemUtil.getStack(master(helper).input, 0).getCount() == 1,
                "Second sulfur must still be waiting");

        tickRig(helper, 102);
        helper.assertTrue(collected(helper, ItemRegistry.UMBRAL_SULFUR.get()) == 1,
                "Next job must use the new UMBRAL target");
        helper.assertTrue(collected(helper, ItemRegistry.SOLAR_SULFUR.get()) == 1 && collectedTotal(helper) == 2,
                "Expected exactly two outputs in total");
        helper.assertTrue(coil(helper, COIL_POS).mercuryFlux.getAmountAsInt() == 10_000 - 400 - 200,
                "Expected exact flux for 2-step and 1-step jobs, left " + coil(helper, COIL_POS).mercuryFlux.getAmountAsInt());
        helper.succeed();
    }

    // 9. Full collector blocks start and stalls a finished batch until space frees up.
    public static void collectorFullStalls(GameTestHelper helper) {
        buildRig(helper);
        setTarget(helper, SulfurAspect.CALORIC);
        setFlux(helper, COIL_POS, 10_000);
        fillCollector(helper, Items.COBBLESTONE);
        insertInput(helper, ItemRegistry.FERMENTATIVE_SULFUR.get(), 1);
        tickRig(helper, 10);
        ReformationStillBlockEntity master = master(helper);
        helper.assertTrue(still(helper, STILL_POS).getJob() == null, "Full collector must block starting a job");
        helper.assertTrue(ItemUtil.getStack(master.input, 0).getCount() == 1, "Full collector must not consume input");
        helper.assertTrue("theurgy.apparatus.reformation.blocked.collector_full".equals(blockerKey(master)),
                "Expected collector_full blocker, got " + blockerKey(master));

        clearCollector(helper);
        tickRig(helper, 1);
        helper.assertTrue(still(helper, STILL_POS).getJob() != null, "Cleared collector must let the job start");
        tickRig(helper, 49);
        helper.assertTrue(still(helper, STILL_POS).getJob() != null && still(helper, STILL_POS).getJob().progress > 0,
                "Expected a running job before filling the collector");
        fillCollector(helper, Items.COBBLESTONE);
        tickRig(helper, 100);
        helper.assertTrue(still(helper, STILL_POS).getJob() != null && still(helper, STILL_POS).getJob().isDone(),
                "Finished batch must wait in the still while the collector is full");
        helper.assertTrue(collected(helper, ItemRegistry.CALORIC_SULFUR.get()) == 0,
                "No output should enter a full collector");
        helper.assertTrue("theurgy.apparatus.reformation.blocked.collector_full".equals(blockerKey(master)),
                "Expected collector_full blocker while finished batch waits");
        int fluxWhileWaiting = coil(helper, COIL_POS).mercuryFlux.getAmountAsInt();
        helper.assertTrue(fluxWhileWaiting == 10_000 - 200, "Stalled finished batch must not consume extra flux");

        clearCollector(helper);
        tickRig(helper, 2);
        helper.assertTrue(collected(helper, ItemRegistry.CALORIC_SULFUR.get()) == 1,
                "Freed collector must receive the waiting output exactly once");
        helper.assertTrue(still(helper, STILL_POS).getJob() == null, "Job must clear after output");
        helper.succeed();
    }

    // 10. Breaking the still mid-job drops waiting + in-flight ingredient exactly once.
    public static void breakStillDropsOnce(GameTestHelper helper) {
        buildRig(helper);
        setTarget(helper, SulfurAspect.CALORIC);
        setFlux(helper, COIL_POS, 10_000);
        insertInput(helper, ItemRegistry.FERMENTATIVE_SULFUR.get(), 2);
        tickRig(helper, 20);
        ReformationStillBlockEntity still = still(helper, STILL_POS);
        helper.assertTrue(still.getJob() != null, "Expected an in-flight job before breaking");
        helper.assertTrue(ItemUtil.getStack(still.input, 0).getCount() == 1, "Expected 1 sulfur waiting after job start");

        BlockPos absPos = helper.absolutePos(STILL_POS);
        BlockState state = helper.getBlockState(STILL_POS);
        helper.getLevel().destroyBlock(absPos, true);
        still.preRemoveSideEffects(absPos, state);
        tickRig(helper, 5);

        int droppedSulfur = droppedCount(helper, STILL_POS, ItemRegistry.FERMENTATIVE_SULFUR.get());
        helper.assertTrue(droppedSulfur == 2,
                "Expected exactly 2 fermentative sulfur dropped (1 in-flight + 1 waiting), got " + droppedSulfur);
        helper.assertTrue(droppedCount(helper, STILL_POS, ItemRegistry.REFORMATION_STILL.get()) == 1,
                "Expected exactly 1 dropped reformation still item");
        helper.assertTrue(droppedCount(helper, STILL_POS, ItemRegistry.CALORIC_SULFUR.get()) == 0,
                "No target sulfur should drop from an unfinished job");
        helper.assertTrue(helper.getLevel().getBlockEntity(absPos) == null, "Still block entity should be removed");
        helper.succeed();
    }

    // 11. Breaking the flux coil mid-job breaks the still and drops waiting + in-flight ingredient once.
    public static void breakCoilDropsOnce(GameTestHelper helper) {
        buildRig(helper);
        setTarget(helper, SulfurAspect.CALORIC);
        setFlux(helper, COIL_POS, 10_000);
        insertInput(helper, ItemRegistry.FERMENTATIVE_SULFUR.get(), 2);
        tickRig(helper, 20);
        helper.assertTrue(still(helper, STILL_POS).getJob() != null, "Expected an in-flight job before breaking the coil");
        helper.assertTrue(ItemUtil.getStack(master(helper).input, 0).getCount() == 1, "Expected 1 sulfur waiting");

        helper.destroyBlock(COIL_POS);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(helper.getBlockState(STILL_POS).isAir(), "Still should break when its coil is removed");
            int droppedSulfur = droppedCount(helper, STILL_POS, ItemRegistry.FERMENTATIVE_SULFUR.get());
            helper.assertTrue(droppedSulfur == 2,
                    "Expected exactly 2 fermentative sulfur dropped after coil removal, got " + droppedSulfur);
            helper.assertTrue(droppedCount(helper, STILL_POS, ItemRegistry.REFORMATION_STILL.get()) == 1,
                    "Expected exactly 1 dropped reformation still after coil removal");
            helper.assertTrue(droppedCount(helper, STILL_POS, ItemRegistry.CALORIC_SULFUR.get()) == 0,
                    "No target sulfur should drop from an unfinished job");
            helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(STILL_POS)) == null,
                    "Still block entity should be removed after coil removal");
            helper.succeed();
        });
    }

    // 12. Save/reload keeps target aspect, job progress, consumed ingredient and waiting input, and finishes once.
    public static void saveReloadKeepsTargetAndJob(GameTestHelper helper) {
        buildRig(helper);
        setTarget(helper, SulfurAspect.SOLAR);
        setFlux(helper, COIL_POS, 10_000);
        insertInput(helper, ItemRegistry.FERMENTATIVE_SULFUR.get(), 2);
        tickRig(helper, 30);
        ReformationStillBlockEntity still = still(helper, STILL_POS);
        CrystallizerBlockEntity cryst = crystallizer(helper);
        helper.assertTrue(still.getJob() != null && still.getJob().progress == 30.0, "Expected running job at progress 30");
        helper.assertTrue(cryst.getTargetAspect() == SulfurAspect.SOLAR, "Crystallizer must carry the shared target aspect");

        var registries = helper.getLevel().registryAccess();
        CompoundTag savedStill = still.saveWithoutMetadata(registries);
        CompoundTag savedCryst = cryst.saveWithoutMetadata(registries);

        ReformationStillBlockEntity detached = new ReformationStillBlockEntity(helper.absolutePos(STILL_POS), still.getBlockState());
        detached.setLevel(helper.getLevel());
        detached.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, savedStill));
        helper.assertTrue(detached.getJob() != null && Math.abs(detached.getJob().progress - 30.0) < 1e-6,
                "Job progress must survive save/load");
        helper.assertTrue(detached.getJob().ingredient.is(ItemRegistry.FERMENTATIVE_SULFUR.get())
                        && detached.getJob().ingredient.getCount() == 1,
                "Job ingredient must survive save/load");
        helper.assertTrue(detached.getJob().source == SulfurAspect.FERMENTATIVE
                        && detached.getJob().target == SulfurAspect.SOLAR,
                "Job source and target aspect must survive save/load");
        helper.assertTrue(detached.getTargetAspect() == SulfurAspect.SOLAR, "Target aspect must survive on the still");
        helper.assertTrue(ItemUtil.getStack(detached.input, 0).getCount() == 1, "Waiting input must survive save/load");

        CrystallizerBlockEntity detachedCryst = new CrystallizerBlockEntity(helper.absolutePos(CRYSTALLIZER_POS), cryst.getBlockState());
        detachedCryst.setLevel(helper.getLevel());
        detachedCryst.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, savedCryst));
        helper.assertTrue(detachedCryst.getTargetAspect() == SulfurAspect.SOLAR, "Target aspect must survive on the crystallizer");

        // Simulate chunk unload/reload on the live block entities, then finish both batches.
        still.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, savedStill));
        cryst.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, savedCryst));
        still.rescan();
        helper.assertTrue(still.getTargetAspect() == SulfurAspect.SOLAR && cryst.getTargetAspect() == SulfurAspect.SOLAR,
                "Reloaded target aspect must be kept");
        helper.assertTrue(still.getJob() != null && Math.abs(still.getJob().progress - 30.0) < 1e-6,
                "Live reload must keep the job progress");

        for (int i = 0; i < 400 && collected(helper, ItemRegistry.SOLAR_SULFUR.get()) < 2; i++) {
            tickRig(helper, 1);
        }
        helper.assertTrue(collected(helper, ItemRegistry.SOLAR_SULFUR.get()) == 2
                        && collectedTotal(helper) == 2,
                "Reloaded job and waiting batch must finish into exactly 2 solar sulfur, got " + collectedTotal(helper));
        helper.assertTrue(ItemUtil.getStack(still(helper, STILL_POS).input, 0).isEmpty(), "All input should be consumed");
        helper.assertTrue(still(helper, STILL_POS).getJob() == null, "Job must clear after completion");
        helper.succeed();
    }

    // 13. Two stills in one network run batches in parallel.
    public static void parallelStills(GameTestHelper helper) {
        buildRig(helper);
        addSecondTower(helper);
        setTarget(helper, SulfurAspect.CALORIC);
        setFlux(helper, COIL_POS, 10_000);
        setFlux(helper, TOWER2_COIL_POS, 10_000);

        insertInput(helper, ItemRegistry.FERMENTATIVE_SULFUR.get(), 2);
        tickRig(helper, 1);
        ReformationStillBlockEntity first = still(helper, STILL_POS);
        ReformationStillBlockEntity second = still(helper, TOWER2_STILL_POS);
        helper.assertTrue(first.getJob() != null, "First still should hold a job");
        helper.assertTrue(second.getJob() != null, "Second still should hold a parallel job");
        helper.assertTrue(ItemUtil.getStack(master(helper).input, 0).isEmpty(), "All 2 sulfurs should be claimed across both stills");

        tickRig(helper, 102);
        helper.assertTrue(collected(helper, ItemRegistry.CALORIC_SULFUR.get()) == 2,
                "Both parallel stills should output 1 caloric sulfur each, got "
                        + collected(helper, ItemRegistry.CALORIC_SULFUR.get()));
        helper.assertTrue(coil(helper, COIL_POS).mercuryFlux.getAmountAsInt() == 10_000 - 200,
                "First coil should supply exactly one 1-step job");
        helper.assertTrue(coil(helper, TOWER2_COIL_POS).mercuryFlux.getAmountAsInt() == 10_000 - 200,
                "Second coil should supply exactly one 1-step job");
        helper.succeed();
    }

    // 14. Non-master ACTIVE state stays stable while the master drives both stills.
    public static void nonMasterActiveStable(GameTestHelper helper) {
        buildRig(helper);
        addSecondTower(helper);
        setTarget(helper, SulfurAspect.CALORIC);
        setFlux(helper, COIL_POS, 10_000);
        setFlux(helper, TOWER2_COIL_POS, 10_000);
        insertInput(helper, ItemRegistry.FERMENTATIVE_SULFUR.get(), 2);
        tickRig(helper, 5);
        ReformationStillBlockEntity first = still(helper, STILL_POS);
        ReformationStillBlockEntity second = still(helper, TOWER2_STILL_POS);
        helper.assertTrue(first.isMaster() && !second.isMaster(), "Lower still should be master and second still non-master");
        helper.assertTrue(second.getBlockState().getValue(ReformationStillBlock.ACTIVE), "Non-master still should start active");

        int flips = 0;
        boolean previous = second.getBlockState().getValue(ReformationStillBlock.ACTIVE);
        for (int i = 0; i < 20; i++) {
            second.tickServer();
            boolean afterNonMaster = second.getBlockState().getValue(ReformationStillBlock.ACTIVE);
            if (afterNonMaster != previous) {
                flips++;
                previous = afterNonMaster;
            }
            first.tickServer();
            boolean afterMaster = second.getBlockState().getValue(ReformationStillBlock.ACTIVE);
            if (afterMaster != previous) {
                flips++;
                previous = afterMaster;
            }
        }
        helper.assertTrue(flips == 0, "Expected 0 ACTIVE flips on running non-master reformation still, got " + flips);
        helper.succeed();
    }

    // 15. Crystallizer and flux coil behave as before in other machines and outside reformation networks.
    public static void crystallizerAndCoilUnchangedElsewhere(GameTestHelper helper) {
        // Non-reformation network: an aludel on a heater with a flux coil facing it and a crystallizer on the pipe.
        BlockPos heaterPos = new BlockPos(8, 1, 7);
        BlockPos aludelPos = new BlockPos(8, 2, 7);
        BlockPos coilPos = new BlockPos(7, 2, 7);
        BlockPos pipePos = new BlockPos(9, 2, 7);
        BlockPos crystalPos = new BlockPos(10, 2, 7);
        helper.setBlock(heaterPos, BlockRegistry.HEATER.get());
        helper.setBlock(aludelPos, BlockRegistry.ALUDEL.get().defaultBlockState().setValue(AludelBlock.FACING, Direction.NORTH));
        helper.setBlock(coilPos, BlockRegistry.FLUX_COIL.get().defaultBlockState().setValue(FluxCoilBlock.FACING, Direction.EAST));
        helper.setBlock(pipePos, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(crystalPos, BlockRegistry.CRYSTALLIZER.get().defaultBlockState().setValue(CrystallizerBlock.FACING, Direction.NORTH));
        AludelBlockEntity aludel = helper.getBlockEntity(aludelPos, AludelBlockEntity.class);
        aludel.rescan();

        BlockPos aludelAbs = helper.absolutePos(aludelPos);
        BlockPos coilAbs = helper.absolutePos(coilPos);
        FluxCoilBlockEntity coil = helper.getBlockEntity(coilPos, FluxCoilBlockEntity.class);
        helper.assertTrue(coil.isFacing(aludelAbs), "Flux coil should face the horizontally adjacent aludel without a still on top");
        helper.assertTrue(MercuryTierHeating.adjacentFluxCoils(helper.getLevel(), aludelAbs).size() == 1,
                "Aludel should see its adjacent flux coil");
        helper.assertTrue(ReformationStillBlockEntity.findReformationMaster(helper.getLevel(), helper.absolutePos(crystalPos)) == null,
                "Exaltation network must not be treated as a reformation network");

        // Crystallizer in a non-reformation machine keeps behaving as before: no target cycling or setting.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos crystalAbs = helper.absolutePos(crystalPos);
        BlockState crystalState = helper.getLevel().getBlockState(crystalAbs);
        CrystallizerBlockEntity crystal = helper.getBlockEntity(crystalPos, CrystallizerBlockEntity.class);
        BlockHitResult frontHit = new BlockHitResult(Vec3.atCenterOf(crystalAbs), Direction.NORTH, crystalAbs, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        crystalState.useWithoutItem(helper.getLevel(), player, frontHit);
        helper.assertTrue(crystal.getTargetAspect() == null, "Crystallizer outside reformation must not cycle a target aspect");
        ItemStack sulfur = new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, sulfur);
        crystalState.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, frontHit);
        helper.assertTrue(crystal.getTargetAspect() == null, "Crystallizer outside reformation must not accept a target aspect");
        helper.assertTrue(player.getMainHandItem().is(ItemRegistry.FIXATIVE_SULFUR.get())
                        && player.getMainHandItem().getCount() == 2,
                "Crystallizer outside reformation must leave the held sulfur untouched");

        // A coil with a still on top is dedicated to the still and no longer serves a horizontal tower.
        BlockPos aboveAbs = coilAbs.above();
        helper.getLevel().setBlock(aboveAbs, BlockRegistry.REFORMATION_STILL.get().defaultBlockState()
                .setValue(ReformationStillBlock.FACING, Direction.NORTH), 3);
        helper.assertTrue(coil.isServingStill(), "Flux coil should detect the still on top");
        helper.assertTrue(!coil.isFacing(aludelAbs), "Flux coil with a still on top must not face a horizontal tower");
        helper.assertTrue(MercuryTierHeating.adjacentFluxCoils(helper.getLevel(), aludelAbs).isEmpty(),
                "A tower must not use a flux coil that is serving a still on top");
        helper.getLevel().setBlock(aboveAbs, Blocks.AIR.defaultBlockState(), 3);
        helper.assertTrue(coil.isFacing(aludelAbs), "Removing the still must restore horizontal coil use");
        helper.assertTrue(MercuryTierHeating.adjacentFluxCoils(helper.getLevel(), aludelAbs).size() == 1,
                "Removing the still must restore the coil for the tower");
        helper.succeed();
    }

    // 16. Crystallizer target cycling/clearing/sulfur-setting shared across network, and still hand/capability I/O.
    public static void crystallizerTargetAndStillInteractions(GameTestHelper helper) {
        buildRig(helper);
        addSecondTower(helper);
        ReformationStillBlockEntity master = master(helper);
        CrystallizerBlockEntity cryst = crystallizer(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos crystAbs = helper.absolutePos(CRYSTALLIZER_POS);
        BlockState crystState = helper.getLevel().getBlockState(crystAbs);
        BlockHitResult frontHit = new BlockHitResult(Vec3.atCenterOf(crystAbs), Direction.NORTH, crystAbs, false);
        BlockHitResult sideHit = new BlockHitResult(Vec3.atCenterOf(crystAbs), Direction.SOUTH, crystAbs, false);

        // Empty-hand front clicks cycle all six aspects in wheel order and wrap.
        SulfurAspect[] expected = SulfurAspect.values();
        for (int i = 0; i < expected.length + 1; i++) {
            SulfurAspect want = expected[i % expected.length];
            player.setShiftKeyDown(false);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            crystState.useWithoutItem(helper.getLevel(), player, frontHit);
            helper.assertTrue(master.getTargetAspect() == want && cryst.getTargetAspect() == want,
                    "Cycle " + i + " should set target " + want + ", got master " + master.getTargetAspect()
                            + " cryst " + cryst.getTargetAspect());
            helper.assertTrue(still(helper, TOWER2_STILL_POS).getTargetAspect() == want,
                    "Target must be propagated immediately to the second still");
        }

        // Sneak-click with empty hand clears the target.
        player.setShiftKeyDown(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        crystState.useWithoutItem(helper.getLevel(), player, frontHit);
        helper.assertTrue(master.getTargetAspect() == null && cryst.getTargetAspect() == null
                        && still(helper, TOWER2_STILL_POS).getTargetAspect() == null,
                "Sneak-click must clear the target everywhere");
        player.setShiftKeyDown(false);

        // Clicking with a sulfur sets the aspect without consuming it; works on any face.
        ItemStack sulfur = new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, sulfur);
        crystState.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, sideHit);
        helper.assertTrue(master.getTargetAspect() == SulfurAspect.FIXATIVE
                        && cryst.getTargetAspect() == SulfurAspect.FIXATIVE,
                "Sulfur click must set the target aspect");
        helper.assertTrue(player.getMainHandItem().is(ItemRegistry.FIXATIVE_SULFUR.get())
                        && player.getMainHandItem().getCount() == 2,
                "Sulfur click must not consume the held sulfur");
        // Next cycle continues from the sulfur-set aspect.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        crystState.useWithoutItem(helper.getLevel(), player, frontHit);
        helper.assertTrue(master.getTargetAspect() == SulfurAspect.VITREOUS,
                "Cycle after setting FIXATIVE must go to VITREOUS, got " + master.getTargetAspect());

        // Still hand interactions.
        BlockPos stillAbs = helper.absolutePos(STILL_POS);
        BlockState stillState = helper.getLevel().getBlockState(stillAbs);
        BlockHitResult stillFront = new BlockHitResult(Vec3.atCenterOf(stillAbs), Direction.NORTH, stillAbs, false);
        BlockHitResult stillBack = new BlockHitResult(Vec3.atCenterOf(stillAbs), Direction.SOUTH, stillAbs, false);

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemRegistry.FERMENTATIVE_SULFUR.get(), 2));
        stillState.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, stillBack);
        helper.assertTrue(ItemUtil.getStack(master.input, 0).is(ItemRegistry.FERMENTATIVE_SULFUR.get())
                        && ItemUtil.getStack(master.input, 0).getCount() == 2,
                "Right-click any still face with sulfur must insert it into the master input");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "Inserted sulfur stack must leave the hand");

        ItemStack stone = new ItemStack(Items.STONE, 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, stone);
        stillState.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, stillBack);
        helper.assertTrue(ItemUtil.getStack(master.input, 0).getCount() == 2
                        && ItemUtil.getStack(master.input, 0).is(ItemRegistry.FERMENTATIVE_SULFUR.get()),
                "Unknown item must not alter still input");
        helper.assertTrue(player.getMainHandItem().is(Items.STONE), "Unknown item must stay in hand");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        stillState.useWithoutItem(helper.getLevel(), player, stillBack);
        helper.assertTrue(ItemUtil.getStack(master.input, 0).getCount() == 2,
                "Empty hand on non-front still face must not remove waiting input");
        stillState.useWithoutItem(helper.getLevel(), player, stillFront);
        helper.assertTrue(ItemUtil.getStack(master.input, 0).isEmpty(), "Front empty-hand click must take waiting input out");
        helper.assertTrue(player.getInventory().countItem(ItemRegistry.FERMENTATIVE_SULFUR.get()) == 2,
                "Player must receive the 2 waiting sulfur back");

        var capability = helper.getLevel().getCapability(CapabilityRegistry.ITEM_HANDLER, stillAbs, stillState, master, null);
        helper.assertTrue(capability != null, "Reformation still must expose an item handler capability");
        try (var tx = Transaction.openRoot()) {
            ItemStack remainder = ItemUtil.insertItemReturnRemaining(capability, 0,
                    new ItemStack(ItemRegistry.FERMENTATIVE_SULFUR.get(), 1), false, tx);
            helper.assertTrue(remainder.isEmpty(), "Item capability must accept a valid sulfur");
            tx.commit();
        }
        helper.assertTrue(ItemUtil.getStack(master.input, 0).getCount() == 1, "Capability insert must fill master input");
        helper.succeed();
    }

    // 17. Hermetica placement preview layout forms a valid machine; HUD and diagnostics show the target aspect.
    public static void previewLayoutAndHudDiagnostics(GameTestHelper helper) {
        // Minimal preview layout: coil under still at (2,1,2)/(2,2,2), pipes at (3,2,2) and (4,2,2),
        // collector east, crystallizer below the hub pipe.
        buildRig(helper);
        ReformationStillBlockEntity master = master(helper);
        ApparatusNetwork scan = master.getLastScan();
        helper.assertTrue(scan != null && master.evaluate(scan).valid(),
                "Reformation preview layout must be valid, problems: " + (scan == null ? "null scan" : master.evaluate(scan).problems()));
        helper.assertTrue(scan.getPartsWithRole(ApparatusRole.REFORMATION_STILL).size() == 1
                        && scan.getPartsWithRole(ApparatusRole.FLUX_COIL).size() == 1
                        && scan.getPartsWithRole(ApparatusRole.CRYSTALLIZER).size() == 1
                        && scan.getPartsWithRole(ApparatusRole.COLLECTOR).size() == 1,
                "Preview layout must contain one still, flux coil, crystallizer and collector");
        helper.assertTrue(ReformationStillBlockEntity.findReformationMaster(helper.getLevel(), helper.absolutePos(CRYSTALLIZER_POS)) == master,
                "Crystallizer in the preview layout must resolve to the reformation master");

        setTarget(helper, SulfurAspect.UMBRAL);
        ApparatusHudSnapshot hud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(CRYSTALLIZER_POS));
        helper.assertTrue(hud.valid(), "HUD snapshot for a valid reformation crystallizer must be valid");
        helper.assertTrue(hud.part().status().isPresent()
                        && hasTranslationKey(hud.part().status().get(), "theurgy.apparatus.reformation.status.target"),
                "HUD must show the target aspect row, got " + hud.part().status());
        boolean diagnosticShowsTarget = ApparatusDiagnostics.describe(helper.getLevel(), helper.absolutePos(STILL_POS)).stream()
                .anyMatch(line -> hasTranslationKey(line, "theurgy.apparatus.reformation.status.target"));
        helper.assertTrue(diagnosticShowsTarget, "Diagnostics must show the target aspect");

        // Clearing the target shows the hint in the HUD and diagnostics.
        setTarget(helper, null);
        ApparatusHudSnapshot clearedHud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(CRYSTALLIZER_POS));
        helper.assertTrue(clearedHud.part().status().isPresent()
                        && hasTranslationKey(clearedHud.part().status().get(), "theurgy.apparatus.reformation.status.no_target"),
                "HUD must show the no-target status after clearing, got " + clearedHud.part().status());
        helper.assertTrue("theurgy.apparatus.reformation.blocked.no_target".equals(blockerKey(master)),
                "Blocker must explain the missing target");
        helper.succeed();
    }
}
