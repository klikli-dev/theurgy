// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.book.apparatus.spagyrics;

import com.klikli_dev.modonomicon.api.datagen.CategoryProvider;
import com.klikli_dev.modonomicon.api.datagen.EntryBackground;
import com.klikli_dev.modonomicon.api.datagen.EntryProvider;
import com.klikli_dev.modonomicon.api.datagen.book.BookIconModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookCraftingRecipePageModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookMultiblockPageModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookSpotlightPageModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookTextPageModel;
import com.klikli_dev.modonomicon.client.gui.book.theme.GuiSprite;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.world.item.crafting.Ingredient;

public class CrucibleEntry extends EntryProvider {

    public static final String ENTRY_ID = "crucible";

    public CrucibleEntry(CategoryProvider parent) {
        super(parent);
    }

    @Override
    protected void generatePages() {
        this.page("intro", () -> BookSpotlightPageModel.create()
                .withItem(Ingredient.of(ItemRegistry.CRUCIBLE.get()))
                .withText(this.context().pageText()));
        this.pageText("""
                The **Crucible** is the alchemist's first vessel. It performs the whole Work crudely in one pot: the fire burns off impurities and the principles reunite before anyone ever sees them.\\ \\
                Place it over **fire**, a **lit campfire**, **lava**, or a **Heater**. All heat sources drive it at the same slow speed.
                """);

        this.page("recipe", () -> BookCraftingRecipePageModel.create()
                .withRecipeId1(Theurgy.loc("crafting/shaped/crucible"))
                .withRecipeId2(Theurgy.loc("crafting/shaped/hand_crank"))
                .withText(this.context().pageText()));
        this.pageText("""
                Neither the Crucible nor the Wind-Up Hand Crank requires Alchemical Brass. Use the Crucible to alloy **Copper** and **Zinc** into **Alchemical Brass**, which unlocks the larger apparatus.
                """);

        this.page("multiblock", () -> BookMultiblockPageModel.create()
                .withVisualizeButton(false)
                .withMultiblockId(Theurgy.loc("placement/crucible_grinder")));

        this.page("grinder_and_crank", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Grinder & Wind-Up Hand Crank");
        this.pageText("""
                Connect a {0} to the {1} with a {3} between their side sockets. Raw ore put into the Crucible is then ground first, raising the yield from **1.5** to **2 ingots per raw ore**. Alloying copper and zinc is not affected. Without power the Crucible still refines its own input at **1.5** ingots per raw ore.\\ \\
                Attach a {2} to a horizontal drive socket of the Grinder (or of any machine) and **hold right-click for about 3 seconds** to raise the counterweight for **60 seconds** for one Grinder. The weight only drops for motion actually delivered, so two Crucibles sharing one Grinder use it up twice as fast. A pulley on the back of the Hand Crank drives belts and gearboxes like an engine.
                """,
                this.itemLink(ItemRegistry.GRINDER.get()),
                this.itemLink(ItemRegistry.CRUCIBLE.get()),
                this.itemLink(ItemRegistry.HAND_CRANK.get()),
                this.itemLink(ItemRegistry.BRASS_PIPE.get()));

        this.page("yields", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("From Crucible to Apparatus");
        this.pageText("""
                The proper apparatus separates and preserves the principles, which lets you improve the yield:
                - **Furnace:** 1 ingot per raw ore
                - **Crucible:** 1.5 ingots per raw ore
                - **Crucible + Grinder:** 2 ingots per raw ore
                - **Proper setup (basic):** 2, powered and faster
                - **+ Pelican:** 3 ingots per raw ore
                - **+ Pelican & Mold:** 4 ingots per raw ore

                The Crucible cannot be upgraded into a Calcination Kiln; keep it around for alloying Alchemical Brass.\\ \\
                Several Crucibles can share one Grinder through brass pipes. The Grinder grinds for all of them in turn, uses twice the motion for two Crucibles and shares the ground ore fairly.
                """);
    }

    @Override
    protected String entryName() {
        return "Crucible & Hand Crank";
    }

    @Override
    protected String entryDescription() {
        return "Early ore refining and Alchemical Brass alloying";
    }

    @Override
    protected GuiSprite entryBackground() {
        return EntryBackground.DEFAULT;
    }

    @Override
    protected BookIconModel entryIcon() {
        return BookIconModel.create(ItemRegistry.CRUCIBLE.get());
    }

    @Override
    protected String entryId() {
        return ENTRY_ID;
    }
}
