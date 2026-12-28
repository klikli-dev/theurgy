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
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationConstants;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.world.item.crafting.Ingredient;

public class IncubationApparatusEntry extends EntryProvider {

    public static final String ENTRY_ID = "incubation_apparatus";

    public IncubationApparatusEntry(CategoryProvider parent) {
        super(parent);
    }

    @Override
    protected void generatePages() {
        this.page("intro", () -> BookSpotlightPageModel.create()
                .withItem(Ingredient.of(ItemRegistry.INCUBATION_PEDESTAL.get()))
                .withText(this.context().pageText()));
        this.pageText("""
                        The **Incubation Apparatus** recombines a Salt, a Mercury, and one to three dialed Sulfur types into real items.\\
                        \\
                        Each item has an exact signature. Ratios are never reduced, so Dial 2 and Dial 4 are different recipes.\\
                        \\
                        Every incubation tower is a {0} on a heater, with a {1} on top of it. Without the glass the tower pauses and keeps its item.
                        """,
                this.itemLink(ItemRegistry.INCUBATION_PEDESTAL.get()),
                this.itemLink(ItemRegistry.INCUBATION_CHAMBER.get())
        );

        this.page("minimal_build", () -> BookMultiblockPageModel.create()
                .withVisualizeButton(true)
                .withMultiblockId(Theurgy.loc("placement/incubation_minimal")));

        this.page("reading_jei", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Reading Signatures & Dials");
        this.pageText("""
                        Open a recipe in JEI under **Incubation**. It shows one Salt, one Mercury, and one slot per {0}. The count equals the dial; sulfur is stored in a {1}.

                        - Right-click a vessel with a principle to insert and lock it.
                        - Right-click a {0} with any sulfur to set its type (not consumed).
                        - Click its front with an empty hand to step parts: **1 -> 2 -> 3 -> 4 -> 1**.
                        - Sneak + right-click a {0} with an empty hand to clear its type.
                        - Empty-hand a vessel to take items out, and again once empty to unlock.
                        """,
                this.itemLink(ItemRegistry.SULFUR_REGULATOR.get()),
                this.itemLink(ItemRegistry.SULFUR_VESSEL.get())
        );

        this.page("example_iron", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Example: Iron Ingot");
        this.pageText("""
                        To incubate an **Iron Ingot** (6 seconds):
                        - {0}: 1x {1}
                        - {2}: 1x {3}
                        - {4}: 3x {5}
                        - {6}: {5}, dial set to **3**
                        - Heat: any heater (Crude tier)

                        {6} blocks mount into your brass pipe line and connect on all sides except their front dial. Extra sulfur vessels stocked for other types stay idle.
                        """,
                this.itemLink(ItemRegistry.SALT_VESSEL.get()),
                this.itemLink(ItemRegistry.METALLIC_SALT.get()),
                this.itemLink(ItemRegistry.MERCURY_VESSEL.get()),
                this.itemLink(ItemRegistry.CRUDE_MERCURY.get()),
                this.itemLink(ItemRegistry.SULFUR_VESSEL.get()),
                this.itemLink(ItemRegistry.FIXATIVE_SULFUR.get()),
                this.itemLink(ItemRegistry.SULFUR_REGULATOR.get())
        );

        this.page("yield", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Yield & Upgrades");
        this.pageText("The minimal setup runs at **" + IncubationConstants.BASE_YIELD_PERCENT + "%%** base yield. "
                        + "Partial progress is saved per item, so nothing is wasted.\n"
                        + "- Add a {0} + {1} pair for **+" + IncubationConstants.PELICAN_YIELD_BONUS_PERCENT + "%%** yield.\n"
                        + "- Add a {2} for **+" + IncubationConstants.MOLD_YIELD_BONUS_PERCENT + "%%** yield.\n\n"
                        + "Together they reach **" + IncubationConstants.MAX_YIELD_PERCENT + "%%** yield.\n",
                this.itemLink(ItemRegistry.PELICAN_VESSEL.get()),
                this.itemLink(ItemRegistry.PELICAN_SIPHON.get()),
                this.itemLink(ItemRegistry.COAGULATION_MOLD.get())
        );

        this.page("tiers", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Heat & Tier Gates");
        this.pageText("Higher mercury tiers need stronger heat below the {0}:\n"
                        + "- **Crude**: any heater.\n"
                        + "- **Refined**: bellows on the heater, or a {1}.\n"
                        + "- **Sublimated**: a {1} plus an adjacent {2} fed with mercury flux ("
                        + IncubationConstants.FLUX_COIL_CONSUMPTION_PER_TICK + " flux/tick).\n\n"
                        + "Refined and Sublimated Mercury are made in the {3} (4 Crude -> 1 Refined, 4 Refined -> 1 Sublimated).\n",
                this.itemLink(ItemRegistry.INCUBATION_PEDESTAL.get()),
                this.itemLink(ItemRegistry.MERCURIAL_HEATER.get()),
                this.itemLink(ItemRegistry.FLUX_COIL.get()),
                this.itemLink(ItemRegistry.ALUDEL.get())
        );

        this.page("full_build", () -> BookMultiblockPageModel.create()
                .withVisualizeButton(true)
                .withMultiblockId(Theurgy.loc("placement/incubation_full")));

        this.page("troubleshooting", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Troubleshooting");
        this.pageText("""
                        Look at any part to see its on-screen status hint.\\
                        \\
                        To print full diagnostics to chat:
                        - On vessels and most parts: sneak + right-click with an empty hand.
                        - On a {0}: right-click any side but the front with an empty hand (sneak + right-click clears its type).

                        Diagnostics report missing parts (including a missing glass chamber), unset vessels, duplicate types, cold heaters, tier or flux problems, and full collectors.
                        """,
                this.itemLink(ItemRegistry.SULFUR_REGULATOR.get())
        );
    }

    @Override
    protected String entryName() {
        return "Incubation Apparatus";
    }

    @Override
    protected String entryDescription() {
        return "Incubation at Scale";
    }

    @Override
    protected GuiSprite entryBackground() {
        return EntryBackground.DEFAULT;
    }

    @Override
    protected BookIconModel entryIcon() {
        return BookIconModel.create(ItemRegistry.INCUBATION_PEDESTAL.get());
    }

    @Override
    protected String entryId() {
        return ENTRY_ID;
    }
}
