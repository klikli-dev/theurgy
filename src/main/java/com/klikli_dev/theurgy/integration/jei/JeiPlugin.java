// SPDX-FileCopyrightText: 2023 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.integration.jei;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.item.divinationrod.DivinationRodItem;
import com.klikli_dev.theurgy.content.item.sulfur.AlchemicalSulfurItem;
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
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.NotNull;

@mezz.jei.api.JeiPlugin
public class JeiPlugin implements IModPlugin {
    @Override
    public @NotNull Identifier getPluginUid() {
        return Theurgy.loc("jei_plugin");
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
        registration.addRecipeCategories(new CalcinationCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new SaltExtractionCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new LiquefactionCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new SulfurExtractionCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new DistillationCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new MercuryExtractionCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new IncubationCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new SignatureIncubationCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new AccumulationCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new ReformationCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new FermentationCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new DigestionCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new SaltDigestionCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new MatterFermentationCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new CatalysationCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new MercuryExaltationCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new SulfurReformationCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;

        var calcinationRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.CALCINATION.get(), level);
        registration.addRecipes(JeiRecipeTypes.CALCINATION, calcinationRecipes.stream().toList());

        var saltExtractionRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SALT_EXTRACTION.get(), level);
        registration.addRecipes(JeiRecipeTypes.SALT_EXTRACTION, saltExtractionRecipes.stream().toList());

        var liquefactionRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.LIQUEFACTION.get(), level);
        registration.addRecipes(JeiRecipeTypes.LIQUEFACTION, liquefactionRecipes.stream().toList());

        var sulfurExtractionRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SULFUR_EXTRACTION.get(), level);
        registration.addRecipes(JeiRecipeTypes.SULFUR_EXTRACTION, sulfurExtractionRecipes.stream().toList());

        var distillationRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.DISTILLATION.get(), level);
        registration.addRecipes(JeiRecipeTypes.DISTILLATION, distillationRecipes.stream().toList());

        var mercuryExtractionRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.MERCURY_EXTRACTION.get(), level);
        registration.addRecipes(JeiRecipeTypes.MERCURY_EXTRACTION, mercuryExtractionRecipes.stream().toList());

        var incubationRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.INCUBATION.get(), level);
        registration.addRecipes(JeiRecipeTypes.INCUBATION, incubationRecipes.stream().toList());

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
        registration.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, sulfursWithoutRecipe);

        //filter reformation recipes to exclude those that are for sulfurs without recipe
        var reformationRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.REFORMATION.get(), level).stream()
                .filter(r -> r.value().getResultItem(level.registryAccess()) != null)
                .filter(r -> sulfursWithoutRecipe.stream().noneMatch(s -> s.getItem() == r.value().getResultItem(level.registryAccess()).getItem()))
                .toList();
        registration.addRecipes(JeiRecipeTypes.REFORMATION, reformationRecipes);

        //filter fermentation recipes to exclude those that use sulfurs without recipe as input
        //var fermentationRecipes = recipeManager.getAllRecipesFor(RecipeTypeRegistry.FERMENTATION.get()).stream()
        //        .filter(r -> r.getIngredients().stream().anyMatch(i -> sulfursWithoutRecipe.stream().noneMatch(i)))
        //that filter is too naive, it would also exclude recipes that use a sulfur tag as input and only one item in that tag is unavailable
        //IF we even need that filter we instead need to check if ALL items in the tag are unavailable
        //        .toList();
        var fermentationRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.FERMENTATION.get(), level);
        registration.addRecipes(JeiRecipeTypes.FERMENTATION, fermentationRecipes.stream().toList());

        var digestionRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.DIGESTION.get(), level);
        registration.addRecipes(JeiRecipeTypes.DIGESTION, digestionRecipes.stream().toList());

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

        this.registerIngredientInfo(registration, ItemRegistry.SAL_AMMONIAC_CRYSTAL.get());
    }

    public void registerIngredientInfo(IRecipeRegistration registration, ItemLike ingredient) {
        registration.addIngredientInfo(new ItemStack(ingredient.asItem()), VanillaTypes.ITEM_STACK,
                Component.translatable("jei." + Theurgy.MODID + ".ingredient." + BuiltInRegistries.ITEM.getKey(ingredient.asItem()).getPath() + ".description"));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(JeiRecipeTypes.CALCINATION, new ItemStack(BlockRegistry.CALCINATION_OVEN.get()));
        registration.addCraftingStation(JeiRecipeTypes.SALT_EXTRACTION, new ItemStack(BlockRegistry.CALCINATION_KILN.get()));

        registration.addCraftingStation(JeiRecipeTypes.LIQUEFACTION, new ItemStack(BlockRegistry.LIQUEFACTION_CAULDRON.get()));
        registration.addCraftingStation(JeiRecipeTypes.SULFUR_EXTRACTION, new ItemStack(BlockRegistry.MACERATION_VESSEL.get()));

        registration.addCraftingStation(JeiRecipeTypes.DISTILLATION, new ItemStack(BlockRegistry.DISTILLER.get()));
        registration.addCraftingStation(JeiRecipeTypes.MERCURY_EXTRACTION, new ItemStack(BlockRegistry.DISTILLATION_CHAMBER.get()));

        registration.addCraftingStation(JeiRecipeTypes.INCUBATION, new ItemStack(BlockRegistry.INCUBATOR.get()));
        registration.addCraftingStation(JeiRecipeTypes.SIGNATURE_INCUBATION, new ItemStack(BlockRegistry.INCUBATION_PEDESTAL.get()));
        registration.addCraftingStation(JeiRecipeTypes.SIGNATURE_INCUBATION, new ItemStack(BlockRegistry.SALT_VESSEL.get()));
        registration.addCraftingStation(JeiRecipeTypes.SIGNATURE_INCUBATION, new ItemStack(BlockRegistry.MERCURY_VESSEL.get()));
        registration.addCraftingStation(JeiRecipeTypes.SIGNATURE_INCUBATION, new ItemStack(BlockRegistry.SULFUR_VESSEL.get()));
        registration.addCraftingStation(JeiRecipeTypes.SIGNATURE_INCUBATION, new ItemStack(BlockRegistry.SULFUR_REGULATOR.get()));

        registration.addCraftingStation(JeiRecipeTypes.ACCUMULATION, new ItemStack(BlockRegistry.SAL_AMMONIAC_ACCUMULATOR.get()));
        registration.addCraftingStation(JeiRecipeTypes.ACCUMULATION, new ItemStack(BlockRegistry.SAL_AMMONIAC_CONDENSER.get()));
        registration.addCraftingStation(JeiRecipeTypes.ACCUMULATION, new ItemStack(BlockRegistry.PELICAN_VESSEL.get()));
        registration.addCraftingStation(JeiRecipeTypes.ACCUMULATION, new ItemStack(BlockRegistry.PELICAN_SIPHON.get()));

        registration.addCraftingStation(JeiRecipeTypes.REFORMATION, new ItemStack(BlockRegistry.SULFURIC_FLUX_EMITTER.get()));

        registration.addCraftingStation(JeiRecipeTypes.REFORMATION, new ItemStack(BlockRegistry.REFORMATION_TARGET_PEDESTAL.get()));

        registration.addCraftingStation(JeiRecipeTypes.REFORMATION, new ItemStack(BlockRegistry.REFORMATION_SOURCE_PEDESTAL.get()));

        registration.addCraftingStation(JeiRecipeTypes.REFORMATION, new ItemStack(BlockRegistry.REFORMATION_RESULT_PEDESTAL.get()));

        registration.addCraftingStation(JeiRecipeTypes.FERMENTATION, new ItemStack(BlockRegistry.FERMENTATION_VAT.get()));

        registration.addCraftingStation(JeiRecipeTypes.DIGESTION, new ItemStack(BlockRegistry.DIGESTION_VAT.get()));
        registration.addCraftingStation(JeiRecipeTypes.SALT_DIGESTION, new ItemStack(BlockRegistry.DIGESTION_VESSEL.get()));
        registration.addCraftingStation(JeiRecipeTypes.SALT_DIGESTION, new ItemStack(BlockRegistry.BOILER.get()));
        registration.addCraftingStation(JeiRecipeTypes.SALT_DIGESTION, new ItemStack(BlockRegistry.PELICAN_VESSEL.get()));
        registration.addCraftingStation(JeiRecipeTypes.SALT_DIGESTION, new ItemStack(BlockRegistry.PELICAN_SIPHON.get()));

        registration.addCraftingStation(JeiRecipeTypes.MATTER_FERMENTATION, new ItemStack(BlockRegistry.FERMENTER.get()));
        registration.addCraftingStation(JeiRecipeTypes.MATTER_FERMENTATION, new ItemStack(BlockRegistry.GRINDER.get()));
        registration.addCraftingStation(JeiRecipeTypes.MATTER_FERMENTATION, new ItemStack(BlockRegistry.TANK.get()));
        registration.addCraftingStation(JeiRecipeTypes.MATTER_FERMENTATION, new ItemStack(BlockRegistry.COLLECTOR.get()));

        registration.addCraftingStation(JeiRecipeTypes.CATALYSATION, new ItemStack(BlockRegistry.MERCURY_CATALYST.get()));
        registration.addCraftingStation(JeiRecipeTypes.CATALYSATION, new ItemStack(BlockRegistry.EXCITATION_COIL.get()));

        registration.addCraftingStation(JeiRecipeTypes.MERCURY_EXALTATION, new ItemStack(BlockRegistry.ALUDEL.get()));
        registration.addCraftingStation(JeiRecipeTypes.MERCURY_EXALTATION, new ItemStack(BlockRegistry.HEATER.get()));
        registration.addCraftingStation(JeiRecipeTypes.MERCURY_EXALTATION, new ItemStack(BlockRegistry.MERCURIAL_HEATER.get()));
        registration.addCraftingStation(JeiRecipeTypes.MERCURY_EXALTATION, new ItemStack(BlockRegistry.CENTRIFUGE_MOTOR.get()));
        registration.addCraftingStation(JeiRecipeTypes.MERCURY_EXALTATION, new ItemStack(BlockRegistry.CENTRIFUGE_CHAMBER.get()));
        registration.addCraftingStation(JeiRecipeTypes.MERCURY_EXALTATION, new ItemStack(BlockRegistry.CENTRIFUGE_CAP.get()));
        registration.addCraftingStation(JeiRecipeTypes.MERCURY_EXALTATION, new ItemStack(BlockRegistry.FLUX_COIL.get()));
        registration.addCraftingStation(JeiRecipeTypes.MERCURY_EXALTATION, new ItemStack(BlockRegistry.COLLECTOR.get()));

        registration.addCraftingStation(JeiRecipeTypes.SULFUR_REFORMATION, new ItemStack(BlockRegistry.REFORMATION_STILL.get()));
        registration.addCraftingStation(JeiRecipeTypes.SULFUR_REFORMATION, new ItemStack(BlockRegistry.FLUX_COIL.get()));
        registration.addCraftingStation(JeiRecipeTypes.SULFUR_REFORMATION, new ItemStack(BlockRegistry.CRYSTALLIZER.get()));
        registration.addCraftingStation(JeiRecipeTypes.SULFUR_REFORMATION, new ItemStack(BlockRegistry.COLLECTOR.get()));
    }
}
