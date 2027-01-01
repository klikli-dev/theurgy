// SPDX-FileCopyrightText: 2023 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.registry;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.item.divinationrod.DivinationRodItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

@SuppressWarnings({"deprecation", "removal"})
public class CreativeModeTabRegistry {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Theurgy.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> THEURGY = CREATIVE_MODE_TABS.register(Theurgy.MODID, () -> CreativeModeTab.builder()
            .withTabsBefore(CreativeModeTabs.COMBAT)
            .icon(() -> ItemRegistry.EMPTY_JAR_ICON.get().getDefaultInstance())
            .title(Component.translatable(TheurgyConstants.I18n.ITEM_GROUP))
            .displayItems((parameters, output) -> {
                DivinationRodItem.registerCreativeModeTabs(List.of(
                        ItemRegistry.DIVINATION_ROD_T1.get(),
                        ItemRegistry.DIVINATION_ROD_T2.get(),
                        ItemRegistry.DIVINATION_ROD_T3.get(),
                        ItemRegistry.DIVINATION_ROD_T4.get(),
                        ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_ABUNDANT.get(),
                        ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_COMMON.get(),
                        ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_RARE.get(),
                        ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_PRECIOUS.get(),
                        ItemRegistry.AMETHYST_DIVINATION_ROD.get()
                ), output);

                output.accept(ItemRegistry.SAL_AMMONIAC_BUCKET.get());
                output.accept(ItemRegistry.COPPER_WIRE.get());
                output.accept(ItemRegistry.MERCURIAL_WAND.get());
                output.accept(ItemRegistry.LIST_FILTER.get());
                output.accept(ItemRegistry.ATTRIBUTE_FILTER.get());

                output.accept(ItemRegistry.MERCURY_SHARD.get());
                output.accept(ItemRegistry.MERCURY_CRYSTAL.get());

                output.accept(ItemRegistry.VEGETAL_SALT.get());
                output.accept(ItemRegistry.ANIMUS_SALT.get());
                output.accept(ItemRegistry.STRATA_SALT.get());
                output.accept(ItemRegistry.METALLIC_SALT.get());
                output.accept(ItemRegistry.CRYSTALLINE_SALT.get());
                output.accept(ItemRegistry.AETHERIC_SALT.get());

                output.accept(ItemRegistry.FERMENTATIVE_SULFUR.get());
                output.accept(ItemRegistry.CALORIC_SULFUR.get());
                output.accept(ItemRegistry.SOLAR_SULFUR.get());
                output.accept(ItemRegistry.FIXATIVE_SULFUR.get());
                output.accept(ItemRegistry.VITREOUS_SULFUR.get());
                output.accept(ItemRegistry.UMBRAL_SULFUR.get());

                output.accept(ItemRegistry.CRUDE_MERCURY.get());
                output.accept(ItemRegistry.REFINED_MERCURY.get());
                output.accept(ItemRegistry.SUBLIMATED_MERCURY.get());

                output.accept(ItemRegistry.RAW_ZINC.get());
                output.accept(ItemRegistry.ZINC_ORE.get());
                output.accept(ItemRegistry.DEEPSLATE_ZINC_ORE.get());
                output.accept(ItemRegistry.ZINC_INGOT.get());
                output.accept(ItemRegistry.ZINC_NUGGET.get());
                output.accept(ItemRegistry.RAW_ZINC_BLOCK.get());
                output.accept(ItemRegistry.ZINC_BLOCK.get());
                output.accept(ItemRegistry.BRASS_INGOT.get());
                output.accept(ItemRegistry.BRASS_NUGGET.get());
                output.accept(ItemRegistry.BRASS_BLOCK.get());
                output.accept(ItemRegistry.BRASS_PIPE.get());

                output.accept(ItemRegistry.SAL_AMMONIAC_CRYSTAL.get());
                output.accept(ItemRegistry.SAL_AMMONIAC_ORE.get());
                output.accept(ItemRegistry.DEEPSLATE_SAL_AMMONIAC_ORE.get());
                output.accept(ItemRegistry.PURIFIED_GOLD.get());
                output.accept(ItemRegistry.FERMENTATION_STARTER.get());
                output.accept(ItemRegistry.CRYSTALLIZED_WATER.get());
                output.accept(ItemRegistry.CRYSTALLIZED_LAVA.get());

                output.accept(ItemRegistry.CALCINATION_OVEN.get());
                output.accept(ItemRegistry.HEATER.get());
                output.accept(ItemRegistry.MERCURIAL_HEATER.get());
                output.accept(ItemRegistry.CALCINATION_KILN.get());
                output.accept(ItemRegistry.CRUCIBLE.get());
                output.accept(ItemRegistry.CRYSTALLIZER.get());
                output.accept(ItemRegistry.DISTILLATION_CHAMBER.get());
                output.accept(ItemRegistry.MACERATION_VESSEL.get());
                output.accept(ItemRegistry.PELICAN_VESSEL.get());
                output.accept(ItemRegistry.PELICAN_SIPHON.get());
                output.accept(ItemRegistry.SAL_AMMONIAC_ACCUMULATOR.get());
                output.accept(ItemRegistry.SAL_AMMONIAC_CONDENSER.get());
                output.accept(ItemRegistry.INCUBATION_PEDESTAL.get());
                output.accept(ItemRegistry.INCUBATION_CHAMBER.get());
                output.accept(ItemRegistry.DIGESTION_VESSEL.get());
                output.accept(ItemRegistry.FERMENTER.get());
                output.accept(ItemRegistry.ALUDEL.get());
                output.accept(ItemRegistry.REFORMATION_STILL.get());
                output.accept(ItemRegistry.FERMENTED_MATTER.get());
                output.accept(ItemRegistry.SALT_VESSEL.get());
                output.accept(ItemRegistry.MERCURY_VESSEL.get());
                output.accept(ItemRegistry.SULFUR_VESSEL.get());
                output.accept(ItemRegistry.SULFUR_REGULATOR.get());
                output.accept(ItemRegistry.COAGULATION_MOLD.get());
                output.accept(ItemRegistry.FLUX_COIL.get());
                output.accept(ItemRegistry.CENTRIFUGE_MOTOR.get());
                output.accept(ItemRegistry.CENTRIFUGE_CHAMBER.get());
                output.accept(ItemRegistry.CENTRIFUGE_CAP.get());
                output.accept(ItemRegistry.TANK.get());
                output.accept(ItemRegistry.STEAM_ENGINE.get());
                output.accept(ItemRegistry.MERCURIAL_ENGINE.get());
                output.accept(ItemRegistry.MERCURIAL_ENGINE_PEDESTAL.get());
                output.accept(ItemRegistry.BOILER.get());
                output.accept(ItemRegistry.BELLOWS.get());
                output.accept(ItemRegistry.GRINDER.get());
                output.accept(ItemRegistry.HAND_CRANK.get());
                output.accept(ItemRegistry.PUMP.get());
                output.accept(ItemRegistry.PULLEY.get());
                output.accept(ItemRegistry.GEARBOX.get());
                output.accept(ItemRegistry.DRIVE_BELT.get());
                output.accept(ItemRegistry.COLLECTOR.get());
                output.accept(ItemRegistry.PYROMANTIC_BRAZIER.get());
                output.accept(ItemRegistry.LIQUEFACTION_CAULDRON.get());
                output.accept(ItemRegistry.DISTILLER.get());
                output.accept(ItemRegistry.INCUBATOR.get());
                output.accept(ItemRegistry.INCUBATOR_MERCURY_VESSEL.get());
                output.accept(ItemRegistry.INCUBATOR_SALT_VESSEL.get());
                output.accept(ItemRegistry.INCUBATOR_SULFUR_VESSEL.get());

                output.accept(ItemRegistry.LOGISTICS_NEXUS.get());

                output.accept(ItemRegistry.MERCURY_CATALYST.get());
                output.accept(ItemRegistry.EXCITATION_COIL.get());
                output.accept(ItemRegistry.MERCURY_CAPACITOR.get());
                output.accept(ItemRegistry.MERCURY_FLUX_BATTERY.get());
                output.accept(ItemRegistry.CALORIC_FLUX_EMITTER.get());

                output.accept(ItemRegistry.SULFURIC_FLUX_EMITTER.get());
                output.accept(ItemRegistry.MERCURY_FLUX_TRANSMITTER.get());
                output.accept(ItemRegistry.MERCURY_FLUX_RELAY.get());
                output.accept(ItemRegistry.MERCURY_FLUX_RECEIVER.get());
                output.accept(ItemRegistry.REFORMATION_SOURCE_PEDESTAL.get());
                output.accept(ItemRegistry.REFORMATION_TARGET_PEDESTAL.get());
                output.accept(ItemRegistry.REFORMATION_RESULT_PEDESTAL.get());

                output.accept(ItemRegistry.FERMENTATION_VAT.get());
                output.accept(ItemRegistry.DIGESTION_VAT.get());

                output.accept(ItemRegistry.LOGISTICS_ITEM_CONNECTOR.get());
                output.accept(ItemRegistry.LOGISTICS_CONNECTION_NODE.get());

                output.accept(ItemRegistry.LOGISTICS_FLUID_CONNECTOR.get());
                output.accept(ItemRegistry.LOGISTICS_CAPABILITY_PROBE.get());
                output.accept(ItemRegistry.LOGISTICS_CAPABILITY_PROXY.get());
                output.accept(ItemRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get());

                output.accept(ItemRegistry.THE_HERMETICA.get());
                //Deprecated legacy emitter kept at the end of the creative tab for existing worlds.
                output.accept(ItemRegistry.MERCURY_FLUX_EMITTER.get());
            }).build());

}
