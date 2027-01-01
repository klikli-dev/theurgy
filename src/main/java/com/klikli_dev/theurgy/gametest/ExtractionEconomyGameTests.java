// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.multiblock.collector.CollectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.HeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.CoagulationMoldBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationChamberBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationPedestalBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationPedestalBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.MercuryVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SaltVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SulfurRegulatorBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SulfurRegulatorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SulfurVesselBlockEntity;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanSiphonBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanVesselBlock;
import com.klikli_dev.theurgy.content.principle.IncubationSignature;
import com.klikli_dev.theurgy.content.principle.MercuryTier;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.principle.SaltDomain;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.List;

/**
 * End-to-end principle extraction -> incubation tests and economy invariants over all loaded recipes.
 */
public final class ExtractionEconomyGameTests {

    private ExtractionEconomyGameTests() {
    }

    /**
     * Checks over ALL loaded recipes:
     * <ul>
     *     <li>No salt extraction recipe produces {@link SaltDomain#AETHERIC}.</li>
     *     <li>No mercury extraction recipe produces anything other than {@link MercuryTier#CRUDE}.</li>
     *     <li>For every {@link SignatureIncubationRecipe}, extracting its result never returns more than
     *     its own signature cost per machine (salt <= 1 of the matching domain, sulfur <= dialed parts per aspect,
     *     mercury <= 1 per input item), and never matches multiple contradictory extraction recipes.</li>
     * </ul>
     */
    public static void economyNoPositiveLoop(GameTestHelper helper) {
        Level level = helper.getLevel();
        var access = level.registryAccess();

        var sigRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SIGNATURE_INCUBATION.get(), level);
        var saltRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SALT_EXTRACTION.get(), level);
        var sulfurRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SULFUR_EXTRACTION.get(), level);
        var mercuryRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.MERCURY_EXTRACTION.get(), level);

        helper.assertTrue(!sigRecipes.isEmpty(), "Expected loaded signature_incubation recipes");
        helper.assertTrue(!saltRecipes.isEmpty(), "Expected loaded salt_extraction recipes");
        helper.assertTrue(!sulfurRecipes.isEmpty(), "Expected loaded sulfur_extraction recipes");
        helper.assertTrue(!mercuryRecipes.isEmpty(), "Expected loaded mercury_extraction recipes");

        // Global domain/tier invariants
        for (RecipeHolder<SaltExtractionRecipe> holder : saltRecipes) {
            ItemStack out = holder.value().getResultItem(access);
            var domain = PrincipleLookup.saltOf(out);
            helper.assertTrue(domain.isPresent(),
                    "Salt extraction recipe " + holder.id().identifier() + " must output a principle salt, got " + out);
            helper.assertTrue(domain.get() != SaltDomain.AETHERIC,
                    "Salt extraction recipe " + holder.id().identifier() + " must not output AETHERIC salt yet");
        }
        for (RecipeHolder<MercuryExtractionRecipe> holder : mercuryRecipes) {
            ItemStack out = holder.value().getResultItem(access);
            var tier = PrincipleLookup.mercuryOf(out);
            helper.assertTrue(tier.isPresent(),
                    "Mercury extraction recipe " + holder.id().identifier() + " must output a principle mercury, got " + out);
            helper.assertTrue(tier.get() == MercuryTier.CRUDE,
                    "Mercury extraction recipe " + holder.id().identifier() + " must output CRUDE mercury only, got " + tier.get());
        }
        for (RecipeHolder<SulfurExtractionRecipe> holder : sulfurRecipes) {
            List<ItemStack> outs = holder.value().getResultItems(access);
            helper.assertTrue(!outs.isEmpty(),
                    "Sulfur extraction recipe " + holder.id().identifier() + " must have at least one output");
            for (ItemStack out : outs) {
                helper.assertTrue(PrincipleLookup.sulfurOf(out).isPresent(),
                        "Sulfur extraction recipe " + holder.id().identifier() + " must output principle sulfurs, got " + out);
            }
        }

        // Per-signature economy invariants
        for (RecipeHolder<SignatureIncubationRecipe> sigHolder : sigRecipes) {
            SignatureIncubationRecipe sigRecipe = sigHolder.value();
            IncubationSignature sig = sigRecipe.signature();
            ItemStack product = sigRecipe.getResultItem(access);
            int productCount = Math.max(1, product.getCount());

            // Salt extraction check
            var matchingSalt = saltRecipes.stream()
                    .filter(h -> h.value().sizedIngredient().ingredient().test(product))
                    .toList();
            helper.assertTrue(matchingSalt.size() <= 1,
                    "Signature result " + product + " matches multiple salt extraction recipes: "
                            + matchingSalt.stream().map(h -> h.id().identifier().toString()).toList());
            for (RecipeHolder<SaltExtractionRecipe> h : matchingSalt) {
                ItemStack out = h.value().getResultItem(access);
                SaltDomain domain = PrincipleLookup.saltOf(out).orElseThrow();
                double saltPerItem = out.getCount() / (double) Math.max(1, h.value().getIngredientCount());
                double maxAllowed = domain == sig.salt() ? 1.0 / productCount : 0.0;
                helper.assertTrue(saltPerItem <= maxAllowed + 1e-9,
                        "Economy violation (salt) for " + product + " via " + h.id().identifier()
                                + ": returns " + saltPerItem + " " + domain + " > allowed " + maxAllowed);
            }

            // Sulfur extraction check
            var matchingSulfur = sulfurRecipes.stream()
                    .filter(h -> h.value().getIngredient().test(product))
                    .toList();
            helper.assertTrue(matchingSulfur.size() <= 1,
                    "Signature result " + product + " matches multiple sulfur extraction recipes: "
                            + matchingSulfur.stream().map(h -> h.id().identifier().toString()).toList());
            for (RecipeHolder<SulfurExtractionRecipe> h : matchingSulfur) {
                for (ItemStack out : h.value().getResultItems(access)) {
                    SulfurAspect aspect = PrincipleLookup.sulfurOf(out).orElseThrow();
                    int cost = sig.partsOf(aspect);
                    double sulfurPerItem = out.getCount() / (double) Math.max(1, h.value().getIngredientCount());
                    double maxAllowed = cost / (double) productCount;
                    helper.assertTrue(sulfurPerItem <= maxAllowed + 1e-9,
                            "Economy violation (sulfur) for " + product + " via " + h.id().identifier()
                                    + ": returns " + sulfurPerItem + " " + aspect + " > allowed " + maxAllowed);
                }
            }

            // Mercury extraction check
            var matchingMercury = mercuryRecipes.stream()
                    .filter(h -> h.value().getIngredient().ingredient().test(product))
                    .toList();
            helper.assertTrue(matchingMercury.size() <= 1,
                    "Signature result " + product + " matches multiple mercury extraction recipes: "
                            + matchingMercury.stream().map(h -> h.id().identifier().toString()).toList());
            for (RecipeHolder<MercuryExtractionRecipe> h : matchingMercury) {
                ItemStack out = h.value().getResultItem(access);
                double mercuryPerItem = out.getCount() / (double) Math.max(1, h.value().getIngredientCount());
                double maxAllowed = 1.0 / productCount;
                helper.assertTrue(mercuryPerItem <= maxAllowed + 1e-9,
                        "Economy violation (mercury) for " + product + " via " + h.id().identifier()
                                + ": returns " + mercuryPerItem + " crude mercury > allowed " + maxAllowed);
            }
        }

        helper.succeed();
    }

    /**
     * End-to-end check: raw iron resolves through salt_extraction (kiln), sulfur_extraction (maceration),
     * and mercury_extraction (distillation) to the exact principle items that feed the incubation apparatus
     * to produce an iron ingot.
     */
    public static void rawIronEndToEndIncubation(GameTestHelper helper) {
        Level level = helper.getLevel();
        var access = level.registryAccess();
        ItemStack rawIron = new ItemStack(Items.RAW_IRON);

        var saltRecipe = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SALT_EXTRACTION.get(), level).stream()
                .filter(h -> h.value().sizedIngredient().ingredient().test(rawIron))
                .findFirst().orElseThrow(() -> new AssertionError("No salt_extraction recipe for raw_iron"));
        var sulfurRecipe = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SULFUR_EXTRACTION.get(), level).stream()
                .filter(h -> h.value().getIngredient().test(rawIron))
                .findFirst().orElseThrow(() -> new AssertionError("No sulfur_extraction recipe for raw_iron"));
        var mercuryRecipe = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.MERCURY_EXTRACTION.get(), level).stream()
                .filter(h -> h.value().getIngredient().ingredient().test(rawIron))
                .findFirst().orElseThrow(() -> new AssertionError("No mercury_extraction recipe for raw_iron"));

        ItemStack saltOut = saltRecipe.value().getResultItem(access);
        List<ItemStack> sulfurOuts = sulfurRecipe.value().getResultItems(access);
        ItemStack mercuryOut = mercuryRecipe.value().getResultItem(access);

        helper.assertTrue(saltOut.is(ItemRegistry.METALLIC_SALT.get()) && saltOut.getCount() == 3,
                "Expected raw_iron salt_extraction -> 3 metallic_salt, got " + saltOut);
        helper.assertTrue(sulfurOuts.size() == 1 && sulfurOuts.getFirst().is(ItemRegistry.FIXATIVE_SULFUR.get())
                        && sulfurOuts.getFirst().getCount() == 12,
                "Expected raw_iron sulfur_extraction -> 12 fixative_sulfur, got " + sulfurOuts);
        helper.assertTrue(mercuryOut.is(ItemRegistry.CRUDE_MERCURY.get()) && mercuryOut.getCount() == 2,
                "Expected raw_iron mercury_extraction -> 2 crude_mercury, got " + mercuryOut);

        // Build full 100%-yield incubation apparatus and feed those EXACT extracted stacks
        BlockPos heaterPos = new BlockPos(3, 1, 2);
        BlockPos chamberPos = heaterPos.above();
        BlockPos pipePos = chamberPos.south();
        BlockPos saltPos = chamberPos.west();
        BlockPos mercuryPos = pipePos.west().south();
        BlockPos sulfurPos = new BlockPos(5, 2, 4);
        BlockPos regPos = pipePos.south();
        BlockPos collectorPos = chamberPos.east();
        BlockPos pelicanVessel = new BlockPos(4, 2, 5);
        BlockPos pelicanSiphon = new BlockPos(3, 2, 5);
        BlockPos moldPos = new BlockPos(6, 2, 3);

        helper.setBlock(heaterPos, BlockRegistry.HEATER.get());
        helper.setBlock(chamberPos, BlockRegistry.INCUBATION_PEDESTAL.get().defaultBlockState()
                .setValue(IncubationPedestalBlock.FACING, Direction.NORTH));
        helper.setBlock(chamberPos.above(), BlockRegistry.INCUBATION_CHAMBER.get().defaultBlockState()
                .setValue(IncubationChamberBlock.FACING, Direction.NORTH));
        helper.setBlock(pipePos, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(pipePos.west(), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(pipePos.east(), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(pipePos.east().east(), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(saltPos, BlockRegistry.SALT_VESSEL.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.NORTH));
        helper.setBlock(mercuryPos, BlockRegistry.MERCURY_VESSEL.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.SOUTH));
        helper.setBlock(sulfurPos, BlockRegistry.SULFUR_VESSEL.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.SOUTH));
        helper.setBlock(regPos, BlockRegistry.SULFUR_REGULATOR.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.SOUTH));
        helper.setBlock(collectorPos, BlockRegistry.COLLECTOR.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.EAST));
        helper.setBlock(pelicanVessel, BlockRegistry.PELICAN_VESSEL.get().defaultBlockState()
                .setValue(PelicanVesselBlock.FACING, Direction.SOUTH));
        helper.setBlock(pelicanSiphon, BlockRegistry.PELICAN_SIPHON.get().defaultBlockState()
                .setValue(PelicanSiphonBlock.FACING, Direction.SOUTH));
        helper.setBlock(new BlockPos(4, 2, 4), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(moldPos, BlockRegistry.COAGULATION_MOLD.get().defaultBlockState()
                .setValue(CoagulationMoldBlock.FACING, Direction.NORTH));

        HeaterBlockEntity heater = helper.getBlockEntity(heaterPos, HeaterBlockEntity.class);
        try (var tx = Transaction.openRoot()) {
            ItemUtil.insertItemReturnRemaining(heater.fuel, 0, new ItemStack(Items.COAL, 16), false, tx);
            tx.commit();
        }
        helper.getBlockEntity(saltPos, SaltVesselBlockEntity.class).insertFromPlayer(saltOut.copy());
        helper.getBlockEntity(mercuryPos, MercuryVesselBlockEntity.class).insertFromPlayer(mercuryOut.copy());
        helper.getBlockEntity(sulfurPos, SulfurVesselBlockEntity.class).insertFromPlayer(sulfurOuts.getFirst().copy());
        SulfurRegulatorBlockEntity reg = helper.getBlockEntity(regPos, SulfurRegulatorBlockEntity.class);
        reg.setAspect(SulfurAspect.FIXATIVE);
        reg.setDial(3);

        IncubationPedestalBlockEntity controller = helper.getBlockEntity(chamberPos, IncubationPedestalBlockEntity.class);
        controller.rescan();
        for (int i = 0; i < 400; i++) {
            controller.tickServer();
            heater.tickServer();
        }

        CollectorBlockEntity collector = helper.getBlockEntity(collectorPos, CollectorBlockEntity.class);
        int iron = 0;
        for (int i = 0; i < collector.output.size(); i++) {
            ItemStack s = ItemUtil.getStack(collector.output, i);
            if (s.is(Items.IRON_INGOT)) {
                iron += s.getCount();
            }
        }
        // 3 salt + 2 mercury + 12 sulfur at 100% yield = 2 iron ingots (leaving 1 salt, 0 mercury, 6 sulfur)
        helper.assertTrue(iron == 2,
                "Expected 2 iron ingots from raw_iron extracted principles (3 salt, 2 mercury, 12 sulfur), got " + iron);
        helper.succeed();
    }
}
