// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.collector.CollectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.fermenter.FermentationConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.fermenter.FermentationJob;
import com.klikli_dev.theurgy.content.apparatus.multiblock.fermenter.FermenterBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.fermenter.FermenterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionGroups;
import com.klikli_dev.theurgy.content.apparatus.multiblock.steamengine.SteamEngineBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.steamengine.SteamEngineBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.tank.TankBlockEntity;
import com.klikli_dev.theurgy.content.principle.IncubationSignature;
import com.klikli_dev.theurgy.content.principle.MercuryTier;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.principle.SaltDomain;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import com.klikli_dev.theurgy.content.recipe.MatterFermentationRecipe;
import com.klikli_dev.theurgy.content.recipe.MercuryExtractionRecipe;
import com.klikli_dev.theurgy.content.recipe.SaltExtractionRecipe;
import com.klikli_dev.theurgy.content.recipe.SignatureIncubationRecipe;
import com.klikli_dev.theurgy.content.recipe.SulfurExtractionRecipe;
import com.klikli_dev.theurgy.recipe.TheurgyRecipeManager;
import com.klikli_dev.theurgy.registry.BlockRegistry;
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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;

import java.util.List;
import java.util.Optional;

import static com.klikli_dev.theurgy.gametest.MotionTestSupport.belt;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.clearBelts;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.fillSteam;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.pulley;

/**
 * Game tests for the Fermenter multiblock apparatus, covering recipes, balance invariants,
 * motion gating, water/collector backpressure, breakage drops, save/load, master handover,
 * and player interaction.
 */
public class FermenterGameTests {

    private static final BlockPos TANK_POS = new BlockPos(0, 2, 2);
    private static final BlockPos PIPE_1 = new BlockPos(1, 2, 2);
    private static final BlockPos PIPE_2 = new BlockPos(2, 2, 2);
    private static final BlockPos PIPE_3 = new BlockPos(3, 2, 2);
    private static final BlockPos FERMENTER_POS = new BlockPos(1, 2, 1);
    private static final BlockPos FERMENTER2_POS = new BlockPos(3, 2, 1);
    private static final BlockPos FERMENTER_LOWER_POS = new BlockPos(1, 1, 1);
    private static final BlockPos GRINDER_POS = new BlockPos(2, 2, 3);
    private static final BlockPos COLLECTOR_POS = new BlockPos(4, 2, 2);

    // Separate steam plant driving the grinder via a drive belt on the grinder's local NORTH (world EAST) pulley face.
    private static final BlockPos STEAM_ENGINE_POS = new BlockPos(6, 2, 3);
    private static final BlockPos STEAM_PIPE_POS = new BlockPos(6, 2, 2);
    private static final BlockPos STEAM_TANK_POS = new BlockPos(6, 2, 1);

    private static void buildRig(GameTestHelper helper, boolean withMotion, boolean withSecondFermenter) {
        helper.setBlock(TANK_POS, BlockRegistry.TANK.get());
        helper.setBlock(PIPE_1, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(PIPE_2, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(PIPE_3, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(FERMENTER_POS, BlockRegistry.FERMENTER.get().defaultBlockState().setValue(FermenterBlock.FACING, Direction.NORTH));
        // Grinder connects to pipes on its local EAST/WEST faces; facing EAST points local WEST north to PIPE_2.
        helper.setBlock(GRINDER_POS, BlockRegistry.GRINDER.get().defaultBlockState().setValue(GrinderBlock.FACING, Direction.EAST));
        helper.setBlock(COLLECTOR_POS, BlockRegistry.COLLECTOR.get());
        if (withSecondFermenter) {
            helper.setBlock(FERMENTER2_POS, BlockRegistry.FERMENTER.get().defaultBlockState().setValue(FermenterBlock.FACING, Direction.NORTH));
        }
        if (withMotion) {
            helper.setBlock(STEAM_TANK_POS, BlockRegistry.TANK.get());
            helper.setBlock(STEAM_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
            // Steam engine facing EAST puts its local SOUTH pulley socket on world WEST facing the grinder.
            helper.setBlock(STEAM_ENGINE_POS, BlockRegistry.STEAM_ENGINE.get().defaultBlockState().setValue(SteamEngineBlock.FACING, Direction.EAST));
            pulley(helper, STEAM_ENGINE_POS, Direction.WEST);
            pulley(helper, GRINDER_POS, Direction.EAST);
            belt(helper, STEAM_ENGINE_POS.west(), GRINDER_POS.east());
            fillSteam(helper, STEAM_TANK_POS, 4000);
        }
    }

    private static void fillWater(GameTestHelper helper, int mb) {
        helper.getBlockEntity(TANK_POS, TankBlockEntity.class).tank.setFluid(new FluidStack(Fluids.WATER, mb));
    }

    private static void tickMotionAndRig(GameTestHelper helper, int ticks) {
        var level = helper.getLevel();
        for (int i = 0; i < ticks; i++) {
            if (level.getBlockEntity(helper.absolutePos(STEAM_ENGINE_POS)) instanceof SteamEngineBlockEntity engine) {
                SteamEngineBlockEntity.tickServer(level, engine.getBlockPos(), engine.getBlockState(), engine);
            }
            if (level.getBlockEntity(helper.absolutePos(FERMENTER_LOWER_POS)) instanceof FermenterBlockEntity lower) {
                lower.tickServer();
            }
            if (level.getBlockEntity(helper.absolutePos(FERMENTER_POS)) instanceof FermenterBlockEntity f1) {
                f1.tickServer();
            }
            if (level.getBlockEntity(helper.absolutePos(FERMENTER2_POS)) instanceof FermenterBlockEntity f2) {
                f2.tickServer();
            }
            MotionGroups.tick(level);
        }
    }

    private static void tickFermentersOnly(GameTestHelper helper, int ticks) {
        var level = helper.getLevel();
        for (int i = 0; i < ticks; i++) {
            if (level.getBlockEntity(helper.absolutePos(FERMENTER_LOWER_POS)) instanceof FermenterBlockEntity lower) {
                lower.tickServer();
            }
            if (level.getBlockEntity(helper.absolutePos(FERMENTER_POS)) instanceof FermenterBlockEntity f1) {
                f1.tickServer();
            }
            if (level.getBlockEntity(helper.absolutePos(FERMENTER2_POS)) instanceof FermenterBlockEntity f2) {
                f2.tickServer();
            }
        }
    }

    private static int collectedMatter(GameTestHelper helper) {
        CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
        int total = 0;
        for (int i = 0; i < collector.output.size(); i++) {
            ItemStack s = ItemUtil.getStack(collector.output, i);
            if (s.is(ItemRegistry.FERMENTED_MATTER.get())) {
                total += s.getCount();
            }
        }
        return total;
    }

    private static void fillCollectorFull(GameTestHelper helper, Item filler) {
        CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
        for (int i = 0; i < collector.output.size(); i++) {
            ItemStack stack = new ItemStack(filler, filler.getDefaultMaxStackSize());
            collector.output.set(i, ItemResource.of(stack), stack.getCount());
        }
    }

    private static int droppedCount(GameTestHelper helper, Item item) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        AABB box = new AABB(origin.offset(-2, -2, -2).getCenter(), origin.offset(8, 6, 8).getCenter());
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, box).stream()
                .filter(e -> e.getItem().is(item))
                .mapToInt(e -> e.getItem().getCount())
                .sum();
    }

    private static String blockerKey(Optional<Component> blocker) {
        if (blocker.isEmpty()) {
            return "";
        }
        if (blocker.get().getContents() instanceof TranslatableContents tc) {
            return tc.getKey();
        }
        return blocker.get().getString();
    }

    // 1. All loaded matter_fermentation recipes resolve cleanly.
    public static void allRecipesResolve(GameTestHelper helper) {
        Level level = helper.getLevel();
        var recipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.MATTER_FERMENTATION.get(), level);
        helper.assertTrue(!recipes.isEmpty(), "Expected loaded matter_fermentation recipes");
        for (RecipeHolder<MatterFermentationRecipe> holder : recipes) {
            MatterFermentationRecipe r = holder.value();
            helper.assertTrue(r.sizedIngredient().ingredient().items().findAny().isPresent(),
                    "Recipe " + holder.id().identifier() + " ingredient must resolve to at least one item");
            helper.assertTrue(r.getIngredientCount() > 0,
                    "Recipe " + holder.id().identifier() + " ingredient count must be > 0");
            helper.assertTrue(r.getWaterAmount() > 0,
                    "Recipe " + holder.id().identifier() + " water amount must be > 0");
            helper.assertTrue(r.getTime() > 0,
                    "Recipe " + holder.id().identifier() + " time must be > 0");
            ItemStack out = r.getResultItem(level.registryAccess());
            helper.assertTrue(out.is(ItemRegistry.FERMENTED_MATTER.get()) && out.getCount() > 0,
                    "Recipe " + holder.id().identifier() + " must output fermented_matter, got " + out);
        }
        helper.succeed();
    }

    // 2. End-to-end grind -> ferment -> collector run with water consumed.
    public static void endToEndRun(GameTestHelper helper) {
        buildRig(helper, true, false);
        fillWater(helper, 1000);
        FermenterBlockEntity fermenter = helper.getBlockEntity(FERMENTER_POS, FermenterBlockEntity.class);
        fermenter.input.set(0, ItemResource.of(new ItemStack(Items.APPLE, 1)), 1);

        // Settle motion then run full pipeline (base 400 ticks + buffer)
        tickMotionAndRig(helper, 430);

        helper.assertTrue(collectedMatter(helper) == 1,
                "Expected 1 fermented_matter in collector, got " + collectedMatter(helper));
        int waterLeft = helper.getBlockEntity(TANK_POS, TankBlockEntity.class).tank.getFluidAmount();
        helper.assertTrue(waterLeft == 1000 - FermentationConstants.DEFAULT_WATER_AMOUNT,
                "Expected " + (1000 - FermentationConstants.DEFAULT_WATER_AMOUNT) + " mB water left, got " + waterLeft);
        helper.assertTrue(ItemUtil.getStack(fermenter.input, 0).isEmpty(), "Input should be consumed");
        helper.succeed();
    }

    // 3. Fermenting first gives ~2x Fermentative Sulfur or Crude Mercury and never less than direct extraction.
    public static void yieldComparisonAgainstDirect(GameTestHelper helper) {
        Level level = helper.getLevel();
        var access = level.registryAccess();
        var fermRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.MATTER_FERMENTATION.get(), level);
        var sulfurRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SULFUR_EXTRACTION.get(), level);
        var mercuryRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.MERCURY_EXTRACTION.get(), level);

        ItemStack fmStack = new ItemStack(ItemRegistry.FERMENTED_MATTER.get(), 1);
        int fmSulfur = sulfurRecipes.stream()
                .filter(h -> h.value().getIngredient().test(fmStack))
                .mapToInt(h -> h.value().getResultItems(access).stream()
                        .filter(s -> PrincipleLookup.sulfurOf(s).map(a -> a == SulfurAspect.FERMENTATIVE).orElse(false))
                        .mapToInt(ItemStack::getCount).sum())
                .findFirst().orElse(0);
        int fmMercury = mercuryRecipes.stream()
                .filter(h -> h.value().getIngredient().ingredient().test(fmStack))
                .mapToInt(h -> h.value().getResultItem(access).getCount())
                .findFirst().orElse(0);

        helper.assertTrue(fmSulfur == FermentationConstants.FERMENTED_MATTER_SULFUR_YIELD,
                "Expected fermented_matter -> " + FermentationConstants.FERMENTED_MATTER_SULFUR_YIELD + " fermentative_sulfur, got " + fmSulfur);
        helper.assertTrue(fmMercury == FermentationConstants.FERMENTED_MATTER_MERCURY_YIELD,
                "Expected fermented_matter -> " + FermentationConstants.FERMENTED_MATTER_MERCURY_YIELD + " crude_mercury, got " + fmMercury);

        for (RecipeHolder<MatterFermentationRecipe> holder : fermRecipes) {
            MatterFermentationRecipe fr = holder.value();
            ItemStack sample = fr.sizedIngredient().ingredient().items().findFirst().orElseThrow().value().getDefaultInstance();
            double fmPerInput = (double) fr.getResultItem(access).getCount() / fr.getIngredientCount();

            double fermSulfurPerInput = fmPerInput * fmSulfur;
            double fermMercuryPerInput = fmPerInput * fmMercury;

            for (RecipeHolder<SulfurExtractionRecipe> sh : sulfurRecipes) {
                if (sh.value().getIngredient().test(sample)) {
                    double directSulfur = sh.value().getResultItems(access).stream()
                            .filter(s -> PrincipleLookup.sulfurOf(s).map(a -> a == SulfurAspect.FERMENTATIVE).orElse(false))
                            .mapToInt(ItemStack::getCount).sum() / (double) Math.max(1, sh.value().getIngredientCount());
                    if (directSulfur > 0) {
                        helper.assertTrue(fermSulfurPerInput + 1e-9 >= directSulfur,
                                "Fermentation must never yield less fermentative sulfur than direct extraction for " + sample
                                        + " (ferm=" + fermSulfurPerInput + ", direct=" + directSulfur + ")");
                    }
                }
            }
            for (RecipeHolder<MercuryExtractionRecipe> mh : mercuryRecipes) {
                if (mh.value().getIngredient().ingredient().test(sample)) {
                    double directMercury = (double) mh.value().getResultItem(access).getCount() / mh.value().getIngredientCount();
                    if (directMercury > 0) {
                        helper.assertTrue(fermMercuryPerInput >= directMercury,
                                "Fermentation must never yield less crude mercury than direct extraction for " + sample
                                        + " (ferm=" + fermMercuryPerInput + ", direct=" + directMercury + ")");
                    }
                }
            }
        }
        helper.succeed();
    }

    // 4. No organic signature_incubation recipe can self-multiply using 100% yield, fermentation, calcination, and digestion.
    public static void noSelfMultiplication(GameTestHelper helper) {
        Level level = helper.getLevel();
        var access = level.registryAccess();
        var sigRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SIGNATURE_INCUBATION.get(), level);
        var fermRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.MATTER_FERMENTATION.get(), level);
        var sulfurRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SULFUR_EXTRACTION.get(), level);
        var mercuryRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.MERCURY_EXTRACTION.get(), level);
        var saltRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SALT_EXTRACTION.get(), level);

        ItemStack fmStack = new ItemStack(ItemRegistry.FERMENTED_MATTER.get(), 1);
        double fmSulfur = sulfurRecipes.stream()
                .filter(h -> h.value().getIngredient().test(fmStack))
                .mapToDouble(h -> h.value().getResultItems(access).stream()
                        .filter(s -> PrincipleLookup.sulfurOf(s).map(a -> a == SulfurAspect.FERMENTATIVE).orElse(false))
                        .mapToInt(ItemStack::getCount).sum())
                .findFirst().orElse(0.0);
        double fmMercury = mercuryRecipes.stream()
                .filter(h -> h.value().getIngredient().ingredient().test(fmStack))
                .mapToDouble(h -> h.value().getResultItem(access).getCount())
                .findFirst().orElse(0.0);

        for (RecipeHolder<SignatureIncubationRecipe> sigHolder : sigRecipes) {
            ItemStack product = sigHolder.value().getResultItem(access);
            Optional<RecipeHolder<MatterFermentationRecipe>> fermOpt = fermRecipes.stream()
                    .filter(h -> h.value().sizedIngredient().ingredient().test(product))
                    .findFirst();
            if (fermOpt.isEmpty()) {
                continue;
            }
            IncubationSignature sig = sigHolder.value().signature();
            MatterFermentationRecipe fr = fermOpt.get().value();
            double fmPerItem = (double) fr.getResultItem(access).getCount() / fr.getIngredientCount();

            double sulfurPerItem = fmPerItem * fmSulfur;
            double mercuryPerItem = fmPerItem * fmMercury;
            double saltPerItem = 0.0;
            for (RecipeHolder<SaltExtractionRecipe> sh : saltRecipes) {
                if (sh.value().sizedIngredient().ingredient().test(product)) {
                    ItemStack out = sh.value().getResultItem(access);
                    if (PrincipleLookup.saltOf(out).map(d -> d == sig.salt()).orElse(false)) {
                        saltPerItem = Math.max(saltPerItem, (double) out.getCount() / sh.value().getIngredientCount());
                    }
                }
            }

            // Compute minimum input items required to recreate 1 product at 100% incubation yield.
            double fermSulfurNeeded = sig.aspects().getOrDefault(SulfurAspect.FERMENTATIVE, 0);
            double crudeMercNeeded = sig.mercury() == MercuryTier.CRUDE ? 1.0 : 0.0;
            double saltNeeded = 1.0;

            double inputCost = 0.0;
            if (fermSulfurNeeded > 0 && sulfurPerItem > 0) {
                inputCost += fermSulfurNeeded / sulfurPerItem;
            }
            if (crudeMercNeeded > 0 && mercuryPerItem > 0) {
                inputCost += crudeMercNeeded / mercuryPerItem;
            }
            if (saltNeeded > 0 && saltPerItem > 0) {
                inputCost += saltNeeded / saltPerItem;
            }
            helper.assertTrue(inputCost > 1.0,
                    "Self-multiplication loop detected for " + product + ": inputCost=" + inputCost);
        }
        helper.succeed();
    }

    // 5. Without motion, grinder does not grind and blocker reports no_motion.
    public static void noMotionBlocked(GameTestHelper helper) {
        buildRig(helper, false, false);
        fillWater(helper, 1000);
        FermenterBlockEntity fermenter = helper.getBlockEntity(FERMENTER_POS, FermenterBlockEntity.class);
        fermenter.input.set(0, ItemResource.of(new ItemStack(Items.APPLE, 1)), 1);

        tickFermentersOnly(helper, 40);

        helper.assertTrue(collectedMatter(helper) == 0, "Should not produce output without motion");
        helper.assertTrue(ItemUtil.getStack(fermenter.input, 0).getCount() == 1, "Input should remain waiting");
        ApparatusNetwork scan = fermenter.getLastScan();
        helper.assertTrue(scan != null, "Expected valid network scan");
        String key = blockerKey(fermenter.computeBlocker(scan, null));
        helper.assertTrue("theurgy.apparatus.fermentation.blocked.no_motion".equals(key),
                "Expected no_motion blocker, got " + key);
        helper.succeed();
    }

    // 6. Motion lost during grinding pauses grinding and keeps the ingredient intact.
    public static void motionLostDuringGrinding(GameTestHelper helper) {
        buildRig(helper, true, false);
        fillWater(helper, 1000);
        GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
        grinder.input.set(0, ItemResource.of(new ItemStack(Items.APPLE, 1)), 1);

        tickMotionAndRig(helper, 20);
        // Remove belt to cut motion mid-grinding; settle MotionGroups once so stale ratio clears.
        helper.assertTrue(grinder.getProgress() > 0, "Expected grinding to start with motion");
        clearBelts(helper);
        MotionGroups.tick(helper.getLevel());
        double progressBefore = grinder.getProgress();
        tickMotionAndRig(helper, 30);

        helper.assertTrue(grinder.getProgress() == progressBefore,
                "Expected grinding progress to pause without motion (before=" + progressBefore + ", after=" + grinder.getProgress() + ")");
        helper.assertTrue(ItemUtil.getStack(grinder.input, 0).getCount() == 1, "Ingredient must remain in grinder");
        helper.assertTrue(collectedMatter(helper) == 0, "Must not finish without motion");
        helper.succeed();
    }

    // 7. Motion lost during fermenting STILL finishes the in-flight fermentation job.
    public static void motionLostDuringFermenting(GameTestHelper helper) {
        buildRig(helper, true, false);
        fillWater(helper, 1000);
        FermenterBlockEntity fermenter = helper.getBlockEntity(FERMENTER_POS, FermenterBlockEntity.class);
        fermenter.setJob(null);
        fermenter.input.set(0, ItemResource.of(new ItemStack(Items.APPLE, 1)), 1);

        // Run until the item has passed grinding and entered FERMENTING on the fermenter
        tickMotionAndRig(helper, 120);
        helper.assertTrue(fermenter.hasActiveJob(), "Expected job to be fermenting");

        // Cut motion completely
        clearBelts(helper);
        tickMotionAndRig(helper, 350);

        helper.assertTrue(collectedMatter(helper) == 1, "In-flight fermentation must finish without motion");
        helper.succeed();
    }

    // 8. Dry tank refuses to start and reports no_water.
    public static void dryBlocked(GameTestHelper helper) {
        buildRig(helper, true, false);
        fillWater(helper, 50); // less than 250 mB
        FermenterBlockEntity fermenter = helper.getBlockEntity(FERMENTER_POS, FermenterBlockEntity.class);
        fermenter.input.set(0, ItemResource.of(new ItemStack(Items.APPLE, 1)), 1);

        tickMotionAndRig(helper, 40);

        helper.assertTrue(collectedMatter(helper) == 0, "Should not ferment without enough water");
        helper.assertTrue(ItemUtil.getStack(fermenter.input, 0).getCount() == 1, "Input should not be consumed while dry");
        ApparatusNetwork scan = fermenter.getLastScan();
        helper.assertTrue(scan != null, "Expected valid network scan");
        String key = blockerKey(fermenter.computeBlocker(scan, null));
        helper.assertTrue("theurgy.apparatus.fermentation.blocked.no_water".equals(key),
                "Expected no_water blocker, got " + key);
        helper.succeed();
    }

    // 9. Full collector refuses to start and reports collector_full.
    public static void fullCollectorBlocked(GameTestHelper helper) {
        buildRig(helper, true, false);
        fillWater(helper, 1000);
        fillCollectorFull(helper, Items.COBBLESTONE);
        FermenterBlockEntity fermenter = helper.getBlockEntity(FERMENTER_POS, FermenterBlockEntity.class);
        fermenter.input.set(0, ItemResource.of(new ItemStack(Items.APPLE, 1)), 1);

        tickMotionAndRig(helper, 40);

        helper.assertTrue(ItemUtil.getStack(fermenter.input, 0).getCount() == 1, "Input should wait when collector is full");
        ApparatusNetwork scan = fermenter.getLastScan();
        helper.assertTrue(scan != null, "Expected valid network scan");
        String key = blockerKey(fermenter.computeBlocker(scan, null));
        helper.assertTrue("theurgy.apparatus.fermentation.blocked.collector_full".equals(key),
                "Expected collector_full blocker, got " + key);
        helper.succeed();
    }

    // 10. Two finished jobs with room for only one: first deposits, second waits with collector_full.
    public static void twoFinishedJobsSpaceForOne(GameTestHelper helper) {
        buildRig(helper, true, true);
        fillWater(helper, 1000);
        CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
        for (int i = 0; i < collector.output.size() - 1; i++) {
            ItemStack cobble = new ItemStack(Items.COBBLESTONE, 64);
            collector.output.set(i, ItemResource.of(cobble), 64);
        }
        // Last slot holds 63 fermented_matter -> room for exactly 1 more
        ItemStack fm = new ItemStack(ItemRegistry.FERMENTED_MATTER.get(), 63);
        collector.output.set(collector.output.size() - 1, ItemResource.of(fm), 63);

        FermenterBlockEntity f1 = helper.getBlockEntity(FERMENTER_POS, FermenterBlockEntity.class);
        FermenterBlockEntity f2 = helper.getBlockEntity(FERMENTER2_POS, FermenterBlockEntity.class);
        tickMotionAndRig(helper, 5);

        ItemStack out = new ItemStack(ItemRegistry.FERMENTED_MATTER.get(), 1);
        f1.setJob(new FermentationJob(new ItemStack(Items.APPLE, 1), out.copy(), FermentationJob.Stage.DONE, 320, 320));
        f2.setJob(new FermentationJob(new ItemStack(Items.APPLE, 1), out.copy(), FermentationJob.Stage.DONE, 320, 320));

        tickMotionAndRig(helper, 5);

        helper.assertTrue(collectedMatter(helper) == 64, "Expected exactly 64 fermented_matter in collector");
        int remaining = (f1.hasActiveJob() ? 1 : 0) + (f2.hasActiveJob() ? 1 : 0);
        helper.assertTrue(remaining == 1, "Expected 1 job still waiting for space, got " + remaining);
        FermenterBlockEntity master = f1.getMasterFermenter();
        helper.assertTrue(master != null && master.getLastScan() != null, "Expected valid master");
        String key = blockerKey(master.computeBlocker(master.getLastScan(), null));
        helper.assertTrue("theurgy.apparatus.fermentation.blocked.collector_full".equals(key),
                "Expected collector_full blocker, got " + key);
        helper.succeed();
    }

    // 11. Breaking fermenter mid-fermentation drops exact ingredient.
    public static void breakFermenterMidJob(GameTestHelper helper) {
        buildRig(helper, true, false);
        fillWater(helper, 1000);
        FermenterBlockEntity fermenter = helper.getBlockEntity(FERMENTER_POS, FermenterBlockEntity.class);
        fermenter.input.set(0, ItemResource.of(new ItemStack(Items.APPLE, 1)), 1);

        tickMotionAndRig(helper, 120);
        helper.assertTrue(fermenter.hasActiveJob(), "Expected fermenter to hold an in-flight job");

        helper.getLevel().setBlock(helper.absolutePos(FERMENTER_POS), Blocks.AIR.defaultBlockState(), 3);
        helper.assertTrue(droppedCount(helper, Items.APPLE) == 1,
                "Expected 1 apple dropped when breaking fermenter mid-job, got " + droppedCount(helper, Items.APPLE));
        helper.succeed();
    }

    // 12. Breaking grinder mid-grinding drops exact ingredient.
    public static void breakGrinderMidJob(GameTestHelper helper) {
        buildRig(helper, true, false);
        fillWater(helper, 1000);
        GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
        grinder.input.set(0, ItemResource.of(new ItemStack(Items.APPLE, 1)), 1);

        tickMotionAndRig(helper, 20);
        helper.assertTrue(grinder.getProgress() > 0, "Expected grinder to be actively grinding");

        helper.getLevel().setBlock(helper.absolutePos(GRINDER_POS), Blocks.AIR.defaultBlockState(), 3);
        helper.assertTrue(droppedCount(helper, Items.APPLE) == 1,
                "Expected 1 apple dropped when breaking grinder mid-job, got " + droppedCount(helper, Items.APPLE));
        helper.succeed();
    }

    // 13. Save/load round-trip preserves state in waiting input, grinding, ground, and fermenting stages.
    public static void saveLoadEachStage(GameTestHelper helper) {
        buildRig(helper, true, false);
        fillWater(helper, 1000);
        var registries = helper.getLevel().registryAccess();

        // Fermenter waiting input + fermenting job
        FermenterBlockEntity fermenter = helper.getBlockEntity(FERMENTER_POS, FermenterBlockEntity.class);
        fermenter.input.set(0, ItemResource.of(new ItemStack(Items.CARROT, 3)), 3);
        FermentationJob savedJob = FermentationJob.create(new ItemStack(Items.APPLE, 1),
                new ItemStack(ItemRegistry.FERMENTED_MATTER.get(), 1), 320);
        savedJob.progress = 150;
        fermenter.setJob(savedJob);

        TagValueOutput fout = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        fermenter.saveWithFullMetadata(fout);
        CompoundTag ftag = fout.buildResult();

        FermenterBlockEntity fLoaded = new FermenterBlockEntity(helper.absolutePos(FERMENTER_POS), fermenter.getBlockState());
        fLoaded.setLevel(helper.getLevel());
        fLoaded.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, ftag));
        helper.assertTrue(ItemUtil.getStack(fLoaded.input, 0).getCount() == 3, "Saved input count must match");
        helper.assertTrue(fLoaded.getJob() != null && fLoaded.getJob().progress == 150, "Saved job progress must match");
        helper.assertTrue(fLoaded.getJob().ingredient.is(Items.APPLE), "Saved job ingredient must match");

        // Grinder input + ground + progress
        GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
        grinder.input.set(0, ItemResource.of(new ItemStack(Items.WHEAT, 2)), 2);
        grinder.ground.set(0, ItemResource.of(new ItemStack(Items.APPLE, 1)), 1);
        TagValueOutput gout = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        grinder.saveWithFullMetadata(gout);
        CompoundTag gtag = gout.buildResult();

        GrinderBlockEntity gLoaded = new GrinderBlockEntity(helper.absolutePos(GRINDER_POS), grinder.getBlockState());
        gLoaded.setLevel(helper.getLevel());
        gLoaded.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, gtag));
        helper.assertTrue(ItemUtil.getStack(gLoaded.input, 0).getCount() == 2, "Saved grinder input must match");
        helper.assertTrue(gLoaded.getGround().is(Items.APPLE), "Saved grinder ground must match");
        helper.succeed();
    }

    // 14. Extra fermenters run jobs in parallel.
    public static void parallelFermenters(GameTestHelper helper) {
        buildRig(helper, true, true);
        fillWater(helper, 2000);
        FermenterBlockEntity f1 = helper.getBlockEntity(FERMENTER_POS, FermenterBlockEntity.class);
        FermenterBlockEntity f2 = helper.getBlockEntity(FERMENTER2_POS, FermenterBlockEntity.class);
        f1.input.set(0, ItemResource.of(new ItemStack(Items.APPLE, 2)), 2);

        tickMotionAndRig(helper, 220);

        helper.assertTrue(f1.hasActiveJob() && f2.hasActiveJob(),
                "Expected both fermenters to hold parallel jobs (f1=" + f1.hasActiveJob() + ", f2=" + f2.hasActiveJob() + ")");

        tickMotionAndRig(helper, 350);
        helper.assertTrue(collectedMatter(helper) == 2,
                "Expected 2 fermented_matter from parallel fermenters, got " + collectedMatter(helper));
        helper.succeed();
    }

    // 15. Adding a new lower-position master hands over input without losing state or jobs.
    public static void lowerPositionMasterHandover(GameTestHelper helper) {
        buildRig(helper, true, false);
        fillWater(helper, 1000);
        FermenterBlockEntity upper = helper.getBlockEntity(FERMENTER_POS, FermenterBlockEntity.class);
        upper.input.set(0, ItemResource.of(new ItemStack(Items.APPLE, 2)), 2);
        upper.setJob(FermentationJob.create(new ItemStack(Items.CARROT, 1),
                new ItemStack(ItemRegistry.FERMENTED_MATTER.get(), 1), 320));

        // Place a new fermenter directly below (lower BlockPos -> becomes new master)
        helper.setBlock(FERMENTER_LOWER_POS, BlockRegistry.FERMENTER.get().defaultBlockState().setValue(FermenterBlock.FACING, Direction.NORTH));
        helper.setBlock(PIPE_1.below(), BlockRegistry.BRASS_PIPE.get());
        tickMotionAndRig(helper, 5);

        FermenterBlockEntity lower = helper.getBlockEntity(FERMENTER_LOWER_POS, FermenterBlockEntity.class);
        GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
        helper.assertTrue(lower.getMasterFermenter() == lower, "Lower fermenter should become master");
        helper.assertTrue(upper.hasActiveJob(), "Upper fermenter must keep its in-flight job after handover");
        int totalInput = ItemUtil.getStack(lower.input, 0).getCount()
                + ItemUtil.getStack(upper.input, 0).getCount()
                + ItemUtil.getStack(grinder.input, 0).getCount()
                + grinder.getGround().getCount();
        helper.assertTrue(totalInput == 2, "Expected 2 apples preserved across handover, got " + totalInput);
        helper.succeed();
    }

    // 16. Unknown item is refused on right-click and not consumed.
    public static void unknownItemRefused(GameTestHelper helper) {
        buildRig(helper, true, false);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stone = new ItemStack(Items.COBBLESTONE, 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, stone);

        var pos = helper.absolutePos(FERMENTER_POS);
        var state = helper.getLevel().getBlockState(pos);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
        state.useItemOn(stone, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);

        FermenterBlockEntity fermenter = helper.getBlockEntity(FERMENTER_POS, FermenterBlockEntity.class);
        helper.assertTrue(ItemUtil.getStack(fermenter.input, 0).isEmpty(), "Unknown item must not enter fermenter");
        helper.succeed();
    }

    // 17. Right-click inserts a valid item and empty-hand right-click retrieves it (including stranded non-master input).
    public static void rightClickInsertAndRetrieve(GameTestHelper helper) {
        buildRig(helper, true, false);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pos = helper.absolutePos(FERMENTER_POS);
        var state = helper.getLevel().getBlockState(pos);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);

        ItemStack apple = new ItemStack(Items.APPLE, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, apple);
        state.useItemOn(apple, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);

        FermenterBlockEntity fermenter = helper.getBlockEntity(FERMENTER_POS, FermenterBlockEntity.class);
        helper.assertTrue(ItemUtil.getStack(fermenter.input, 0).getCount() == 2,
                "Expected 2 apples inserted via right-click");

        // Retrieve with empty hand
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        state.useWithoutItem(helper.getLevel(), player, hit);
        helper.assertTrue(ItemUtil.getStack(fermenter.input, 0).isEmpty(),
                "Expected fermenter input to be empty after right-click retrieve");
        helper.assertTrue(player.getInventory().countItem(Items.APPLE) == 2,
                "Expected player to receive 2 apples back");
        helper.succeed();
    }

    // 18. Non-master ACTIVE state must not flip on every tick while the master is driving a running job.
    public static void nonMasterActiveStable(GameTestHelper helper) {
        buildRig(helper, true, true);
        fillWater(helper, 2000);
        FermenterBlockEntity f1 = helper.getBlockEntity(FERMENTER_POS, FermenterBlockEntity.class);
        FermenterBlockEntity f2 = helper.getBlockEntity(FERMENTER2_POS, FermenterBlockEntity.class);
        tickMotionAndRig(helper, 5);

        ItemStack out = new ItemStack(ItemRegistry.FERMENTED_MATTER.get(), 1);
        f1.setJob(FermentationJob.create(new ItemStack(Items.APPLE, 1), out.copy(), 200));
        f2.setJob(FermentationJob.create(new ItemStack(Items.APPLE, 1), out.copy(), 200));
        // Let master set both active once.
        f1.tickServer();
        f2.tickServer();
        helper.assertTrue(f2.getBlockState().getValue(FermenterBlock.ACTIVE), "Non-master fermenter should be active");

        int flips = 0;
        boolean prev = f2.getBlockState().getValue(FermenterBlock.ACTIVE);
        for (int i = 0; i < 20; i++) {
            f2.tickServer();
            boolean afterNonMaster = f2.getBlockState().getValue(FermenterBlock.ACTIVE);
            if (afterNonMaster != prev) {
                flips++;
                prev = afterNonMaster;
            }
            f1.tickServer();
            boolean afterMaster = f2.getBlockState().getValue(FermenterBlock.ACTIVE);
            if (afterMaster != prev) {
                flips++;
                prev = afterMaster;
            }
        }
        helper.assertTrue(flips == 0, "Expected 0 ACTIVE flips on running non-master fermenter, got " + flips);
        helper.succeed();
    }

    // 19. Disconnecting a non-master fermenter deactivates it.
    public static void disconnectedNonMasterGoesInactive(GameTestHelper helper) {
        buildRig(helper, true, true);
        fillWater(helper, 2000);
        FermenterBlockEntity f1 = helper.getBlockEntity(FERMENTER_POS, FermenterBlockEntity.class);
        FermenterBlockEntity f2 = helper.getBlockEntity(FERMENTER2_POS, FermenterBlockEntity.class);
        tickMotionAndRig(helper, 5);

        ItemStack out = new ItemStack(ItemRegistry.FERMENTED_MATTER.get(), 1);
        f1.setJob(FermentationJob.create(new ItemStack(Items.APPLE, 1), out.copy(), 200));
        f2.setJob(FermentationJob.create(new ItemStack(Items.APPLE, 1), out.copy(), 200));
        f1.tickServer();
        f2.tickServer();
        helper.assertTrue(f2.getBlockState().getValue(FermenterBlock.ACTIVE), "Non-master should start active");

        // Disconnect f2 from the pipe network.
        helper.getLevel().setBlock(helper.absolutePos(PIPE_3), Blocks.AIR.defaultBlockState(), 3);
        f2.rescan();
        f2.tickServer();
        helper.assertTrue(!f2.getBlockState().getValue(FermenterBlock.ACTIVE),
                "Disconnected non-master fermenter must go inactive");
        helper.succeed();
    }

    private static double fermentedMatterPerItem(Level level, Item item) {
        var access = level.registryAccess();
        ItemStack stack = new ItemStack(item);
        return TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.MATTER_FERMENTATION.get(), level).stream()
                .filter(h -> h.value().sizedIngredient().ingredient().test(stack))
                .mapToDouble(h -> h.value().getResultItem(access).getCount() / (double) h.value().getIngredientCount())
                .findFirst().orElse(0.0);
    }

    private static double directFermentativeSulfurPerItem(Level level, Item item) {
        var access = level.registryAccess();
        ItemStack stack = new ItemStack(item);
        return TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SULFUR_EXTRACTION.get(), level).stream()
                .filter(h -> h.value().getIngredient().test(stack))
                .mapToDouble(h -> h.value().getResultItems(access).stream()
                        .filter(s -> PrincipleLookup.sulfurOf(s).map(a -> a == SulfurAspect.FERMENTATIVE).orElse(false))
                        .mapToInt(ItemStack::getCount).sum() / (double) h.value().getIngredientCount())
                .findFirst().orElse(0.0);
    }

    private static double saltPerItem(Level level, Item item) {
        var access = level.registryAccess();
        ItemStack stack = new ItemStack(item);
        return TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SALT_EXTRACTION.get(), level).stream()
                .filter(h -> h.value().sizedIngredient().ingredient().test(stack))
                .mapToDouble(h -> h.value().getResultItem(access).getCount() / (double) h.value().getIngredientCount())
                .findFirst().orElse(0.0);
    }

    // 20. Crafted items that multiply their inputs never gain fermented matter, fermentative sulfur, or salt over raw ingredients,
    //     fermenting gives 2x direct sulfur for all three, and pumpkin_seeds / wheat_seeds each match exactly one recipe.
    public static void craftedRatiosNoGain(GameTestHelper helper) {
        Level level = helper.getLevel();
        var fermRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.MATTER_FERMENTATION.get(), level);
        var sulfurRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SULFUR_EXTRACTION.get(), level);
        var saltRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SALT_EXTRACTION.get(), level);

        // Exactly one recipe matches pumpkin_seeds and wheat_seeds in each type.
        for (Item seed : List.of(Items.PUMPKIN_SEEDS, Items.WHEAT_SEEDS)) {
            ItemStack seedStack = new ItemStack(seed);
            long fermMatches = fermRecipes.stream().filter(h -> h.value().sizedIngredient().ingredient().test(seedStack)).count();
            long sulfurMatches = sulfurRecipes.stream().filter(h -> h.value().getIngredient().test(seedStack)).count();
            long saltMatches = saltRecipes.stream().filter(h -> h.value().sizedIngredient().ingredient().test(seedStack)).count();
            helper.assertTrue(fermMatches == 1, "Expected exactly 1 matter_fermentation recipe for " + seed + ", got " + fermMatches);
            helper.assertTrue(sulfurMatches == 1, "Expected exactly 1 sulfur_extraction recipe for " + seed + ", got " + sulfurMatches);
            helper.assertTrue(saltMatches == 1, "Expected exactly 1 salt_extraction recipe for " + seed + ", got " + saltMatches);
        }

        // Planks vs Log (1 log -> 4 planks)
        double planksFm = 4 * fermentedMatterPerItem(level, Items.OAK_PLANKS);
        double logFm = fermentedMatterPerItem(level, Items.OAK_LOG);
        double planksSulfur = 4 * directFermentativeSulfurPerItem(level, Items.OAK_PLANKS);
        double logSulfur = directFermentativeSulfurPerItem(level, Items.OAK_LOG);
        double planksSalt = 4 * saltPerItem(level, Items.OAK_PLANKS);
        double logSalt = saltPerItem(level, Items.OAK_LOG);
        helper.assertTrue(planksFm <= logFm + 1e-9, "4 planks FM (" + planksFm + ") > 1 log FM (" + logFm + ")");
        helper.assertTrue(planksSulfur <= logSulfur + 1e-9, "4 planks sulfur (" + planksSulfur + ") > 1 log sulfur (" + logSulfur + ")");
        helper.assertTrue(planksSalt <= logSalt + 1e-9, "4 planks salt (" + planksSalt + ") > 1 log salt (" + logSalt + ")");

        // Cookies vs 2 Wheat + 1 Cocoa Beans (2 wheat + 1 cocoa -> 8 cookies)
        double cookiesFm = 8 * fermentedMatterPerItem(level, Items.COOKIE);
        double cookieInputsFm = 2 * fermentedMatterPerItem(level, Items.WHEAT) + fermentedMatterPerItem(level, Items.COCOA_BEANS);
        double cookiesSulfur = 8 * directFermentativeSulfurPerItem(level, Items.COOKIE);
        double cookieInputsSulfur = 2 * directFermentativeSulfurPerItem(level, Items.WHEAT) + directFermentativeSulfurPerItem(level, Items.COCOA_BEANS);
        double cookiesSalt = 8 * saltPerItem(level, Items.COOKIE);
        double cookieInputsSalt = 2 * saltPerItem(level, Items.WHEAT) + saltPerItem(level, Items.COCOA_BEANS);
        helper.assertTrue(cookiesFm <= cookieInputsFm + 1e-9, "8 cookies FM (" + cookiesFm + ") > raw inputs FM (" + cookieInputsFm + ")");
        helper.assertTrue(cookiesSulfur <= cookieInputsSulfur + 1e-9, "8 cookies sulfur (" + cookiesSulfur + ") > raw inputs sulfur (" + cookieInputsSulfur + ")");
        helper.assertTrue(cookiesSalt <= cookieInputsSalt + 1e-9, "8 cookies salt (" + cookiesSalt + ") > raw inputs salt (" + cookieInputsSalt + ")");

        // Pumpkin Seeds vs Pumpkin (1 pumpkin -> 4 pumpkin seeds)
        double seedsFm = 4 * fermentedMatterPerItem(level, Items.PUMPKIN_SEEDS);
        double pumpkinFm = fermentedMatterPerItem(level, Items.PUMPKIN);
        double seedsSulfur = 4 * directFermentativeSulfurPerItem(level, Items.PUMPKIN_SEEDS);
        double pumpkinSulfur = directFermentativeSulfurPerItem(level, Items.PUMPKIN);
        double seedsSalt = 4 * saltPerItem(level, Items.PUMPKIN_SEEDS);
        double pumpkinSalt = saltPerItem(level, Items.PUMPKIN);
        helper.assertTrue(seedsFm <= pumpkinFm + 1e-9, "4 pumpkin seeds FM (" + seedsFm + ") > 1 pumpkin FM (" + pumpkinFm + ")");
        helper.assertTrue(seedsSulfur <= pumpkinSulfur + 1e-9, "4 pumpkin seeds sulfur (" + seedsSulfur + ") > 1 pumpkin sulfur (" + pumpkinSulfur + ")");
        helper.assertTrue(seedsSalt <= pumpkinSalt + 1e-9, "4 pumpkin seeds salt (" + seedsSalt + ") > 1 pumpkin salt (" + pumpkinSalt + ")");

        // Fermenting gives 2x direct sulfur for all three.
        for (Item item : List.of(Items.OAK_PLANKS, Items.COOKIE, Items.PUMPKIN_SEEDS)) {
            double fermSulfur = fermentedMatterPerItem(level, item) * FermentationConstants.FERMENTED_MATTER_SULFUR_YIELD;
            double directSulfur = directFermentativeSulfurPerItem(level, item);
            helper.assertTrue(Math.abs(fermSulfur - 2.0 * directSulfur) < 1e-9,
                    "Expected fermenting " + item + " to yield 2x direct sulfur (ferm=" + fermSulfur + ", direct=" + directSulfur + ")");
        }
        helper.succeed();
    }

    // 21. End-to-end batched planks (4 -> 1) and cookies (8 -> 3) in the fermenter.
    public static void batchedPlanksAndCookiesEndToEnd(GameTestHelper helper) {
        buildRig(helper, true, false);
        fillWater(helper, 1000);
        FermenterBlockEntity fermenter = helper.getBlockEntity(FERMENTER_POS, FermenterBlockEntity.class);

        // 4 oak planks -> 1 fermented_matter
        fermenter.input.set(0, ItemResource.of(new ItemStack(Items.OAK_PLANKS, 4)), 4);
        tickMotionAndRig(helper, 430);
        helper.assertTrue(collectedMatter(helper) == 1,
                "Expected 1 fermented_matter from 4 planks, got " + collectedMatter(helper));
        helper.assertTrue(ItemUtil.getStack(fermenter.input, 0).isEmpty(), "All 4 planks should be consumed");

        // 8 cookies -> 3 fermented_matter
        fermenter.input.set(0, ItemResource.of(new ItemStack(Items.COOKIE, 8)), 8);
        tickMotionAndRig(helper, 430);
        helper.assertTrue(collectedMatter(helper) == 4,
                "Expected 4 total fermented_matter (1 + 3 from 8 cookies), got " + collectedMatter(helper));
        helper.assertTrue(ItemUtil.getStack(fermenter.input, 0).isEmpty(), "All 8 cookies should be consumed");
        helper.succeed();
    }

    // 22. Partial batch of 3 planks does not start, loses nothing, reports not_enough_input, and can be retrieved.
    public static void partialPlanksBlockedAndRetrievable(GameTestHelper helper) {
        buildRig(helper, true, false);
        fillWater(helper, 1000);
        FermenterBlockEntity fermenter = helper.getBlockEntity(FERMENTER_POS, FermenterBlockEntity.class);
        fermenter.input.set(0, ItemResource.of(new ItemStack(Items.OAK_PLANKS, 3)), 3);

        tickMotionAndRig(helper, 40);

        helper.assertTrue(collectedMatter(helper) == 0, "3 planks must not produce fermented_matter");
        helper.assertTrue(!fermenter.hasActiveJob(), "3 planks must not start a fermentation job");
        helper.assertTrue(ItemUtil.getStack(fermenter.input, 0).getCount() == 3, "All 3 planks must remain in input");
        ApparatusNetwork scan = fermenter.getLastScan();
        helper.assertTrue(scan != null, "Expected valid network scan");
        String key = blockerKey(fermenter.computeBlocker(scan, null));
        helper.assertTrue("theurgy.apparatus.fermentation.blocked.not_enough_input".equals(key),
                "Expected not_enough_input blocker, got " + key);

        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pos = helper.absolutePos(FERMENTER_POS);
        var state = helper.getLevel().getBlockState(pos);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        state.useWithoutItem(helper.getLevel(), player, hit);
        helper.assertTrue(ItemUtil.getStack(fermenter.input, 0).isEmpty(), "Fermenter input should be empty after retrieval");
        helper.assertTrue(player.getInventory().countItem(Items.OAK_PLANKS) == 3, "Player must receive all 3 planks back");
        helper.succeed();
    }

    // 23. Hermetica placement/fermentation_apparatus preview layout is valid with its steam supply and pulleys.
    public static void previewLayoutValid(GameTestHelper helper) {
        BlockPos f = new BlockPos(1, 2, 0);
        BlockPos b = new BlockPos(6, 2, 0);
        BlockPos h = new BlockPos(6, 1, 0);
        BlockPos tFerm = new BlockPos(0, 2, 1);
        BlockPos p1 = new BlockPos(1, 2, 1);
        BlockPos p2 = new BlockPos(2, 2, 1);
        BlockPos p3 = new BlockPos(3, 2, 1);
        BlockPos c = new BlockPos(4, 2, 1);
        BlockPos pSteam = new BlockPos(6, 2, 1);
        BlockPos tSteam = new BlockPos(7, 2, 1);
        BlockPos g = new BlockPos(2, 2, 2);
        BlockPos q = new BlockPos(3, 2, 2);
        BlockPos pEng = new BlockPos(5, 2, 2);
        BlockPos e = new BlockPos(6, 2, 2);

        helper.setBlock(h, BlockRegistry.HEATER.get());
        helper.setBlock(b, BlockRegistry.BOILER.get());
        helper.setBlock(f, BlockRegistry.FERMENTER.get().defaultBlockState().setValue(FermenterBlock.FACING, Direction.NORTH));
        helper.setBlock(tFerm, BlockRegistry.TANK.get());
        helper.setBlock(p1, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(p2, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(p3, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(c, BlockRegistry.COLLECTOR.get());
        helper.setBlock(pSteam, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(tSteam, BlockRegistry.TANK.get());
        helper.setBlock(g, BlockRegistry.GRINDER.get().defaultBlockState().setValue(GrinderBlock.FACING, Direction.EAST));
        helper.setBlock(e, BlockRegistry.STEAM_ENGINE.get().defaultBlockState().setValue(SteamEngineBlock.FACING, Direction.EAST));
        pulley(helper, g, Direction.EAST);
        pulley(helper, e, Direction.WEST);
        belt(helper, q, pEng);

        FermenterBlockEntity fermenter = helper.getBlockEntity(f, FermenterBlockEntity.class);
        fermenter.rescan();
        ApparatusNetwork scan = fermenter.getLastScan();
        helper.assertTrue(fermenter.evaluate(scan).valid(), "Fermentation preview layout must form a valid apparatus");
        helper.succeed();
    }
}
