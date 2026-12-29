// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxrelay.render;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.render.MercuryFluxTransporterRenderer;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxrelay.MercuryFluxRelayAim;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxrelay.MercuryFluxRelayBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxrelay.MercuryFluxRelayClientAim;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import org.joml.Vector3f;

/**
 * Renders the GeckoLib relay model with its head aiming at the target and its receiver swinging out to the feeding
 * emitter or relay, plus the shared mercury flux beam.
 */
public class MercuryFluxRelayRenderer extends MercuryFluxTransporterRenderer<MercuryFluxRelayBlockEntity> {

    private static final DataTicket<Vector3f> HEAD_ROTATION =
            DataTicket.create("theurgy_relay_head_rotation", Vector3f.class);
    private static final DataTicket<Vector3f> RECEIVER_ROTATION =
            DataTicket.create("theurgy_relay_receiver_rotation", Vector3f.class);
    private static final DataTicket<Boolean> RECEIVER_VISIBLE =
            DataTicket.create("theurgy_relay_receiver_visible", Boolean.class);

    public MercuryFluxRelayRenderer(BlockEntityRendererProvider.Context context) {
        super(context,
                ApparatusGeoModel.activeTexture("mercury_flux_relay", "mercury_flux_relay_active"),
                MercuryFluxRelayBlockEntity::isBeaming,
                true);
    }

    @Override
    protected double renderBoundingBoxInflate() {
        return 0.75;
    }

    @Override
    protected void addTransporterRenderData(MercuryFluxRelayBlockEntity animatable, RenderState renderState,
                                            float partialTick, double nowTicks, double timeSeconds) {
        var aim = MercuryFluxRelayClientAim.update(animatable, timeSeconds);
        renderState.addGeckolibData(HEAD_ROTATION, MercuryFluxRelayAim.toGeckoLibEuler(aim.headOrientation()));
        renderState.addGeckolibData(RECEIVER_ROTATION, MercuryFluxRelayAim.toGeckoLibEuler(aim.receiverOrientation()));
        renderState.addGeckolibData(RECEIVER_VISIBLE, aim.receiverVisible());
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<RenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        Vector3f head = renderPassInfo.getGeckolibData(HEAD_ROTATION);
        if (head != null) {
            snapshots.ifPresent("head", snapshot -> snapshot.setRotation(head.x, head.y, head.z));
        }
        Vector3f receiver = renderPassInfo.getGeckolibData(RECEIVER_ROTATION);
        boolean receiverVisible = renderPassInfo.getOrDefaultGeckolibData(RECEIVER_VISIBLE, false);
        snapshots.ifPresent("receiver", snapshot -> {
            if (receiverVisible) {
                if (receiver != null) {
                    snapshot.setRotation(receiver.x, receiver.y, receiver.z);
                }
            } else {
                snapshot.skipRender(true).skipChildrenRender(true);
            }
        });
        snapshots.ifPresent("lens", snapshot -> {
            if (!receiverVisible) {
                snapshot.skipRender(true);
            }
        });
    }
}
