// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Shared lookup of complete 3-block centrifuge stacks (motor -> chamber -> cap) in an apparatus network.
 */
public final class CentrifugeStack {

    private CentrifugeStack() {
    }

    /**
     * @return every complete centrifuge motor in the network, sorted by position
     */
    public static List<CentrifugeMotorBlockEntity> validMotors(Level level, ApparatusNetwork scan) {
        List<CentrifugeMotorBlockEntity> motors = new ArrayList<>();
        if (level == null) {
            return motors;
        }
        List<BlockPos> positions = new ArrayList<>(scan.getPartsWithRole(ApparatusRole.CENTRIFUGE_MOTOR));
        positions.sort(Comparator.naturalOrder());
        var chambers = scan.getPartsWithRole(ApparatusRole.CENTRIFUGE_CHAMBER);
        var caps = scan.getPartsWithRole(ApparatusRole.CENTRIFUGE_CAP);
        for (BlockPos pos : positions) {
            if (level.hasChunkAt(pos)
                    && level.getBlockEntity(pos) instanceof CentrifugeMotorBlockEntity motor
                    && motor.isStackComplete()
                    && chambers.contains(pos.above())
                    && caps.contains(pos.above(2))) {
                motors.add(motor);
            }
        }
        return motors;
    }
}
