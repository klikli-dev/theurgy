// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.integration.emi;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.item.sulfur.AlchemicalSulfurItem;
import com.klikli_dev.theurgy.content.legacy.LegacyContent;
import com.klikli_dev.theurgy.recipe.TheurgyRecipeManager;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import com.klikli_dev.theurgy.registry.SulfurRegistry;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiInitRegistry;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiInfoRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.List;

@EmiEntrypoint
public class EmiPlugin implements dev.emi.emi.api.EmiPlugin {

    public static final EmiStack ACCUMULATION_ICON = EmiStack.of(ItemRegistry.SAL_AMMONIAC_ACCUMULATOR.get());
    public static final EmiRecipeCategory ACCUMULATION_CATEGORY = new EmiRecipeCategory(RecipeTypeRegistry.ACCUMULATION.getId(), ACCUMULATION_ICON);

    public static final EmiStack CALCINATION_ICON = EmiStack.of(ItemRegistry.CALCINATION_OVEN.get());
    public static final EmiRecipeCategory CALCINATION_CATEGORY = new EmiRecipeCategory(RecipeTypeRegistry.CALCINATION.getId(), CALCINATION_ICON);

    public static final EmiStack SALT_EXTRACTION_ICON = EmiStack.of(ItemRegistry.CALCINATION_KILN.get());
    public static final EmiRecipeCategory SALT_EXTRACTION_CATEGORY = new EmiRecipeCategory(RecipeTypeRegistry.SALT_EXTRACTION.getId(), SALT_EXTRACTION_ICON);

    public static final EmiStack DIGESTION_ICON = EmiStack.of(ItemRegistry.DIGESTION_VAT.get());
    public static final EmiRecipeCategory DIGESTION_CATEGORY = new EmiRecipeCategory(RecipeTypeRegistry.DIGESTION.getId(), DIGESTION_ICON);

    public static final EmiStack SALT_DIGESTION_ICON = EmiStack.of(ItemRegistry.DIGESTION_VESSEL.get());
    public static final EmiRecipeCategory SALT_DIGESTION_CATEGORY = new EmiRecipeCategory(RecipeTypeRegistry.SALT_DIGESTION.getId(), SALT_DIGESTION_ICON);

    public static final EmiStack DISTILLATION_ICON = EmiStack.of(ItemRegistry.DISTILLER.get());
    public static final EmiRecipeCategory DISTILLATION_CATEGORY = new EmiRecipeCategory(RecipeTypeRegistry.DISTILLATION.getId(), DISTILLATION_ICON);

    public static final EmiStack MERCURY_EXTRACTION_ICON = EmiStack.of(ItemRegistry.DISTILLATION_CHAMBER.get());
    public static final EmiRecipeCategory MERCURY_EXTRACTION_CATEGORY = new EmiRecipeCategory(RecipeTypeRegistry.MERCURY_EXTRACTION.getId(), MERCURY_EXTRACTION_ICON);

    public static final EmiStack FERMENTATION_ICON = EmiStack.of(ItemRegistry.FERMENTATION_VAT.get());
    public static final EmiRecipeCategory FERMENTATION_CATEGORY = new EmiRecipeCategory(RecipeTypeRegistry.FERMENTATION.getId(), FERMENTATION_ICON);

    public static final EmiStack MATTER_FERMENTATION_ICON = EmiStack.of(ItemRegistry.FERMENTER.get());
    public static final EmiRecipeCategory MATTER_FERMENTATION_CATEGORY = new EmiRecipeCategory(RecipeTypeRegistry.MATTER_FERMENTATION.getId(), MATTER_FERMENTATION_ICON);

    public static final EmiStack INCUBATION_ICON = EmiStack.of(ItemRegistry.INCUBATOR.get());
    public static final EmiRecipeCategory INCUBATION_CATEGORY = new EmiRecipeCategory(RecipeTypeRegistry.INCUBATION.getId(), INCUBATION_ICON);

    public static final EmiStack SIGNATURE_INCUBATION_ICON = EmiStack.of(ItemRegistry.INCUBATION_PEDESTAL.get());
    public static final EmiRecipeCategory SIGNATURE_INCUBATION_CATEGORY = new EmiRecipeCategory(RecipeTypeRegistry.SIGNATURE_INCUBATION.getId(), SIGNATURE_INCUBATION_ICON);

    public static final EmiStack LIQUEFACTION_ICON = EmiStack.of(ItemRegistry.LIQUEFACTION_CAULDRON.get());
    public static final EmiRecipeCategory LIQUEFACTION_CATEGORY = new EmiRecipeCategory(RecipeTypeRegistry.LIQUEFACTION.getId(), LIQUEFACTION_ICON);

    public static final EmiStack SULFUR_EXTRACTION_ICON = EmiStack.of(ItemRegistry.MACERATION_VESSEL.get());
    public static final EmiRecipeCategory SULFUR_EXTRACTION_CATEGORY = new EmiRecipeCategory(RecipeTypeRegistry.SULFUR_EXTRACTION.getId(), SULFUR_EXTRACTION_ICON);

    public static final EmiStack REFORMATION_ICON = EmiStack.of(ItemRegistry.SULFURIC_FLUX_EMITTER.get());
    public static final EmiRecipeCategory REFORMATION_CATEGORY = new EmiRecipeCategory(RecipeTypeRegistry.REFORMATION.getId(), REFORMATION_ICON);

    private static void addWorkstation(EmiRegistry registry, EmiRecipeCategory category, Item item) {
        if (LegacyContent.isLegacyItem(item)) {
            return;
        }
        registry.addWorkstation(category, EmiStack.of(item));
    }

    @Override
    public void register(EmiRegistry registry) {
        var level = Minecraft.getInstance().level;
        registry.addCategory(ACCUMULATION_CATEGORY);
        addWorkstation(registry, ACCUMULATION_CATEGORY, ItemRegistry.SAL_AMMONIAC_ACCUMULATOR.get());
        addWorkstation(registry, ACCUMULATION_CATEGORY, ItemRegistry.SAL_AMMONIAC_CONDENSER.get());
        addWorkstation(registry, ACCUMULATION_CATEGORY, ItemRegistry.PELICAN_VESSEL.get());
        addWorkstation(registry, ACCUMULATION_CATEGORY, ItemRegistry.PELICAN_SIPHON.get());
        for (var recipe : TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.ACCUMULATION.get(), level)) {
            registry.addRecipe(new AccumulationEmiRecipe(recipe));
        }

        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.CALCINATION.get())) {
            registry.addCategory(CALCINATION_CATEGORY);
            addWorkstation(registry, CALCINATION_CATEGORY, ItemRegistry.CALCINATION_OVEN.get());
            for (var recipe : TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.CALCINATION.get(), level)) {
                registry.addRecipe(new CalcinationEmiRecipe(recipe));
            }
        }

        registry.addCategory(SALT_EXTRACTION_CATEGORY);
        addWorkstation(registry, SALT_EXTRACTION_CATEGORY, ItemRegistry.CALCINATION_KILN.get());
        for (var recipe : TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SALT_EXTRACTION.get(), level)) {
            registry.addRecipe(new SaltExtractionEmiRecipe(recipe));
        }

        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.DIGESTION.get())) {
            registry.addCategory(DIGESTION_CATEGORY);
            addWorkstation(registry, DIGESTION_CATEGORY, ItemRegistry.DIGESTION_VAT.get());
            for (var recipe : TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.DIGESTION.get(), level)) {
                registry.addRecipe(new DigestionEmiRecipe(recipe));
            }
        }

        registry.addCategory(SALT_DIGESTION_CATEGORY);
        addWorkstation(registry, SALT_DIGESTION_CATEGORY, ItemRegistry.DIGESTION_VESSEL.get());
        addWorkstation(registry, SALT_DIGESTION_CATEGORY, ItemRegistry.BOILER.get());
        addWorkstation(registry, SALT_DIGESTION_CATEGORY, ItemRegistry.PELICAN_VESSEL.get());
        addWorkstation(registry, SALT_DIGESTION_CATEGORY, ItemRegistry.PELICAN_SIPHON.get());
        for (var recipe : TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SALT_DIGESTION.get(), level)) {
            registry.addRecipe(new SaltDigestionEmiRecipe(recipe));
        }

        registry.addCategory(MATTER_FERMENTATION_CATEGORY);
        addWorkstation(registry, MATTER_FERMENTATION_CATEGORY, ItemRegistry.FERMENTER.get());
        addWorkstation(registry, MATTER_FERMENTATION_CATEGORY, ItemRegistry.GRINDER.get());
        addWorkstation(registry, MATTER_FERMENTATION_CATEGORY, ItemRegistry.TANK.get());
        addWorkstation(registry, MATTER_FERMENTATION_CATEGORY, ItemRegistry.COLLECTOR.get());
        for (var recipe : TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.MATTER_FERMENTATION.get(), level)) {
            registry.addRecipe(new MatterFermentationEmiRecipe(recipe));
        }

        var distillationRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.DISTILLATION.get(), level);
        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.DISTILLATION.get()) && !distillationRecipes.isEmpty()) {
            registry.addCategory(DISTILLATION_CATEGORY);
            addWorkstation(registry, DISTILLATION_CATEGORY, ItemRegistry.DISTILLER.get());
            for (var recipe : distillationRecipes) {
                registry.addRecipe(new DistillationEmiRecipe(recipe));
            }
        }

        registry.addCategory(MERCURY_EXTRACTION_CATEGORY);
        addWorkstation(registry, MERCURY_EXTRACTION_CATEGORY, ItemRegistry.DISTILLATION_CHAMBER.get());
        for (var recipe : TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.MERCURY_EXTRACTION.get(), level)) {
            registry.addRecipe(new MercuryExtractionEmiRecipe(recipe));
        }

        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.FERMENTATION.get())) {
            registry.addCategory(FERMENTATION_CATEGORY);
            addWorkstation(registry, FERMENTATION_CATEGORY, ItemRegistry.FERMENTATION_VAT.get());
            for (var recipe : TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.FERMENTATION.get(), level)) {
                registry.addRecipe(new FermentationEmiRecipe(recipe));
            }
        }

        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.INCUBATION.get())) {
            registry.addCategory(INCUBATION_CATEGORY);
            addWorkstation(registry, INCUBATION_CATEGORY, ItemRegistry.INCUBATOR.get());
            for (var recipe : TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.INCUBATION.get(), level)) {
                registry.addRecipe(new IncubationEmiRecipe(recipe));
            }
        }

        registry.addCategory(SIGNATURE_INCUBATION_CATEGORY);
        addWorkstation(registry, SIGNATURE_INCUBATION_CATEGORY, ItemRegistry.INCUBATION_PEDESTAL.get());
        addWorkstation(registry, SIGNATURE_INCUBATION_CATEGORY, ItemRegistry.SALT_VESSEL.get());
        addWorkstation(registry, SIGNATURE_INCUBATION_CATEGORY, ItemRegistry.MERCURY_VESSEL.get());
        addWorkstation(registry, SIGNATURE_INCUBATION_CATEGORY, ItemRegistry.SULFUR_VESSEL.get());
        addWorkstation(registry, SIGNATURE_INCUBATION_CATEGORY, ItemRegistry.SULFUR_REGULATOR.get());
        addWorkstation(registry, SIGNATURE_INCUBATION_CATEGORY, ItemRegistry.SALT_SELECTOR.get());
        addWorkstation(registry, SIGNATURE_INCUBATION_CATEGORY, ItemRegistry.MERCURY_SELECTOR.get());
        for (var recipe : TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SIGNATURE_INCUBATION.get(), level)) {
            registry.addRecipe(new SignatureIncubationEmiRecipe(recipe));
        }

        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.LIQUEFACTION.get())) {
            registry.addCategory(LIQUEFACTION_CATEGORY);
            addWorkstation(registry, LIQUEFACTION_CATEGORY, ItemRegistry.LIQUEFACTION_CAULDRON.get());
            for (var recipe : TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.LIQUEFACTION.get(), level)) {
                registry.addRecipe(new LiquefactionEmiRecipe(recipe));
            }
        }

        registry.addCategory(SULFUR_EXTRACTION_CATEGORY);
        addWorkstation(registry, SULFUR_EXTRACTION_CATEGORY, ItemRegistry.MACERATION_VESSEL.get());
        for (var recipe : TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SULFUR_EXTRACTION.get(), level)) {
            registry.addRecipe(new SulfurExtractionEmiRecipe(recipe));
        }

        if (!LegacyContent.isLegacyRecipeType(RecipeTypeRegistry.REFORMATION.get())) {
            registry.addCategory(REFORMATION_CATEGORY);
            addWorkstation(registry, REFORMATION_CATEGORY, ItemRegistry.SULFURIC_FLUX_EMITTER.get());
            for (var recipe : TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.REFORMATION.get(), level)) {
                registry.addRecipe(new ReformationEmiRecipe(recipe));
            }
        }

        registry.addRecipe(new EmiInfoRecipe(
                        List.of(EmiStack.of(Items.LAVA_BUCKET)),
                        List.of(
                                Component.translatable(TheurgyConstants.I18n.EMI.HEADER).withStyle(ChatFormatting.BOLD),
                                Component.translatable(TheurgyConstants.I18n.EMI.INFO_LAVA_BUCKET)
                        ),
                        Theurgy.loc("emi/laval_bucket")
                )
        );

        registry.addRecipe(new EmiInfoRecipe(
                        List.of(EmiStack.of(Items.WATER_BUCKET)),
                        List.of(
                                Component.translatable(TheurgyConstants.I18n.EMI.HEADER).withStyle(ChatFormatting.BOLD),
                                Component.translatable(TheurgyConstants.I18n.EMI.INFO_WATER_BUCKET)
                        ),
                        Theurgy.loc("emi/water_bucket")
                )
        );

        registry.addRecipe(new EmiInfoRecipe(
                        List.of(EmiStack.of(ItemRegistry.SAL_AMMONIAC_BUCKET)),
                        List.of(
                                Component.translatable(TheurgyConstants.I18n.EMI.HEADER).withStyle(ChatFormatting.BOLD),
                                Component.translatable(TheurgyConstants.I18n.EMI.INFO_SAL_AMMONIAC_BUCKET)
                        ),
                        Theurgy.loc("emi/sal_ammoniac_bucket")
                )
        );

    }

    @Override
    public void initialize(EmiInitRegistry registry) {
        var level = Minecraft.getInstance().level;

        // Hide all legacy content (machines and materials) from EMI.
        LegacyContent.items().forEach(item -> registry.disableStack(EmiStack.of(item)));

        //now remove sulfurs that have no recipe -> otherwise we see "no source" sulfurs in tag recipes
        //See also Theurgy.Client#onRecipesUpdated
        var liquefactionRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.LIQUEFACTION.get(), level);
        var sulfursWithoutRecipe = SulfurRegistry.SULFURS.getEntries().stream()
                .map(DeferredHolder::get)
                .map(AlchemicalSulfurItem.class::cast)
                .filter(sulfur -> liquefactionRecipes.stream().noneMatch(r -> r.value().getResultItem(RegistryAccess.EMPTY) != null && r.value().getResultItem(RegistryAccess.EMPTY).getItem() == sulfur)).map(EmiStack::of).toList();

        sulfursWithoutRecipe.forEach(registry::disableStack);
    }

}
