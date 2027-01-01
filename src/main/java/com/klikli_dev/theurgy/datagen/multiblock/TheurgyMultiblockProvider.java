// SPDX-FileCopyrightText: 2023 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.multiblock;

import com.klikli_dev.modonomicon.api.datagen.MultiblockProvider;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import net.minecraft.data.PackOutput;

public class TheurgyMultiblockProvider extends MultiblockProvider {

    public TheurgyMultiblockProvider(PackOutput packOutput) {
        super(packOutput, Theurgy.MODID);
    }

    @Override
    public void buildMultiblocks() {
        this.add(this.modLoc("placement/pyromantic_brazier"),
                new DenseMultiblockBuilder()
                        .layer("0")
                        .block('0', BlockRegistry.PYROMANTIC_BRAZIER)
                        .build()
        );

        this.add(this.modLoc("placement/crucible_grinder"),
                new DenseMultiblockBuilder()
                        .layer("0pG")
                        .block('0', BlockRegistry.CRUCIBLE)
                        .block('p', BlockRegistry.BRASS_PIPE)
                        .block('G', BlockRegistry.GRINDER)
                        .build()
        );

        this.add(this.modLoc("placement/calcination_oven"),
                new DenseMultiblockBuilder()
                        .layer("0")
                        .layer("b")
                        .block('b', BlockRegistry.PYROMANTIC_BRAZIER)
                        .block('0', BlockRegistry.CALCINATION_OVEN)
                        .build()
        );

        this.add(this.modLoc("placement/liquefaction_cauldron"),
                new DenseMultiblockBuilder()
                        .layer("0")
                        .layer("b")
                        .block('b', BlockRegistry.PYROMANTIC_BRAZIER)
                        .block('0', BlockRegistry.LIQUEFACTION_CAULDRON)
                        .build()
        );

        this.add(this.modLoc("placement/distiller"),
                new DenseMultiblockBuilder()
                        .layer("0")
                        .layer("b")
                        .block('b', BlockRegistry.PYROMANTIC_BRAZIER)
                        .block('0', BlockRegistry.DISTILLER)
                        .build()
        );

        this.add(this.modLoc("placement/incubator"),
                new DenseMultiblockBuilder()
                        .layer(
                                " M ", // West
                                "S0s", //South INCUBATOR North
                                "   "  //East
                        )
                        .layer(
                                "   ",
                                " b ",
                                "   "
                        )
                        .block('b', BlockRegistry.PYROMANTIC_BRAZIER)
                        .block('0', BlockRegistry.INCUBATOR, BlockRegistry.INCUBATOR, "[north=true,east=false,south=true,west=true]")
                        .block('M', BlockRegistry.INCUBATOR_MERCURY_VESSEL)
                        .block('S', BlockRegistry.INCUBATOR_SALT_VESSEL)
                        .block('s', BlockRegistry.INCUBATOR_SULFUR_VESSEL)
                        .build()
        );

        this.add(this.modLoc("placement/sal_ammoniac_accumulator"),
                new DenseMultiblockBuilder()
                        .layer("0")
                        .layer("b")
                        .block('b', BlockRegistry.SAL_AMMONIAC_ACCUMULATOR)
                        .block('0', BlockRegistry.SAL_AMMONIAC_CONDENSER)
                        .build()
        );

        this.add(this.modLoc("placement/incubation_minimal"),
                new DenseMultiblockBuilder()
                        .layer(
                                "   ",
                                " u ",
                                "   "
                        )
                        .layer(
                                "SMU",
                                "R0p",
                                "pCp"
                        )
                        .layer(
                                "   ",
                                " h ",
                                "   "
                        )
                        .block('h', BlockRegistry.HEATER)
                        .block('0', BlockRegistry.INCUBATION_PEDESTAL, BlockRegistry.INCUBATION_PEDESTAL, "[facing=south]")
                        .block('u', BlockRegistry.INCUBATION_CHAMBER, BlockRegistry.INCUBATION_CHAMBER, "[facing=south]")
                        .block('S', BlockRegistry.SALT_VESSEL)
                        .block('M', BlockRegistry.MERCURY_VESSEL)
                        .block('U', BlockRegistry.SULFUR_VESSEL)
                        .block('R', BlockRegistry.SULFUR_REGULATOR)
                        .block('C', BlockRegistry.COLLECTOR)
                        .block('p', BlockRegistry.BRASS_PIPE)
                        .build()
        );

        this.add(this.modLoc("placement/incubation_full"),
                new DenseMultiblockBuilder()
                        .layer(
                                "     ",
                                "  u  ",
                                "     "
                        )
                        .layer(
                                "SMUUU",
                                "Rf0pC",
                                "VKDpR"
                        )
                        .layer(
                                "     ",
                                "  h  ",
                                "     "
                        )
                        .block('h', BlockRegistry.MERCURIAL_HEATER)
                        .block('f', BlockRegistry.FLUX_COIL, BlockRegistry.FLUX_COIL, "[facing=east]")
                        .block('0', BlockRegistry.INCUBATION_PEDESTAL, BlockRegistry.INCUBATION_PEDESTAL, "[facing=south]")
                        .block('u', BlockRegistry.INCUBATION_CHAMBER, BlockRegistry.INCUBATION_CHAMBER, "[facing=south]")
                        .block('S', BlockRegistry.SALT_VESSEL)
                        .block('M', BlockRegistry.MERCURY_VESSEL)
                        .block('U', BlockRegistry.SULFUR_VESSEL)
                        .block('R', BlockRegistry.SULFUR_REGULATOR)
                        .block('C', BlockRegistry.COLLECTOR)
                        .block('V', BlockRegistry.PELICAN_VESSEL, BlockRegistry.PELICAN_VESSEL, "[facing=north]")
                        .block('K', BlockRegistry.PELICAN_SIPHON, BlockRegistry.PELICAN_SIPHON, "[facing=north]")
                        .block('D', BlockRegistry.COAGULATION_MOLD)
                        .block('p', BlockRegistry.BRASS_PIPE)
                        .build()
        );

        this.add(this.modLoc("placement/digestion_apparatus"),
                new DenseMultiblockBuilder()
                        .layer(
                                " 0   ",
                                " p   ",
                                "     "
                        )
                        .layer(
                                " bX  ",
                                "TpppC",
                                "KV   "
                        )
                        .layer(
                                " h   ",
                                "     ",
                                "     "
                        )
                        .block('h', BlockRegistry.HEATER, BlockRegistry.HEATER, "[facing=north]")
                        .block('b', BlockRegistry.BOILER, BlockRegistry.BOILER, "[facing=north]")
                        .block('0', BlockRegistry.DIGESTION_VESSEL, BlockRegistry.DIGESTION_VESSEL, "[facing=north]")
                        .block('T', BlockRegistry.TANK)
                        .block('C', BlockRegistry.COLLECTOR)
                        .block('X', BlockRegistry.CRYSTALLIZER)
                        .block('V', BlockRegistry.PELICAN_VESSEL, BlockRegistry.PELICAN_VESSEL, "[facing=south]")
                        .block('K', BlockRegistry.PELICAN_SIPHON, BlockRegistry.PELICAN_SIPHON, "[facing=south]")
                        .block('p', BlockRegistry.BRASS_PIPE)
                        .build()
        );

        this.add(this.modLoc("placement/fermentation_apparatus"),
                new DenseMultiblockBuilder()
                        .layer(
                                " 0    b ",
                                "TpppC pT",
                                "  Gq PE "
                        )
                        .layer(
                                "      h ",
                                "        ",
                                "        "
                        )
                        .block('h', BlockRegistry.HEATER, BlockRegistry.HEATER, "[facing=north]")
                        .block('b', BlockRegistry.BOILER, BlockRegistry.BOILER, "[facing=north]")
                        .block('0', BlockRegistry.FERMENTER, BlockRegistry.FERMENTER, "[facing=north]")
                        .block('G', BlockRegistry.GRINDER, BlockRegistry.GRINDER, "[facing=east]")
                        .block('q', BlockRegistry.PULLEY, BlockRegistry.PULLEY, "[facing=west]")
                        .block('P', BlockRegistry.PULLEY, BlockRegistry.PULLEY, "[facing=east]")
                        .block('T', BlockRegistry.TANK)
                        .block('C', BlockRegistry.COLLECTOR)
                        .block('E', BlockRegistry.STEAM_ENGINE, BlockRegistry.STEAM_ENGINE, "[facing=east]")
                        .block('p', BlockRegistry.BRASS_PIPE)
                        .build()
        );

        this.add(this.modLoc("placement/exaltation_minimal"),
                new DenseMultiblockBuilder()
                        .layer(
                                "      ",
                                " h pm ",
                                "      "
                        )
                        .layer(
                                "      ",
                                " 0ppc ",
                                "   pk "
                        )
                        .layer(
                                "      ",
                                "    a ",
                                "      "
                        )
                        .block('h', BlockRegistry.HEATER, BlockRegistry.HEATER, "[facing=north]")
                        .block('0', BlockRegistry.ALUDEL, BlockRegistry.ALUDEL, "[facing=north]")
                        .block('m', BlockRegistry.CENTRIFUGE_MOTOR, BlockRegistry.CENTRIFUGE_MOTOR, "[facing=east]")
                        .block('c', BlockRegistry.CENTRIFUGE_CHAMBER, BlockRegistry.CENTRIFUGE_CHAMBER, "[facing=north]")
                        .block('a', BlockRegistry.CENTRIFUGE_CAP, BlockRegistry.CENTRIFUGE_CAP, "[facing=north]")
                        .block('k', BlockRegistry.COLLECTOR, BlockRegistry.COLLECTOR, "[facing=north]")
                        .block('p', BlockRegistry.BRASS_PIPE)
                        .build()
        );

        this.add(this.modLoc("placement/exaltation_full"),
                new DenseMultiblockBuilder()
                        .layer(
                                "       ",
                                "  hbpm ",
                                "       "
                        )
                        .layer(
                                "       ",
                                " f0ppc ",
                                "    pk "
                        )
                        .layer(
                                "       ",
                                "     a ",
                                "       "
                        )
                        .block('h', BlockRegistry.MERCURIAL_HEATER, BlockRegistry.MERCURIAL_HEATER, "[facing=north]")
                        .block('b', BlockRegistry.BELLOWS, BlockRegistry.BELLOWS, "[facing=west]")
                        .block('f', BlockRegistry.FLUX_COIL, BlockRegistry.FLUX_COIL, "[facing=east]")
                        .block('0', BlockRegistry.ALUDEL, BlockRegistry.ALUDEL, "[facing=north]")
                        .block('m', BlockRegistry.CENTRIFUGE_MOTOR, BlockRegistry.CENTRIFUGE_MOTOR, "[facing=east]")
                        .block('c', BlockRegistry.CENTRIFUGE_CHAMBER, BlockRegistry.CENTRIFUGE_CHAMBER, "[facing=north]")
                        .block('a', BlockRegistry.CENTRIFUGE_CAP, BlockRegistry.CENTRIFUGE_CAP, "[facing=north]")
                        .block('k', BlockRegistry.COLLECTOR, BlockRegistry.COLLECTOR, "[facing=north]")
                        .block('p', BlockRegistry.BRASS_PIPE)
                        .build()
        );

        this.add(this.modLoc("placement/reformation_still_minimal"),
                new DenseMultiblockBuilder()
                        .layer(
                                "     ",
                                " f x ",
                                "     "
                        )
                        .layer(
                                "     ",
                                " 0ppk",
                                "     "
                        )
                        .block('f', BlockRegistry.FLUX_COIL, BlockRegistry.FLUX_COIL, "[facing=north]")
                        .block('0', BlockRegistry.REFORMATION_STILL, BlockRegistry.REFORMATION_STILL, "[facing=north]")
                        .block('x', BlockRegistry.CRYSTALLIZER, BlockRegistry.CRYSTALLIZER, "[facing=north]")
                        .block('k', BlockRegistry.COLLECTOR, BlockRegistry.COLLECTOR, "[facing=north]")
                        .block('p', BlockRegistry.BRASS_PIPE)
                        .build()
        );

        this.add(this.modLoc("placement/catalysation_minimal"),
                new DenseMultiblockBuilder()
                        .layer("0 rc")
                        .block('0', BlockRegistry.EXCITATION_COIL, BlockRegistry.EXCITATION_COIL, "[facing=north]")
                        .block('r', BlockRegistry.MERCURY_FLUX_RECEIVER, BlockRegistry.MERCURY_FLUX_RECEIVER, "[facing=west]")
                        .block('c', BlockRegistry.MERCURY_FLUX_BATTERY)
                        .build()
        );

        this.add(this.modLoc("placement/catalysation_full"),
                new DenseMultiblockBuilder()
                        .layer("0pgp1 rc")
                        .block('0', BlockRegistry.EXCITATION_COIL, BlockRegistry.EXCITATION_COIL, "[facing=north]")
                        .block('1', BlockRegistry.EXCITATION_COIL, BlockRegistry.EXCITATION_COIL, "[facing=north]")
                        .block('r', BlockRegistry.MERCURY_FLUX_RECEIVER, BlockRegistry.MERCURY_FLUX_RECEIVER, "[facing=west]")
                        .block('c', BlockRegistry.MERCURY_FLUX_BATTERY)
                        .block('p', BlockRegistry.BRASS_PIPE)
                        .block('g', BlockRegistry.GRINDER, BlockRegistry.GRINDER, "[facing=north]")
                        .build()
        );

        this.add(this.modLoc("placement/reformation_array"),
                new DenseMultiblockBuilder()
                        .layer(
                                "       s   ",
                                "           ",
                                "ce  0     r",
                                "           ",
                                "       s   "
                        )
                        .block('c', BlockRegistry.MERCURY_CATALYST)
                        .block('e', BlockRegistry.SULFURIC_FLUX_EMITTER, BlockRegistry.SULFURIC_FLUX_EMITTER, "[facing=south]")
                        .block('s', BlockRegistry.REFORMATION_SOURCE_PEDESTAL)
                        .block('r', BlockRegistry.REFORMATION_RESULT_PEDESTAL)
                        .block('0', BlockRegistry.REFORMATION_TARGET_PEDESTAL)
                        .build()
        );
    }
}
