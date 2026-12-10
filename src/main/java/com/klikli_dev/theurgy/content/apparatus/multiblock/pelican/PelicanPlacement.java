// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pelican;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

/**
 * Auto-alignment shared by {@link PelicanVesselBlock} and {@link PelicanSiphonBlock} on placement.
 * <p>
 * A Pelican is complete when both parts share one horizontal {@code FACING} and the siphon sits on the vessel's
 * local East face ({@code facing.getClockWise()}). Any two horizontally adjacent parts can therefore be coupled by
 * picking the single common facing implied by their relative positions, so a newly placed part snaps to that facing
 * ({@code getStateForPlacement}) and a lone existing partner is rotated to match in {@code onPlace} -- even if the new
 * facing breaks that partner's brass pipe connection. A partner that is already coupled to a third part is never
 * rotated, and the newly placed part never turns to couple with it.
 */
final class PelicanPlacement {

    /**
     * A lone (not already coupled) complementary part adjacent to a placement position.
     *
     * @param pos            position of the existing partner
     * @param requiredFacing the common facing both parts need to couple at {@code pos}
     * @param partnerFacing  facing the partner currently has
     */
    record LonePartner(BlockPos pos, Direction requiredFacing, Direction partnerFacing) {
    }

    private PelicanPlacement() {
    }

    /**
     * Finds the lone complementary partner to couple with when placing a part at {@code placedPos}.
     * <p>
     * Candidates are considered in {@link Direction.Plane.HORIZONTAL} order (North, East, South, West). A candidate
     * that already faces its required facing is preferred -- coupling with it needs no rotation of the existing
     * block -- and otherwise the first candidate in that order wins, so multiple adjacent candidates always resolve
     * deterministically.
     *
     * @param placedIsVessel true when placing a {@link PelicanVesselBlock}, false for a {@link PelicanSiphonBlock}
     */
    static Optional<LonePartner> findLonePartner(Level level, BlockPos placedPos, boolean placedIsVessel) {
        LonePartner first = null;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos partnerPos = placedPos.relative(direction);
            BlockState partnerState = level.getBlockState(partnerPos);
            if (placedIsVessel
                    ? !(partnerState.getBlock() instanceof PelicanSiphonBlock)
                    : !(partnerState.getBlock() instanceof PelicanVesselBlock)) {
                continue;
            }
            if (isCoupledWithOtherPart(level, partnerPos, partnerState, placedPos)) {
                continue;
            }
            Direction requiredFacing = placedIsVessel
                    ? direction.getCounterClockWise()
                    : direction.getClockWise();
            Direction partnerFacing = placedIsVessel
                    ? partnerState.getValue(PelicanSiphonBlock.FACING)
                    : partnerState.getValue(PelicanVesselBlock.FACING);
            var candidate = new LonePartner(partnerPos, requiredFacing, partnerFacing);
            if (partnerFacing == requiredFacing) {
                return Optional.of(candidate);
            }
            if (first == null) {
                first = candidate;
            }
        }
        return Optional.ofNullable(first);
    }

    /**
     * Rotates the lone partner selected by {@link #findLonePartner} to face the same way as the newly placed part,
     * unless it already does. Server-side only; the caller invokes this from {@code onPlace} before notifying the
     * apparatus network so its rescan sees the completed pair. Does nothing when the placed part did not itself
     * snap to the required facing (for example a {@code /setblock} placement), so a lone partner is never rotated
     * on its own without coupling with the new part.
     */
    static void rotateLonePartnerToMatch(Level level, BlockPos placedPos, boolean placedIsVessel, Direction placedFacing) {
        if (level.isClientSide()) {
            return;
        }
        Optional<LonePartner> partner = findLonePartner(level, placedPos, placedIsVessel);
        if (partner.isEmpty() || partner.get().requiredFacing() != placedFacing
                || partner.get().partnerFacing() == placedFacing) {
            return;
        }
        BlockPos partnerPos = partner.get().pos();
        BlockState partnerState = level.getBlockState(partnerPos);
        BlockState rotated = placedIsVessel
                ? partnerState.setValue(PelicanSiphonBlock.FACING, placedFacing)
                : partnerState.setValue(PelicanVesselBlock.FACING, placedFacing);
        if (rotated != partnerState) {
            level.setBlock(partnerPos, rotated, Block.UPDATE_ALL);
        }
    }

    /**
     * Returns whether the pelican part at {@code partnerPos} is already coupled to a complementary part other than
     * the one being placed at {@code placedPos}, using the same facing rules as
     * {@link PelicanVesselBlock#connectsDirectlyTo} and {@link PelicanSiphonBlock#connectsDirectlyTo}.
     */
    private static boolean isCoupledWithOtherPart(Level level, BlockPos partnerPos, BlockState partnerState, BlockPos placedPos) {
        if (partnerState.getBlock() instanceof PelicanSiphonBlock) {
            Direction facing = partnerState.getValue(PelicanSiphonBlock.FACING);
            BlockPos couplingPos = partnerPos.relative(facing.getCounterClockWise());
            if (couplingPos.equals(placedPos)) {
                return false;
            }
            BlockState other = level.getBlockState(couplingPos);
            return other.getBlock() instanceof PelicanVesselBlock
                    && other.getValue(PelicanVesselBlock.FACING) == facing;
        }
        if (partnerState.getBlock() instanceof PelicanVesselBlock) {
            Direction facing = partnerState.getValue(PelicanVesselBlock.FACING);
            BlockPos couplingPos = partnerPos.relative(facing.getClockWise());
            if (couplingPos.equals(placedPos)) {
                return false;
            }
            BlockState other = level.getBlockState(couplingPos);
            return other.getBlock() instanceof PelicanSiphonBlock
                    && other.getValue(PelicanSiphonBlock.FACING) == facing;
        }
        return false;
    }
}
