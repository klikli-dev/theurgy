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
import com.klikli_dev.theurgy.content.apparatus.multiblock.exaltation.ExaltationConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationConstants;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.world.item.crafting.Ingredient;

public class ExaltationApparatusEntry extends EntryProvider {

    public static final String ENTRY_ID = "exaltation_apparatus";

    public ExaltationApparatusEntry(CategoryProvider parent) {
        super(parent);
    }

    @Override
    protected void generatePages() {
        this.page("intro", () -> BookSpotlightPageModel.create()
                .withItem(Ingredient.of(ItemRegistry.ALUDEL.get()))
                .withText(this.context().pageText()));
        this.pageText("""
                        The **Exaltation Apparatus** purifies mercury up its tiers in the alchemists' sublimation vessel, the {0}.\\
                        \\
                        It turns **4 Crude Mercury** into **1 Refined Mercury**, and **4 Refined Mercury** into **1 Sublimated Mercury**. Mercury never drops a tier.
                        """,
                this.itemLink(ItemRegistry.ALUDEL.get()));

        this.page("minimal_build", () -> BookMultiblockPageModel.create()
                .withVisualizeButton(true)
                .withMultiblockId(Theurgy.loc("placement/exaltation_minimal")));

        this.page("ratios", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Tiers & Ratios");
        this.pageText("Every batch moves mercury up exactly one tier:\n"
                        + "- **Crude -> Refined**: **" + ExaltationConstants.REFINE_INPUT_COUNT + ":" + ExaltationConstants.REFINE_OUTPUT_COUNT
                        + "** (" + (ExaltationConstants.REFINE_TIME_TICKS / 20) + "s base)\n"
                        + "- **Refined -> Sublimated**: **" + ExaltationConstants.SUBLIMATE_INPUT_COUNT + ":" + ExaltationConstants.SUBLIMATE_OUTPUT_COUNT
                        + "** (" + (ExaltationConstants.SUBLIMATE_TIME_TICKS / 20) + "s base)\n\n"
                        + "Crude Mercury comes from the Distillation Chamber (and from fermented organic matter). "
                        + "Refined and Sublimated Mercury are made here.\n");

        this.page("heat", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Heat & Tier Gates");
        this.pageText("Each aludel sits on a heater and needs stronger heat for higher tiers:\n"
                        + "- **Refined**: bellows blowing into the heater, or a {0}.\n"
                        + "- **Sublimated**: a {0} plus an adjacent {1} facing the aludel, fed with mercury flux ("
                        + IncubationConstants.FLUX_COIL_CONSUMPTION_PER_TICK + " flux/tick).\n\n"
                        + "The centrifuge stack must be complete and driven by motion from a Steam or Mercurial Engine. "
                        + "If heat, motion or flux is missing, the batch pauses and keeps its progress.\n",
                this.itemLink(ItemRegistry.MERCURIAL_HEATER.get()),
                this.itemLink(ItemRegistry.FLUX_COIL.get()));

        this.page("controls", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Input, Motion & Output");
        this.pageText("""
                        Place each {0} directly on a heater, with a complete 3-block centrifuge ({1}, {2}, {3}) connected through brass pipes to a {4}. The centrifuge motor needs a pulley and drive belt to a running engine.

                        - Right-click any face with Crude or Refined Mercury (or use hoppers/pipes) to insert it.
                        - Right-click the **front face** with an empty hand to take waiting mercury out.
                        - Finished mercury is deposited into a collector; a full collector stalls the batch.
                        - Extra aludels on their own heaters run batches in parallel.
                        """,
                this.itemLink(ItemRegistry.ALUDEL.get()),
                this.itemLink(ItemRegistry.CENTRIFUGE_MOTOR.get()),
                this.itemLink(ItemRegistry.CENTRIFUGE_CHAMBER.get()),
                this.itemLink(ItemRegistry.CENTRIFUGE_CAP.get()),
                this.itemLink(ItemRegistry.COLLECTOR.get()));

        this.page("full_build", () -> BookMultiblockPageModel.create()
                .withVisualizeButton(true)
                .withMultiblockId(Theurgy.loc("placement/exaltation_full")));
    }

    @Override
    protected String entryName() {
        return "Exaltation Apparatus";
    }

    @Override
    protected String entryDescription() {
        return "Raise mercury up its purity tiers";
    }

    @Override
    protected GuiSprite entryBackground() {
        return EntryBackground.DEFAULT;
    }

    @Override
    protected BookIconModel entryIcon() {
        return BookIconModel.create(ItemRegistry.ALUDEL.get());
    }

    @Override
    protected String entryId() {
        return ENTRY_ID;
    }
}
