// SPDX-FileCopyrightText: 2023 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.integration.jei;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.item.divinationrod.DivinationRodItem;
import com.klikli_dev.theurgy.content.item.sulfur.AlchemicalSulfurItem;
import com.klikli_dev.theurgy.content.legacy.LegacyContent;
import com.klikli_dev.theurgy.integration.jei.recipes.*;
import com.klikli_dev.theurgy.recipe.TheurgyRecipeManager;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import com.klikli_dev.theurgy.registry.SulfurRegistry;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

@mezz.jei.api.JeiPlugin
public class JeiPlugin implements IModPlugin {
    @Override
    public @NotNull Identifier getPluginUid() {
        return Theurgy.loc("jei_plugin");
    }

    private static <T> void addStation(IRecipeCatalystRegistration registration, IRecipeType<T> type, ItemStack stack) {
        if (LegacyContent.isLegacyItem(stack)) {
            return;
        }
        registration.addCraftingStation(type, stack);
    }

    private static <T> void addStation(IRecipeCatalystRegistration registration, IRecipeType<T> type, ItemLike item) {
        addStation(registration, type, new ItemStack(item));
    }

    @Override
    public void registerItemSubtypes(@NotNull ISubtypeRegistration registration) {
        ItemRegistry.ITEMS.getEntries().stream().filter(item -> item.get() instanceof DivinationRodItem).forEach(item -> {
            registration.registerSubtypeInterpreter(item.get(), DivinationRodSubtypeInterpreter.get());
            Theurgy.LOGGER.debug("Registered Divination Rod JEI Subtype Interpreter for: {}", item.getKey());
        });
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.CALCINATION.get())) {
            registration.addRecipeCategories(new CalcinationCategory(registration.getJeiHelpers().getGuiHelper()));
        }
        registration.addRecipeCategories(new SaltExtractionCategory(registration.getJeiHelpers().getGuiHelper()));
        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.LIQUEFACTION.get())) {
            registration.addRecipeCategories(new LiquefactionCategory(registration.getJeiHelpers().getGuiHelper()));
        }
        registration.addRecipeCategories(new SulfurExtractionCategory(registration.getJeiHelpers().getGuiHelper()));
        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.DISTILLATION.get())) {
            registration.addRecipeCategories(new DistillationCategory(registration.getJeiHelpers().getGuiHelper()));
        }
        registration.addRecipeCategories(new MercuryExtractionCategory(registration.getJeiHelpers().getGuiHelper()));
        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.INCUBATION.get())) {
            registration.addRecipeCategories(new IncubationCategory(registration.getJeiHelpers().getGuiHelper()));
        }
        registration.addRecipeCategories(new SignatureIncubationCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new AccumulationCategory(registration.getJeiHelpers().getGuiHelper()));
        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.REFORMATION.get())) {
            registration.addRecipeCategories(new ReformationCategory(registration.getJeiHelpers().getGuiHelper()));
        }
        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.FERMENTATION.get())) {
            registration.addRecipeCategories(new FermentationCategory(registration.getJeiHelpers().getGuiHelper()));
        }
        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.DIGESTION.get())) {
            registration.addRecipeCategories(new DigestionCategory(registration.getJeiHelpers().getGuiHelper()));
        }
        registration.addRecipeCategories(new SaltDigestionCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new MatterFermentationCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new CatalysationCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new MercuryExaltationCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new SulfurReformationCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new CrucibleCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;

        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.CALCINATION.get())) {
            var calcinationRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.CALCINATION.get(), level);
            registration.addRecipes(JeiRecipeTypes.CALCINATION, calcinationRecipes.stream().toList());
        }

        var saltExtractionRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SALT_EXTRACTION.get(), level);
        registration.addRecipes(JeiRecipeTypes.SALT_EXTRACTION, saltExtractionRecipes.stream().toList());

        var liquefactionRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.LIQUEFACTION.get(), level);
        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.LIQUEFACTION.get())) {
            registration.addRecipes(JeiRecipeTypes.LIQUEFACTION, liquefactionRecipes.stream().toList());
        }

        var sulfurExtractionRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SULFUR_EXTRACTION.get(), level);
        registration.addRecipes(JeiRecipeTypes.SULFUR_EXTRACTION, sulfurExtractionRecipes.stream().toList());

        var distillationRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.DISTILLATION.get(), level);
        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.DISTILLATION.get()) && !distillationRecipes.isEmpty()) {
            registration.addRecipes(JeiRecipeTypes.DISTILLATION, distillationRecipes.stream().toList());
        }

        var mercuryExtractionRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.MERCURY_EXTRACTION.get(), level);
        registration.addRecipes(JeiRecipeTypes.MERCURY_EXTRACTION, mercuryExtractionRecipes.stream().toList());

        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.INCUBATION.get())) {
            var incubationRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.INCUBATION.get(), level);
            registration.addRecipes(JeiRecipeTypes.INCUBATION, incubationRecipes.stream().toList());
        }

        var signatureIncubationRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SIGNATURE_INCUBATION.get(), level);
        registration.addRecipes(JeiRecipeTypes.SIGNATURE_INCUBATION, signatureIncubationRecipes.stream().toList());

        var accumulationRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.ACCUMULATION.get(), level);
        registration.addRecipes(JeiRecipeTypes.ACCUMULATION, accumulationRecipes.stream().toList());

        //now remove sulfurs that have no recipe -> otherwise we see "no source" sulfurs in tag recipes
        //See also Theurgy.Client#onRecipesUpdated
        var sulfursWithoutRecipe = SulfurRegistry.SULFURS.getEntries().stream()
                .map(DeferredHolder::get)
                .map(AlchemicalSulfurItem.class::cast)
                .filter(sulfur -> liquefactionRecipes.stream().noneMatch(r -> r.value().getResultItem(level.registryAccess()) != null && r.value().getResultItem(level.registryAccess()).getItem() == sulfur)).map(ItemStack::new).toList();

        // Hide all legacy content (machines and materials) from the item list.
        List<ItemStack> hiddenStacks = new ArrayList<>(LegacyContent.legacyStacks());
        for (ItemStack sulfur : sulfursWithoutRecipe) {
            if (!LegacyContent.isLegacyItem(sulfur)) {
                hiddenStacks.add(sulfur);
            }
        }
        if (!hiddenStacks.isEmpty()) {
            registration.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, hiddenStacks);
        }

        //filter reformation recipes to exclude those that are for sulfurs without recipe
        var reformationRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.REFORMATION.get(), level).stream()
                .filter(r -> r.value().getResultItem(level.registryAccess()) != null)
                .filter(r -> sulfursWithoutRecipe.stream().noneMatch(s -> s.getItem() == r.value().getResultItem(level.registryAccess()).getItem()))
                .toList();
        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.REFORMATION.get())) {
            registration.addRecipes(JeiRecipeTypes.REFORMATION, reformationRecipes);
        }

        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.FERMENTATION.get())) {
            var fermentationRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.FERMENTATION.get(), level);
            registration.addRecipes(JeiRecipeTypes.FERMENTATION, fermentationRecipes.stream().toList());
        }

        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.DIGESTION.get())) {
            var digestionRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.DIGESTION.get(), level);
            registration.addRecipes(JeiRecipeTypes.DIGESTION, digestionRecipes.stream().toList());
        }

        var saltDigestionRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SALT_DIGESTION.get(), level);
        registration.addRecipes(JeiRecipeTypes.SALT_DIGESTION, saltDigestionRecipes.stream().toList());

        var matterFermentationRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.MATTER_FERMENTATION.get(), level);
        registration.addRecipes(JeiRecipeTypes.MATTER_FERMENTATION, matterFermentationRecipes.stream().toList());

        var catalysationRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.CATALYSATION.get(), level);
        registration.addRecipes(JeiRecipeTypes.CATALYSATION, catalysationRecipes.stream().toList());

        var mercuryExaltationRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.MERCURY_EXALTATION.get(), level);
        registration.addRecipes(JeiRecipeTypes.MERCURY_EXALTATION, mercuryExaltationRecipes.stream().toList());

        var sulfurReformationRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SULFUR_REFORMATION.get(), level);
        registration.addRecipes(JeiRecipeTypes.SULFUR_REFORMATION, sulfurReformationRecipes.stream().toList());

        var crucibleRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.CRUCIBLE.get(), level);
        registration.addRecipes(JeiRecipeTypes.CRUCIBLE, crucibleRecipes.stream().toList());

        this.registerIngredientInfo(registration, ItemRegistry.SAL_AMMONIAC_CRYSTAL.get());
    }

    public void registerIngredientInfo(IRecipeRegistration registration, ItemLike ingredient) {
        registration.addIngredientInfo(new ItemStack(ingredient.asItem()), VanillaTypes.ITEM_STACK,
                Component.translatable("jei." + Theurgy.MODID + ".ingredient." + BuiltInRegistries.ITEM.getKey(ingredient.asItem()).getPath() + ".description"));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.CALCINATION.get())) {
            addStation(registration, JeiRecipeTypes.CALCINATION, BlockRegistry.CALCINATION_OVEN.get());
        }
        addStation(registration, JeiRecipeTypes.SALT_EXTRACTION, BlockRegistry.CALCINATION_KILN.get());

        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.LIQUEFACTION.get())) {
            addStation(registration, JeiRecipeTypes.LIQUEFACTION, BlockRegistry.LIQUEFACTION_CAULDRON.get());
        }
        addStation(registration, JeiRecipeTypes.SULFUR_EXTRACTION, BlockRegistry.MACERATION_VESSEL.get());

        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.DISTILLATION.get())) {
            addStation(registration, JeiRecipeTypes.DISTILLATION, BlockRegistry.DISTILLER.get());
        }
        addStation(registration, JeiRecipeTypes.MERCURY_EXTRACTION, BlockRegistry.DISTILLATION_CHAMBER.get());

        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.INCUBATION.get())) {
            addStation(registration, JeiRecipeTypes.INCUBATION, BlockRegistry.INCUBATOR.get());
        }
        addStation(registration, JeiRecipeTypes.SIGNATURE_INCUBATION, BlockRegistry.INCUBATION_PEDESTAL.get());
        addStation(registration, JeiRecipeTypes.SIGNATURE_INCUBATION, BlockRegistry.SALT_VESSEL.get());
        addStation(registration, JeiRecipeTypes.SIGNATURE_INCUBATION, BlockRegistry.MERCURY_VESSEL.get());
        addStation(registration, JeiRecipeTypes.SIGNATURE_INCUBATION, BlockRegistry.SULFUR_VESSEL.get());
        addStation(registration, JeiRecipeTypes.SIGNATURE_INCUBATION, BlockRegistry.SULFUR_REGULATOR.get());
        addStation(registration, JeiRecipeTypes.SIGNATURE_INCUBATION, BlockRegistry.SALT_SELECTOR.get());
        addStation(registration, JeiRecipeTypes.SIGNATURE_INCUBATION, BlockRegistry.MERCURY_SELECTOR.get());

        addStation(registration, JeiRecipeTypes.ACCUMULATION, BlockRegistry.SAL_AMMONIAC_ACCUMULATOR.get());
        addStation(registration, JeiRecipeTypes.ACCUMULATION, BlockRegistry.SAL_AMMONIAC_CONDENSER.get());
        addStation(registration, JeiRecipeTypes.ACCUMULATION, BlockRegistry.PELICAN_VESSEL.get());
        addStation(registration, JeiRecipeTypes.ACCUMULATION, BlockRegistry.PELICAN_SIPHON.get());

        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.REFORMATION.get())) {
            addStation(registration, JeiRecipeTypes.REFORMATION, BlockRegistry.SULFURIC_FLUX_EMITTER.get());
            addStation(registration, JeiRecipeTypes.REFORMATION, BlockRegistry.REFORMATION_TARGET_PEDESTAL.get());
            addStation(registration, JeiRecipeTypes.REFORMATION, BlockRegistry.REFORMATION_SOURCE_PEDESTAL.get());
            addStation(registration, JeiRecipeTypes.REFORMATION, BlockRegistry.REFORMATION_RESULT_PEDESTAL.get());
        }

        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.FERMENTATION.get())) {
            addStation(registration, JeiRecipeTypes.FERMENTATION, BlockRegistry.FERMENTATION_VAT.get());
        }

        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.DIGESTION.get())) {
            addStation(registration, JeiRecipeTypes.DIGESTION, BlockRegistry.DIGESTION_VAT.get());
        }
        addStation(registration, JeiRecipeTypes.SALT_DIGESTION, BlockRegistry.DIGESTION_VESSEL.get());
        addStation(registration, JeiRecipeTypes.SALT_DIGESTION, BlockRegistry.BOILER.get());
        addStation(registration, JeiRecipeTypes.SALT_DIGESTION, BlockRegistry.PELICAN_VESSEL.get());
        addStation(registration, JeiRecipeTypes.SALT_DIGESTION, BlockRegistry.PELICAN_SIPHON.get());

        addStation(registration, JeiRecipeTypes.MATTER_FERMENTATION, BlockRegistry.FERMENTER.get());
        addStation(registration, JeiRecipeTypes.MATTER_FERMENTATION, BlockRegistry.GRINDER.get());
        addStation(registration, JeiRecipeTypes.MATTER_FERMENTATION, BlockRegistry.TANK.get());
        addStation(registration, JeiRecipeTypes.MATTER_FERMENTATION, BlockRegistry.COLLECTOR.get());

        addStation(registration, JeiRecipeTypes.CATALYSATION, BlockRegistry.MERCURY_CATALYST.get());
        addStation(registration, JeiRecipeTypes.CATALYSATION, BlockRegistry.EXCITATION_COIL.get());

        addStation(registration, JeiRecipeTypes.MERCURY_EXALTATION, BlockRegistry.ALUDEL.get());
        addStation(registration, JeiRecipeTypes.MERCURY_EXALTATION, BlockRegistry.HEATER.get());
        addStation(registration, JeiRecipeTypes.MERCURY_EXALTATION, BlockRegistry.MERCURIAL_HEATER.get());
        addStation(registration, JeiRecipeTypes.MERCURY_EXALTATION, BlockRegistry.CENTRIFUGE_MOTOR.get());
        addStation(registration, JeiRecipeTypes.MERCURY_EXALTATION, BlockRegistry.CENTRIFUGE_CHAMBER.get());
        addStation(registration, JeiRecipeTypes.MERCURY_EXALTATION, BlockRegistry.CENTRIFUGE_CAP.get());
        addStation(registration, JeiRecipeTypes.MERCURY_EXALTATION, BlockRegistry.FLUX_COIL.get());
        addStation(registration, JeiRecipeTypes.MERCURY_EXALTATION, BlockRegistry.COLLECTOR.get());

        addStation(registration, JeiRecipeTypes.SULFUR_REFORMATION, BlockRegistry.REFORMATION_STILL.get());
        addStation(registration, JeiRecipeTypes.SULFUR_REFORMATION, BlockRegistry.FLUX_COIL.get());
        addStation(registration, JeiRecipeTypes.SULFUR_REFORMATION, BlockRegistry.CRYSTALLIZER.get());
        addStation(registration, JeiRecipeTypes.SULFUR_REFORMATION, BlockRegistry.COLLECTOR.get());

        addStation(registration, JeiRecipeTypes.CRUCIBLE, BlockRegistry.CRUCIBLE.get());
    }
}
