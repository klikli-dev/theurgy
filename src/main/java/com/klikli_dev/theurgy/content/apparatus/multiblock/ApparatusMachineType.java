// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock;

import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeAnchorProvider;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Describes what a machine needs to be valid: how many parts of which role, which optional roles may be present,
 * and adjacency rules between parts.
 * <p>
 * Built with {@link Builder}. The identifier is the machine's identity: controllers with the same identifier are
 * instances of the same machine type (e.g. parallel kilns), and one of them is elected master.
 *
 * @param id             identity of the machine type, also used for its translation key
 * @param requiredRoles  minimum number of parts per role
 * @param optionalRoles  roles that may be present without being required
 * @param adjacencyRules rules every part of the source role must satisfy
 */
public record ApparatusMachineType(
        Identifier id,
        Map<ApparatusRole, Integer> requiredRoles,
        Set<ApparatusRole> optionalRoles,
        List<AdjacencyRule> adjacencyRules
) {

    /**
     * Every part with role {@code source} must have a part with role {@code target} directly at {@code direction}.
     * E.g. "a heater directly below each kiln" is {@code (KILN, DOWN, HEATER, false)}.
     * When {@code facingRelative} is true, {@code direction} is in the source block's north-facing local frame and
     * is rotated by the source block's {@code HORIZONTAL_FACING} when evaluated.
     */
    public record AdjacencyRule(ApparatusRole source, Direction direction, ApparatusRole target, boolean facingRelative) {
        public AdjacencyRule(ApparatusRole source, Direction direction, ApparatusRole target) {
            this(source, direction, target, false);
        }

        public Direction worldDirection(BlockState sourceState) {
            Direction worldDirection = this.direction;
            if (this.facingRelative && worldDirection.getAxis().isHorizontal()) {
                int turns = PipeAnchorProvider.quarterTurns(sourceState);
                for (int i = 0; i < turns; i++) {
                    worldDirection = worldDirection.getClockWise();
                }
            }
            return worldDirection;
        }
    }

    public Component displayName() {
        return Component.translatable("theurgy.apparatus.machine." + this.id.getPath());
    }

    public static Builder builder(Identifier id) {
        return new Builder(id);
    }

    public static class Builder {
        private final Identifier id;
        private final Map<ApparatusRole, Integer> requiredRoles = new LinkedHashMap<>();
        private final Set<ApparatusRole> optionalRoles = new LinkedHashSet<>();
        private final List<AdjacencyRule> adjacencyRules = new ArrayList<>();

        private Builder(Identifier id) {
            this.id = id;
        }

        public Builder require(ApparatusRole role, int minimumCount) {
            this.requiredRoles.put(role, minimumCount);
            return this;
        }

        public Builder optional(ApparatusRole role) {
            this.optionalRoles.add(role);
            return this;
        }

        public Builder adjacent(ApparatusRole source, Direction direction, ApparatusRole target) {
            this.adjacencyRules.add(new AdjacencyRule(source, direction, target, false));
            return this;
        }

        public Builder adjacentLocal(ApparatusRole source, Direction localDirection, ApparatusRole target) {
            this.adjacencyRules.add(new AdjacencyRule(source, localDirection, target, true));
            return this;
        }

        public ApparatusMachineType build() {
            return new ApparatusMachineType(this.id, Map.copyOf(this.requiredRoles), Set.copyOf(this.optionalRoles), List.copyOf(this.adjacencyRules));
        }
    }
}
