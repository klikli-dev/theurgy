// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.book.apparatus.spagyrics;

import com.klikli_dev.modonomicon.api.datagen.CategoryProvider;
import com.klikli_dev.modonomicon.api.datagen.EntryBackground;
import com.klikli_dev.modonomicon.api.datagen.EntryProvider;
import com.klikli_dev.modonomicon.api.datagen.book.BookIconModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookMultiblockPageModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookSpotlightPageModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookTextPageModel;
import com.klikli_dev.modonomicon.client.gui.book.theme.GuiSprite;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.fermenter.FermentationConstants;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.world.item.crafting.Ingredient;

public class FermentationApparatusEntry extends EntryProvider {

    public static final String ENTRY_ID = "fermentation_apparatus";

    public FermentationApparatusEntry(CategoryProvider parent) {
        super(parent);
    }

    @Override
    protected void generatePages() {
        this.page("intro", () -> BookSpotlightPageModel.create()
                .withItem(Ingredient.of(ItemRegistry.FERMENTER.get()))
                .withText(this.context().pageText()));
        this.pageText("""
                        The **Fermentation Apparatus** pre-processes organic crops, flora, and mob drops into {0}, multiplying the **Fermentative Sulfur** and **Crude Mercury** you can extract from them.\\
                        \\
                        It requires no heat — only water, a {1}, and rotational motion driving the grinder.
                        """,
                this.itemLink(ItemRegistry.FERMENTED_MATTER.get()),
                this.itemLink(ItemRegistry.GRINDER.get()));

        this.page("build", () -> BookMultiblockPageModel.create()
                .withVisualizeButton(true)
                .withMultiblockId(Theurgy.loc("placement/fermentation_apparatus")));

        this.page("yields", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Processing & Yields");
        this.pageText("Each organic input is ground first, then fermented in **"
                        + FermentationConstants.DEFAULT_WATER_AMOUNT + " mB** of water ("
                        + (FermentationConstants.BASE_TIME_TICKS / 20) + "s base).\n\n"
                        + "- **Maceration Vessel**: 1 Fermented Matter → **"
                        + FermentationConstants.FERMENTED_MATTER_SULFUR_YIELD + " Fermentative Sulfur**\n"
                        + "- **Distillation Chamber**: 1 Fermented Matter → **"
                        + FermentationConstants.FERMENTED_MATTER_MERCURY_YIELD + " Crude Mercury**\n\n"
                        + "Extra fermenters run batches in parallel; extra grinders speed up grinding. "
                        + "Once a batch starts fermenting, it finishes even if motion stops."
        );

        this.page("controls", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Input & Motion");
        this.pageText("""
                        The preview shows the two {2} facing each other across the gap (drive belts are not shown in previews): right-click one pulley, then the other with a **Drive Belt** to link the {3} to the {0}. Without motion, grinding pauses and the apparatus reports the reason.

                        - The {3} runs off its own {4}, heated boiler, and water tank.
                        - Right-click the {1} or {0} with a valid organic item (or pipe it in).
                        - Right-click with an empty hand to retrieve waiting input items.
                        """,
                this.itemLink(ItemRegistry.GRINDER.get()),
                this.itemLink(ItemRegistry.FERMENTER.get()),
                this.itemLink(ItemRegistry.PULLEY.get()),
                this.itemLink(ItemRegistry.STEAM_ENGINE.get()),
                this.itemLink(ItemRegistry.BOILER.get()));
    }

    @Override
    protected String entryName() {
        return "Fermentation Apparatus";
    }

    @Override
    protected String entryDescription() {
        return "Boost organic sulfur and mercury yields";
    }

    @Override
    protected BookIconModel entryIcon() {
        return BookIconModel.create(ItemRegistry.FERMENTER.get());
    }

    @Override
    protected String entryId() {
        return ENTRY_ID;
    }

    @Override
    protected GuiSprite entryBackground() {
        return EntryBackground.DEFAULT;
    }
}
