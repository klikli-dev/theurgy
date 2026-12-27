// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.powerplant;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusMachineType;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * The power plant: the machine type of steam and mercurial engines. Both engine kinds share this one machine type id,
 * so the lowest engine of a plant is its master, and the plant is the pipe network the engine is in.
 * <p>
 * Motion leaves a plant only over drive belts, never over brass pipes. An engine that shares its pipe network with
 * another machine is invalid, see {@link #MIXED_MESSAGE}.
 */
public final class PowerPlant {

    public static final Identifier ID = Theurgy.loc("power_plant");

    /**
     * Shown instead of the generic mixed-machines message when an engine shares a pipe network with another machine.
     */
    public static final String MIXED_MESSAGE = "theurgy.apparatus.diagnostic.engines_separate";

    public static final ApparatusMachineType MACHINE_TYPE = ApparatusMachineType.builder(ID)
            .optional(ApparatusRole.STEAM_ENGINE)
            .optional(ApparatusRole.MERCURIAL_ENGINE)
            .optional(ApparatusRole.MERCURIAL_ENGINE_PEDESTAL)
            .optional(ApparatusRole.BOILER)
            .optional(ApparatusRole.HEATER)
            .optional(ApparatusRole.TANK)
            .optional(ApparatusRole.PUMP)
            .adjacent(ApparatusRole.MERCURIAL_ENGINE, Direction.DOWN, ApparatusRole.MERCURIAL_ENGINE_PEDESTAL)
            .build();

    private PowerPlant() {
    }

    /**
     * Extra validity for a steam engine: it needs a steam source in its pipe network, a boiler or a steam tank. Steam from
     * any steam tank counts, so tanks of other mods holding steam work too.
     * Mercurial engines need their pedestal, which the machine type already checks.
     *
     * @return the problems specific to the engine kind of the plant, empty if none
     */
    public static List<Component> kindProblems(ApparatusNetwork network, ApparatusRole engineRole) {
        List<Component> problems = new ArrayList<>();
        if (engineRole.equals(ApparatusRole.STEAM_ENGINE)
                && network.getPartsWithRole(ApparatusRole.BOILER).isEmpty()
                && network.getPartsWithRole(ApparatusRole.TANK).isEmpty()) {
            problems.add(Component.translatable("theurgy.apparatus.diagnostic.power_plant.no_steam_source"));
        }
        return problems;
    }
}
