// SPDX-FileCopyrightText: 2023 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.registry;

import com.klikli_dev.theurgy.Theurgy;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class SoundRegistry {

    public static DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(BuiltInRegistries.SOUND_EVENT, Theurgy.MODID);

    public static final Supplier<SoundEvent> TUNING_FORK = SOUNDS.register("tuning_fork", () -> loadSoundEvent("tuning_fork"));
    public static final Supplier<SoundEvent> DIVINATION_CRADLE_RESONATE = SOUNDS.register("apparatus.divination_cradle_resonate",
            () -> loadSoundEvent("apparatus.divination_cradle_resonate"));

    public static final Supplier<SoundEvent> APPARATUS_HEATER_WORK = SOUNDS.register("apparatus.heater_work", () -> loadSoundEvent("apparatus.heater_work"));
    public static final Supplier<SoundEvent> APPARATUS_MERCURIAL_HEATER_WORK = SOUNDS.register("apparatus.mercurial_heater_work", () -> loadSoundEvent("apparatus.mercurial_heater_work"));
    public static final Supplier<SoundEvent> APPARATUS_CALCINATION_KILN_WORK = SOUNDS.register("apparatus.calcination_kiln_work", () -> loadSoundEvent("apparatus.calcination_kiln_work"));
    public static final Supplier<SoundEvent> APPARATUS_CRYSTALLIZER_WORK = SOUNDS.register("apparatus.crystallizer_work", () -> loadSoundEvent("apparatus.crystallizer_work"));
    public static final Supplier<SoundEvent> APPARATUS_COLLECTOR_DEPOSIT = SOUNDS.register("apparatus.collector_deposit", () -> loadSoundEvent("apparatus.collector_deposit"));
    public static final Supplier<SoundEvent> APPARATUS_BOILER_WORK = SOUNDS.register("apparatus.boiler_work", () -> loadSoundEvent("apparatus.boiler_work"));
    public static final Supplier<SoundEvent> APPARATUS_STEAM_ENGINE_WORK = SOUNDS.register("apparatus.steam_engine_work", () -> loadSoundEvent("apparatus.steam_engine_work"));
    public static final Supplier<SoundEvent> APPARATUS_MERCURIAL_ENGINE_WORK = SOUNDS.register("apparatus.mercurial_engine_work", () -> loadSoundEvent("apparatus.mercurial_engine_work"));
    public static final Supplier<SoundEvent> APPARATUS_BELLOWS_WORK = SOUNDS.register("apparatus.bellows_work", () -> loadSoundEvent("apparatus.bellows_work"));
    public static final Supplier<SoundEvent> APPARATUS_GRINDER_WORK = SOUNDS.register("apparatus.grinder_work", () -> loadSoundEvent("apparatus.grinder_work"));
    public static final Supplier<SoundEvent> APPARATUS_PUMP_WORK = SOUNDS.register("apparatus.pump_work", () -> loadSoundEvent("apparatus.pump_work"));
    public static final Supplier<SoundEvent> APPARATUS_DISTILLATION_CHAMBER_WORK = SOUNDS.register("apparatus.distillation_chamber_work", () -> loadSoundEvent("apparatus.distillation_chamber_work"));
    public static final Supplier<SoundEvent> APPARATUS_CENTRIFUGE_WORK = SOUNDS.register("apparatus.centrifuge_work", () -> loadSoundEvent("apparatus.centrifuge_work"));
    public static final Supplier<SoundEvent> APPARATUS_MACERATION_VESSEL_WORK = SOUNDS.register("apparatus.maceration_vessel_work", () -> loadSoundEvent("apparatus.maceration_vessel_work"));
    public static final Supplier<SoundEvent> APPARATUS_PELICAN_WORK = SOUNDS.register("apparatus.pelican_work", () -> loadSoundEvent("apparatus.pelican_work"));


    /**
     * Creates the sound event object for the given sound event name, as specified in sounds.json Automatically appends
     * MODID.
     *
     * @param name the sound event name without domain.
     * @return the sound event.
     */
    private static SoundEvent loadSoundEvent(String name) {
        Identifier location = Identifier.fromNamespaceAndPath(Theurgy.MODID, name);
        return SoundEvent.createVariableRangeEvent(location);
    }
}
