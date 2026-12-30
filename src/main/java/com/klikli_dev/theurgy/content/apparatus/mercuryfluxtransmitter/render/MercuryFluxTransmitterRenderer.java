// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxtransmitter.render;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxAim;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxClientAim;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.render.MercuryFluxTransporterRenderer;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxtransmitter.MercuryFluxTransmitterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import org.joml.Vector3f;

/**
 * Renders the GeckoLib transmitter model with its head (ring and crystal) aiming at the target, plus the shared mercury
 * flux beam.
 */
public class MercuryFluxTransmitterRenderer extends MercuryFluxTransporterRenderer<MercuryFluxTransmitterBlockEntity> {

    private static final DataTicket<Vector3f> HEAD_ROTATION =
            DataTicket.create("theurgy_emitter_head_rotation", Vector3f.class);

    public static void clearFadeCache() {
        MercuryFluxTransporterRenderer.clearFadeCache();
    }

    public MercuryFluxTransmitterRenderer(BlockEntityRendererProvider.Context context) {
        super(context,
                ApparatusGeoModel.activeTexture("mercury_flux_transmitter", "mercury_flux_transmitter_active"),
                MercuryFluxTransmitterBlockEntity::isBeaming,
                true);
    }

    @Override
    protected void addTransporterRenderData(MercuryFluxTransmitterBlockEntity animatable, RenderState renderState,
                                            float partialTick, double nowTicks, double timeSeconds) {
        var aim = MercuryFluxClientAim.update(animatable, timeSeconds);
        renderState.addGeckolibData(HEAD_ROTATION, MercuryFluxAim.toGeckoLibEuler(aim.headOrientation()));
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<RenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        Vector3f head = renderPassInfo.getGeckolibData(HEAD_ROTATION);
        if (head != null) {
            snapshots.ifPresent("head", snapshot -> snapshot.setRotation(head.x, head.y, head.z));
        }
    }
}
