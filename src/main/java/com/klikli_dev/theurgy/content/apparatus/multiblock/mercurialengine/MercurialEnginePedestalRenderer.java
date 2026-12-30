// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Static pedestal renderer. North and south flux ports are always visible; on the local east and west sides the drive
 * socket is shown by default and the flux port replaces it while a flux receiver sits on that side.
 */
public class MercurialEnginePedestalRenderer extends ApparatusGeoBlockRenderer<MercurialEnginePedestalBlockEntity> {

    private static final DataTicket<Boolean> SHOW_FLUX_PORT_EAST =
            DataTicket.create("theurgy_pedestal_flux_port_east", Boolean.class);
    private static final DataTicket<Boolean> SHOW_FLUX_PORT_WEST =
            DataTicket.create("theurgy_pedestal_flux_port_west", Boolean.class);

    public MercurialEnginePedestalRenderer(BlockEntityRendererProvider.Context context) {
        super(context, ApparatusGeoModel.staticModel("mercurial_engine_pedestal"), be -> false, false, false, false);
    }

    @Override
    public void addRenderData(MercurialEnginePedestalBlockEntity animatable, Void relatedObject,
                              RenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        boolean east = false;
        boolean west = false;
        Level level = animatable.getLevel();
        BlockPos pos = animatable.getBlockPos();
        BlockState state = animatable.getBlockState();
        if (level != null && state.getBlock() instanceof MercurialEnginePedestalBlock pedestal) {
            east = pedestal.showsFluxPort(level, pos, state, Direction.EAST);
            west = pedestal.showsFluxPort(level, pos, state, Direction.WEST);
        }
        renderState.addGeckolibData(SHOW_FLUX_PORT_EAST, east);
        renderState.addGeckolibData(SHOW_FLUX_PORT_WEST, west);
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<RenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        boolean east = renderPassInfo.getOrDefaultGeckolibData(SHOW_FLUX_PORT_EAST, false);
        boolean west = renderPassInfo.getOrDefaultGeckolibData(SHOW_FLUX_PORT_WEST, false);
        hideUnless(snapshots, "flux_port_east", east);
        hideUnless(snapshots, "drive_socket_east", !east);
        hideUnless(snapshots, "flux_port_west", west);
        hideUnless(snapshots, "drive_socket_west", !west);
    }

    private static void hideUnless(BoneSnapshots snapshots, String bone, boolean visible) {
        if (!visible) {
            snapshots.ifPresent(bone, snapshot -> snapshot.skipRender(true).skipChildrenRender(true));
        }
    }
}
