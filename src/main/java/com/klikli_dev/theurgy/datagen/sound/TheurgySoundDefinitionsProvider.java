// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.sound;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.registry.SoundRegistry;
import net.minecraft.data.PackOutput;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.common.data.SoundDefinitionsProvider;

import java.util.function.Supplier;

public class TheurgySoundDefinitionsProvider extends SoundDefinitionsProvider {

    public TheurgySoundDefinitionsProvider(PackOutput output) {
        super(output, Theurgy.MODID);
    }

    @Override
    public void registerSounds() {
        this.add(SoundRegistry.TUNING_FORK.get(), definition()
                .subtitle("theurgy.subtitle.tuning_fork")
                .with(sound(Theurgy.loc("tuning_fork"))));

        this.add(SoundRegistry.DIVINATION_CRADLE_RESONATE.get(), definition()
                .subtitle("theurgy.subtitle.divination_cradle_resonate")
                .with(sound(Theurgy.loc("tuning_fork")).volume(0.35F)));

        this.addApparatusLoop(SoundRegistry.APPARATUS_HEATER_WORK, "heater_work", 0.30F);
        this.addApparatusLoop(SoundRegistry.APPARATUS_MERCURIAL_HEATER_WORK, "mercurial_heater_work", 0.28F);
        this.addApparatusLoop(SoundRegistry.APPARATUS_CALCINATION_KILN_WORK, "calcination_kiln_work", 0.35F);
        this.addApparatusLoop(SoundRegistry.APPARATUS_CRYSTALLIZER_WORK, "crystallizer_work", 0.30F);
        this.addApparatusLoop(SoundRegistry.APPARATUS_BOILER_WORK, "boiler_work", 0.32F);
        this.addApparatusLoop(SoundRegistry.APPARATUS_STEAM_ENGINE_WORK, "steam_engine_work", 0.35F);
        this.addApparatusLoop(SoundRegistry.APPARATUS_MERCURIAL_ENGINE_WORK, "mercurial_engine_work", 0.28F);
        this.addApparatusLoop(SoundRegistry.APPARATUS_BELLOWS_WORK, "bellows_work", 0.35F);
        this.addApparatusLoop(SoundRegistry.APPARATUS_GRINDER_WORK, "grinder_work", 0.35F);
        this.addApparatusLoop(SoundRegistry.APPARATUS_PUMP_WORK, "pump_work", 0.32F);
        this.addApparatusLoop(SoundRegistry.APPARATUS_DISTILLATION_CHAMBER_WORK, "distillation_chamber_work", 0.32F);
        this.addApparatusLoop(SoundRegistry.APPARATUS_CENTRIFUGE_WORK, "centrifuge_work", 0.32F);
        this.addApparatusLoop(SoundRegistry.APPARATUS_MACERATION_VESSEL_WORK, "maceration_vessel_work", 0.32F);
        this.addApparatusLoop(SoundRegistry.APPARATUS_PELICAN_WORK, "pelican_work", 0.30F);

        this.add(SoundRegistry.APPARATUS_COLLECTOR_DEPOSIT.get(), definition()
                .subtitle("theurgy.subtitle.apparatus.collector_deposit")
                .with(
                        sound(Theurgy.loc("apparatus/collector_deposit1")).volume(0.45F),
                        sound(Theurgy.loc("apparatus/collector_deposit2")).volume(0.45F)));
    }

    private void addApparatusLoop(Supplier<SoundEvent> event, String name, float volume) {
        this.add(event.get(), definition()
                .with(
                        sound(Theurgy.loc("apparatus/" + name + "1")).volume(volume),
                        sound(Theurgy.loc("apparatus/" + name + "2")).volume(volume)));
    }
}
