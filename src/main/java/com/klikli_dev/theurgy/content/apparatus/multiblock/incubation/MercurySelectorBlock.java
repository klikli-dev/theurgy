// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Mercury selector for the incubation multiblock: a pipe-mounted icon panel that selects one mercury tier without
 * storing any items. Right-click anywhere cycles the available mercuries; sneak-right-click clears the selection.
 */
public class MercurySelectorBlock extends RegulatorBlock {

    public MercurySelectorBlock(Properties properties) {
        super(properties);
    }

    @Override
    public String hudHintPrefix() {
        return "theurgy.apparatus.incubation.hud.mercury_selector_hint";
    }

    @Override
    public List<String> hudHintSuffixes() {
        return List.of("cycle", "clear");
    }

    @Override
    protected boolean usesSelectorShape() {
        return true;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return BlockEntityRegistry.MERCURY_SELECTOR.get().create(pos, state);
    }

    @Override
    protected InteractionResult useControl(BlockState state, Level level, BlockPos pos, Player player,
                                           BlockHitResult hit, RegulatorBlockEntity<?> regulator) {
        return this.cycleType(level, pos, regulator);
    }
}
