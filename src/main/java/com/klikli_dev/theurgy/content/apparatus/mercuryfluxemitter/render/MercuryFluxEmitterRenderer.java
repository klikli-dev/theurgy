// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxemitter.render;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxAim;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxClientAim;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.render.MercuryFluxTransporterRenderer;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxemitter.MercuryFluxEmitterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import org.joml.Vector3f;

/**
 * Renders the GeckoLib emitter model with its head (ring and crystal) aiming at the target, plus the shared mercury
 * flux beam.
 */
public class MercuryFluxEmitterRenderer extends MercuryFluxTransporterRenderer<MercuryFluxEmitterBlockEntity> {

    private static final DataTicket<Vector3f> HEAD_ROTATION =
            DataTicket.create("theurgy_emitter_head_rotation", Vector3f.class);

    public static void clearFadeCache() {
        MercuryFluxTransporterRenderer.clearFadeCache();
    }

    public MercuryFluxEmitterRenderer(BlockEntityRendererProvider.Context context) {
        super(context,
                ApparatusGeoModel.activeTexture("mercury_flux_emitter", "mercury_flux_emitter_active"),
                MercuryFluxEmitterBlockEntity::isBeaming,
                true);
    }

    @Override
    protected void addTransporterRenderData(MercuryFluxEmitterBlockEntity animatable, RenderState renderState,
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
