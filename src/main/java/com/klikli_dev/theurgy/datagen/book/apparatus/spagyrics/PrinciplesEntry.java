// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.book.apparatus.spagyrics;

import com.klikli_dev.modonomicon.api.datagen.CategoryProvider;
import com.klikli_dev.modonomicon.api.datagen.EntryBackground;
import com.klikli_dev.modonomicon.api.datagen.EntryProvider;
import com.klikli_dev.modonomicon.api.datagen.book.BookIconModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookSpotlightPageModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookTextPageModel;
import com.klikli_dev.modonomicon.client.gui.book.theme.GuiSprite;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.world.item.crafting.Ingredient;

public class PrinciplesEntry extends EntryProvider {

    public static final String ENTRY_ID = "principles";

    public PrinciplesEntry(CategoryProvider parent) {
        super(parent);
    }

    @Override
    protected void generatePages() {
        this.page("intro", () -> BookSpotlightPageModel.create()
                .withItem(Ingredient.of(ItemRegistry.METALLIC_SALT.get()))
                .withText(this.context().pageText()));
        this.pageText("""
                Multiblock apparatus work with the three alchemical principles: **Salt**, **Sulfur**, and **Mercury**.\\
                Every incubation recipe combines one Salt domain, one Mercury purity tier, and one to three dialed Sulfur aspects drawn from Sulfur Vessels.
                """);

        this.page("salt", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Salt: 6 Domains");
        this.pageText("""
                Salt defines the material body of an item. There are six domains across four tiers:
                - **Vegetal** (Tier 1): wood, crops, flora
                - **Animus** (Tier 1): creatures, flesh, mob drops
                - **Strata** (Tier 2): stone, earth, mineral dust
                - **Metallic** (Tier 3): ores and base metals
                - **Crystalline** (Tier 3): gems and ordered lattices
                - **Aetheric** (Tier 4): netherite and transcendent matter
                """);

        this.page("sulfur", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Sulfur: 6 Aspects");
        this.pageText("""
                Sulfur shapes the qualities of matter. There are six aspects:
                - **Fermentative**: life, growth, wood, food
                - **Caloric**: fuel, heat, redstone, blaze
                - **Solar**: gold, glowstone, honey, radiance
                - **Fixative**: iron, copper, zinc, stone, obsidian
                - **Vitreous**: gems, quartz, lapis, glass, ice
                - **Umbral**: void, decay, bone, ender, netherite
                """);

        this.page("mercury", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Mercury: 3 Tiers");
        this.pageText("""
                Mercury sets the purity required to bind a signature. There are three tiers:
                - **Crude** (Tier 1): common matter
                - **Refined** (Tier 2): noble and volatile matter
                - **Sublimated** (Tier 3): precious and aetheric matter

                Distillation extracts **Crude Mercury**; higher tiers are made in the Exaltation Apparatus: 4 Crude Mercury become 1 Refined Mercury, and 4 Refined Mercury become 1 Sublimated Mercury.
                """);

        this.page("extraction", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Extracting Principles");
        this.pageText("""
                        Each principle is extracted by its own multiblock apparatus:
                - {0}: extracts **Salt**.
                - {1}: dissolves items in Sal Ammoniac to extract **Sulfur**.
                - {2}: extracts **Crude Mercury**.
                - {3}: converts salt domains one hop at a time and makes **Aetheric Salt** obtainable.
                - {4}: ferments organic matter to multiply **Fermentative Sulfur** and **Crude Mercury** yields.
                - {5}: exalts mercury up its purity tiers to make **Refined** and **Sublimated Mercury**.
                - {6}: shifts sulfur aspects along the six-aspect wheel, 1:1.
                \\
                \\
                Check JEI to see what each item breaks down into.
                """,
                this.itemLink(ItemRegistry.CALCINATION_KILN.get()),
                this.itemLink(ItemRegistry.MACERATION_VESSEL.get()),
                this.itemLink(ItemRegistry.DISTILLATION_CHAMBER.get()),
                this.itemLink(ItemRegistry.DIGESTION_VESSEL.get()),
                this.itemLink(ItemRegistry.FERMENTER.get()),
                this.itemLink(ItemRegistry.ALUDEL.get()),
                this.itemLink(ItemRegistry.REFORMATION_STILL.get())
        );
    }

    @Override
    protected String entryName() {
        return "The Three Principles";
    }

    @Override
    protected String entryDescription() {
        return "Salt, Sulfur, and Mercury";
    }

    @Override
    protected GuiSprite entryBackground() {
        return EntryBackground.DEFAULT;
    }

    @Override
    protected BookIconModel entryIcon() {
        return BookIconModel.create(ItemRegistry.METALLIC_SALT.get());
    }

    @Override
    protected String entryId() {
        return ENTRY_ID;
    }
}
