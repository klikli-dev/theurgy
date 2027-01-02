// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.principle.IncubationSignature;
import com.klikli_dev.theurgy.content.principle.MercuryTier;
import com.klikli_dev.theurgy.content.principle.SaltDomain;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Reusable resolver that reads the principle regulators and vessels of an apparatus network into an
 * {@link IncubationSignature} and checks that the vessels hold the required materials. It never consumes items,
 * so any controller that needs to resolve a signature (incubation pedestal, divination cradle, ...) can share it.
 * <p>
 * The regulators are the source of truth for the signature. Salt and mercury vessels may be present in any number
 * and with any locks; material is only taken from (or checked in) vessels locked to the selected type.
 */
public final class IncubationSignatureResolver {

    private IncubationSignatureResolver() {
    }

    /**
     * All regulators and vessels of a network, sorted by position for deterministic selection.
     */
    public record Parts(
            List<SaltVesselBlockEntity> saltVessels,
            List<MercuryVesselBlockEntity> mercuryVessels,
            Map<SulfurAspect, List<SulfurVesselBlockEntity>> sulfurVesselsByAspect,
            List<SaltSelectorBlockEntity> saltSelectors,
            List<MercurySelectorBlockEntity> mercurySelectors,
            List<SulfurRegulatorBlockEntity> sulfurRegulators
    ) {
        public Parts {
            saltVessels = List.copyOf(saltVessels);
            mercuryVessels = List.copyOf(mercuryVessels);
            EnumMap<SulfurAspect, List<SulfurVesselBlockEntity>> copy = new EnumMap<>(SulfurAspect.class);
            sulfurVesselsByAspect.forEach((aspect, vessels) -> copy.put(aspect, List.copyOf(vessels)));
            sulfurVesselsByAspect = Collections.unmodifiableMap(copy);
            saltSelectors = List.copyOf(saltSelectors);
            mercurySelectors = List.copyOf(mercurySelectors);
            sulfurRegulators = List.copyOf(sulfurRegulators);
        }

        public List<SaltVesselBlockEntity> saltVesselsFor(SaltDomain domain) {
            List<SaltVesselBlockEntity> result = new ArrayList<>();
            for (SaltVesselBlockEntity vessel : this.saltVessels) {
                if (vessel.getLocked() == domain) {
                    result.add(vessel);
                }
            }
            return result;
        }

        public List<MercuryVesselBlockEntity> mercuryVesselsFor(MercuryTier tier) {
            List<MercuryVesselBlockEntity> result = new ArrayList<>();
            for (MercuryVesselBlockEntity vessel : this.mercuryVessels) {
                if (vessel.getLocked() == tier) {
                    result.add(vessel);
                }
            }
            return result;
        }

        public List<SulfurVesselBlockEntity> sulfurVesselsFor(SulfurAspect aspect) {
            return this.sulfurVesselsByAspect.getOrDefault(aspect, List.of());
        }

        public List<RegulatorBlockEntity<?>> allRegulators() {
            List<RegulatorBlockEntity<?>> result = new ArrayList<>();
            result.addAll(this.saltSelectors);
            result.addAll(this.mercurySelectors);
            result.addAll(this.sulfurRegulators);
            return result;
        }
    }

    /**
     * Result of resolving the signature from the regulators. Either {@code signature} is set and {@code configError}
     * is null, or the reverse.
     */
    public record Resolution(@Nullable IncubationSignature signature, @Nullable Component configError) {
        public boolean isResolved() {
            return this.signature != null && this.configError == null;
        }
    }

    /**
     * Reads all principle regulators and vessels of {@code network} in deterministic position order.
     */
    public static Parts collect(Level level, ApparatusNetwork network) {
        List<SaltVesselBlockEntity> saltVessels = new ArrayList<>();
        List<MercuryVesselBlockEntity> mercuryVessels = new ArrayList<>();
        Map<SulfurAspect, List<SulfurVesselBlockEntity>> sulfurVesselsByAspect = new EnumMap<>(SulfurAspect.class);
        List<SaltSelectorBlockEntity> saltSelectors = new ArrayList<>();
        List<MercurySelectorBlockEntity> mercurySelectors = new ArrayList<>();
        List<SulfurRegulatorBlockEntity> sulfurRegulators = new ArrayList<>();

        for (var pos : network.getPartsWithRole(ApparatusRole.SALT_VESSEL).stream().sorted().toList()) {
            if (level.getBlockEntity(pos) instanceof SaltVesselBlockEntity vessel) {
                saltVessels.add(vessel);
            }
        }
        for (var pos : network.getPartsWithRole(ApparatusRole.MERCURY_VESSEL).stream().sorted().toList()) {
            if (level.getBlockEntity(pos) instanceof MercuryVesselBlockEntity vessel) {
                mercuryVessels.add(vessel);
            }
        }
        for (var pos : network.getPartsWithRole(ApparatusRole.SULFUR_VESSEL).stream().sorted().toList()) {
            if (level.getBlockEntity(pos) instanceof SulfurVesselBlockEntity vessel) {
                SulfurAspect locked = vessel.getLocked();
                if (locked != null) {
                    sulfurVesselsByAspect.computeIfAbsent(locked, ignored -> new ArrayList<>()).add(vessel);
                }
            }
        }
        for (var pos : network.getPartsWithRole(ApparatusRole.SALT_SELECTOR).stream().sorted().toList()) {
            if (level.getBlockEntity(pos) instanceof SaltSelectorBlockEntity regulator) {
                saltSelectors.add(regulator);
            }
        }
        for (var pos : network.getPartsWithRole(ApparatusRole.MERCURY_SELECTOR).stream().sorted().toList()) {
            if (level.getBlockEntity(pos) instanceof MercurySelectorBlockEntity regulator) {
                mercurySelectors.add(regulator);
            }
        }
        for (var pos : network.getPartsWithRole(ApparatusRole.SULFUR_REGULATOR).stream().sorted().toList()) {
            if (level.getBlockEntity(pos) instanceof SulfurRegulatorBlockEntity regulator) {
                sulfurRegulators.add(regulator);
            }
        }

        return new Parts(saltVessels, mercuryVessels, sulfurVesselsByAspect,
                saltSelectors, mercurySelectors, sulfurRegulators);
    }

    /**
     * Resolves the signature from the regulators only: exactly one salt regulator (set), exactly one mercury
     * regulator (set), and 1..{@link IncubationConstants#MAX_REGULATORS} sulfur regulators (set, distinct aspects).
     * Salt and mercury regulators do not count towards the sulfur regulator limit.
     */
    public static Resolution resolve(Parts parts) {
        List<SaltSelectorBlockEntity> saltSelectors = parts.saltSelectors();
        List<MercurySelectorBlockEntity> mercurySelectors = parts.mercurySelectors();
        List<SulfurRegulatorBlockEntity> sulfurRegulators = parts.sulfurRegulators();

        if (saltSelectors.size() > 1) {
            return new Resolution(null, Component.translatable(
                    "theurgy.apparatus.incubation.blocked.too_many_salt_selectors", saltSelectors.size()));
        }
        if (saltSelectors.isEmpty()) {
            return new Resolution(null, Component.translatable(
                    "theurgy.apparatus.incubation.blocked.missing_salt_selector"));
        }
        if (mercurySelectors.size() > 1) {
            return new Resolution(null, Component.translatable(
                    "theurgy.apparatus.incubation.blocked.too_many_mercury_selectors", mercurySelectors.size()));
        }
        if (mercurySelectors.isEmpty()) {
            return new Resolution(null, Component.translatable(
                    "theurgy.apparatus.incubation.blocked.missing_mercury_selector"));
        }
        if (sulfurRegulators.size() > IncubationConstants.MAX_REGULATORS) {
            return new Resolution(null, Component.translatable(
                    "theurgy.apparatus.incubation.blocked.too_many_regulators",
                    sulfurRegulators.size(), IncubationConstants.MAX_REGULATORS));
        }
        if (sulfurRegulators.isEmpty()) {
            return new Resolution(null, Component.translatable(
                    "theurgy.apparatus.incubation.blocked.no_regulators"));
        }

        SaltDomain salt = saltSelectors.getFirst().getPrinciple();
        if (salt == null) {
            return new Resolution(null, Component.translatable(
                    "theurgy.apparatus.incubation.blocked.salt_selector_unset"));
        }
        MercuryTier mercury = mercurySelectors.getFirst().getPrinciple();
        if (mercury == null) {
            return new Resolution(null, Component.translatable(
                    "theurgy.apparatus.incubation.blocked.mercury_selector_unset"));
        }

        EnumMap<SulfurAspect, Integer> aspects = new EnumMap<>(SulfurAspect.class);
        for (SulfurRegulatorBlockEntity regulator : sulfurRegulators) {
            SulfurAspect aspect = regulator.getAspect();
            if (aspect == null) {
                return new Resolution(null, Component.translatable(
                        "theurgy.apparatus.incubation.blocked.regulator_unset"));
            }
            if (aspects.put(aspect, regulator.getDial()) != null) {
                return new Resolution(null, Component.translatable(
                        "theurgy.apparatus.incubation.blocked.duplicate_aspect",
                        Component.translatable(aspect.translationKey())));
            }
        }

        return new Resolution(new IncubationSignature(salt, mercury, aspects), null);
    }

    /**
     * Checks that the vessels in {@code parts} hold everything the signature needs, without consuming anything.
     *
     * @return a player-facing blocker naming the missing type, or null if all materials are available
     */
    public static @Nullable Component findMissingMaterial(Parts parts, IncubationSignature signature) {
        List<SaltVesselBlockEntity> saltVessels = parts.saltVesselsFor(signature.salt());
        if (saltVessels.isEmpty()) {
            return Component.translatable("theurgy.apparatus.incubation.blocked.no_salt_vessel",
                    Component.translatable(signature.salt().translationKey()));
        }
        if (storedCount(saltVessels) < 1) {
            return Component.translatable("theurgy.apparatus.incubation.blocked.not_enough",
                    Component.translatable(signature.salt().translationKey()));
        }

        List<MercuryVesselBlockEntity> mercuryVessels = parts.mercuryVesselsFor(signature.mercury());
        if (mercuryVessels.isEmpty()) {
            return Component.translatable("theurgy.apparatus.incubation.blocked.no_mercury_vessel",
                    Component.translatable(signature.mercury().translationKey()));
        }
        if (storedCount(mercuryVessels) < 1) {
            return Component.translatable("theurgy.apparatus.incubation.blocked.not_enough",
                    Component.translatable(signature.mercury().translationKey()));
        }

        for (Map.Entry<SulfurAspect, Integer> entry : signature.aspects().entrySet()) {
            List<SulfurVesselBlockEntity> vessels = parts.sulfurVesselsFor(entry.getKey());
            if (vessels.isEmpty()) {
                return Component.translatable("theurgy.apparatus.incubation.blocked.no_sulfur_vessel",
                        Component.translatable(entry.getKey().translationKey()));
            }
            if (storedCount(vessels) < entry.getValue()) {
                return Component.translatable("theurgy.apparatus.incubation.blocked.not_enough",
                        Component.translatable(entry.getKey().translationKey()));
            }
        }
        return null;
    }

    /**
     * Total number of stored items across the given principle vessels.
     */
    public static int storedCount(List<? extends PrincipleStorageBlockEntity<?>> vessels) {
        int total = 0;
        for (PrincipleStorageBlockEntity<?> vessel : vessels) {
            total += vessel.getStoredCount();
        }
        return total;
    }
}
