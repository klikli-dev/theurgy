// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock;

import com.klikli_dev.theurgy.Theurgy;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * The function a part fills in an apparatus network (e.g. heater, tank). Roles only carry identity and a display name;
 * the stats and behaviour of a part come from its block entity.
 * <p>
 * Roles are plain values rather than registry entries. Concrete roles are added as the machines that use them are built.
 */
public record ApparatusRole(Identifier id) {

    public static final ApparatusRole HEATER = of("heater");
    public static final ApparatusRole TANK = of("tank");
    public static final ApparatusRole CALCINATION_KILN = of("calcination_kiln");
    public static final ApparatusRole CRUCIBLE = of("crucible");
    public static final ApparatusRole CRYSTALLIZER = of("crystallizer");
    public static final ApparatusRole COLLECTOR = of("collector");
    public static final ApparatusRole STEAM_ENGINE = of("steam_engine");
    public static final ApparatusRole MERCURIAL_ENGINE = of("mercurial_engine");
    public static final ApparatusRole MERCURIAL_ENGINE_PEDESTAL = of("mercurial_engine_pedestal");
    public static final ApparatusRole BOILER = of("boiler");
    public static final ApparatusRole BELLOWS = of("bellows");
    public static final ApparatusRole GRINDER = of("grinder");
    public static final ApparatusRole HAND_CRANK = of("hand_crank");
    public static final ApparatusRole PUMP = of("pump");
    public static final ApparatusRole DISTILLATION_CHAMBER = of("distillation_chamber");
    public static final ApparatusRole CENTRIFUGE_MOTOR = of("centrifuge_motor");
    public static final ApparatusRole CENTRIFUGE_CHAMBER = of("centrifuge_chamber");
    public static final ApparatusRole CENTRIFUGE_CAP = of("centrifuge_cap");
    public static final ApparatusRole MACERATION_VESSEL = of("maceration_vessel");
    public static final ApparatusRole PELICAN_VESSEL = of("pelican_vessel");
    public static final ApparatusRole PELICAN_SIPHON = of("pelican_siphon");
    public static final ApparatusRole SAL_AMMONIAC_ACCUMULATOR = of("sal_ammoniac_accumulator");
    public static final ApparatusRole SAL_AMMONIAC_CONDENSER = of("sal_ammoniac_condenser");
    public static final ApparatusRole INCUBATION_PEDESTAL = of("incubation_pedestal");
    public static final ApparatusRole INCUBATION_CHAMBER = of("incubation_chamber");
    public static final ApparatusRole DIVINATION_CRADLE = of("divination_cradle");
    public static final ApparatusRole SALT_VESSEL = of("salt_vessel");
    public static final ApparatusRole MERCURY_VESSEL = of("mercury_vessel");
    public static final ApparatusRole SULFUR_VESSEL = of("sulfur_vessel");
    public static final ApparatusRole SULFUR_REGULATOR = of("sulfur_regulator");
    public static final ApparatusRole SALT_SELECTOR = of("salt_selector");
    public static final ApparatusRole MERCURY_SELECTOR = of("mercury_selector");
    public static final ApparatusRole COAGULATION_MOLD = of("coagulation_mold");
    public static final ApparatusRole FLUX_COIL = of("flux_coil");
    public static final ApparatusRole DIGESTION_VESSEL = of("digestion_vessel");
    public static final ApparatusRole FERMENTER = of("fermenter");
    public static final ApparatusRole ALUDEL = of("aludel");
    public static final ApparatusRole REFORMATION_STILL = of("reformation_still");
    public static final ApparatusRole MERCURY_FLUX_BATTERY = of("mercury_flux_battery");
    public static final ApparatusRole EXCITATION_COIL = of("excitation_coil");

    public static ApparatusRole of(String path) {
        return new ApparatusRole(Theurgy.loc(path));
    }

    public String translationKey() {
        return "theurgy.apparatus.role." + this.id.getPath();
    }

    public Component displayName() {
        return Component.translatable(this.translationKey());
    }
}
