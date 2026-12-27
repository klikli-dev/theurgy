// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.salammoniacaccumulator;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGlassLayer;
import com.klikli_dev.theurgy.content.render.FluidRenderer;
import com.klikli_dev.theurgy.content.render.RenderTypes;
import com.klikli_dev.theurgy.content.render.TiledFluidBox;
import com.klikli_dev.theurgy.registry.FluidRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Condenser model plus the condensation visual: a steam-textured gas that fills, shifts colour and
 * thins out in repeating cycles, over a result-fluid pool that rises in the tray. Bounds are in
 * model pixels (0-16) verified against {@code sal_ammoniac_condenser.geo.json}: glass interior
 * x/z 4.2-11.8, tray floor y 2.4, lid underside y 11.2; the glass frame is opaque up to y 3.34,
 * so the pool full level (4.85, just above the lower core tray at 4.0-4.6) is chosen to read
 * clearly from the side without sitting coplanar with the core. Extends {@link GeoBlockRenderer}
 * directly (like the accumulator renderer) because its render state carries extra fields;
 * {@link ApparatusGeoModel} and the crumbling overlay follow the shared setup. No glow layer:
 * the active texture differs from idle by a single pixel, so the lit variant alone carries it.
 */
public class SalAmmoniacCondenserRenderer extends GeoBlockRenderer<SalAmmoniacCondenserBlockEntity, SalAmmoniacCondenserRenderer.RenderState> {

    private static final float GAS_MIN = 4.3f / 16f;
    private static final float GAS_MAX = 11.7f / 16f;
    private static final float GAS_BOTTOM = 2.45f / 16f;
    private static final float GAS_TOP = 11.15f / 16f;
    /** Second, fainter gas layer part-way up, drifting at half speed for depth. */
    private static final float GAS_LAYER_Y = 7.0f / 16f;
    /** Corner rods occupy x and z both below 5.16 or above 10.84; gas panels leave those out. */
    private static final float ROD_INNER_MIN = 5.16f / 16f;
    private static final float ROD_INNER_MAX = 10.84f / 16f;

    private static final float POOL_MIN = 4.3f / 16f;
    private static final float POOL_MAX = 11.7f / 16f;
    private static final float POOL_BOTTOM = 2.45f / 16f;
    private static final float POOL_TOP = 4.85f / 16f;

    /** Gas colour shift per tick of real-time drift, in sprite repeats. */
    private static final float DRIFT_U_PER_TICK = 0.004f;
    private static final float DRIFT_V_PER_TICK = 0.002f;

    /** Standalone 16x16 frost overlay texture (not on the block atlas). */
    private static final Identifier FROST_TEXTURE = Theurgy.loc("textures/block/sal_ammoniac_condenser_frost.png");
    private static final float FROST_TEX_SIZE = 16.0F;

    /** Frost quad bounds in block coordinates (model pixels / 16), at rest. */
    private static final float FROST_CORE_MIN = 6.35F / 16.0F;
    private static final float FROST_CORE_MAX = 9.65F / 16.0F;
    private static final float FROST_CORE_BOTTOM = 4.65F / 16.0F;
    private static final float FROST_CORE_TOP = 8.95F / 16.0F;

    private static final float FROST_TRAY_MIN = 5.55F / 16.0F;
    private static final float FROST_TRAY_MAX = 10.45F / 16.0F;
    private static final float FROST_LOWER_TRAY_BOTTOM = 3.95F / 16.0F;
    private static final float FROST_LOWER_TRAY_TOP = 4.65F / 16.0F;
    private static final float FROST_UPPER_TRAY_BOTTOM = 8.95F / 16.0F;
    private static final float FROST_UPPER_TRAY_TOP = 9.65F / 16.0F;
    private static final float FROST_ICICLE_BOTTOM = 6.95F / 16.0F;
    private static final float FROST_ICICLE_TOP = 8.95F / 16.0F;

    private static final Direction[] HORIZONTAL_FACES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    private static final int[] CORE_UV_U = {0, 4, 8, 12};

    public SalAmmoniacCondenserRenderer(BlockEntityRendererProvider.Context context) {
        super(context, ApparatusGeoModel.litVariant("sal_ammoniac_condenser", "sal_ammoniac_condenser_active"));
        this.withRenderLayer(new ApparatusGlassLayer<>(this, Theurgy.loc("textures/block/sal_ammoniac_condenser_glass.png")));
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void addRenderData(SalAmmoniacCondenserBlockEntity animatable, @Nullable Void relatedObject, RenderState renderState, float partialTick) {
        renderState.addGeckolibData(ApparatusGeoModel.ACTIVE, animatable.getBlockState().getValue(SalAmmoniacCondenserBlock.ACTIVE));
    }

    @Override
    public void extractRenderState(SalAmmoniacCondenserBlockEntity blockEntity, RenderState state,
                                   float partialTick, Vec3 cameraPosition,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        super.extractRenderState(blockEntity, state, partialTick, cameraPosition, breakProgress);

        state.visible = false;
        state.gasDensity = 0.0F;
        state.poolFraction = 0.0F;
        state.facing = blockEntity.getBlockState().hasProperty(SalAmmoniacCondenserBlock.FACING)
                ? blockEntity.getBlockState().getValue(SalAmmoniacCondenserBlock.FACING)
                : Direction.NORTH;

        ClientLevel level = blockEntity.getLevel() instanceof ClientLevel clientLevel ? clientLevel : null;
        double nowTicks = level != null ? level.getGameTime() + partialTick : 0.0;
        float drainPoolFraction = blockEntity.isDraining() && !blockEntity.getDrainResult().isEmpty()
                ? CondensationVisual.poolFractionDraining(blockEntity.drainAlpha(partialTick))
                : 0.0F;
        boolean hasJob = !blockEntity.getResult().isEmpty() && (blockEntity.isSeparating() || blockEntity.hasPool());
        float jobPoolFraction = 0.0F;
        float phase = 0.0F;
        if (hasJob) {
            double progress = blockEntity.interpolatedProgress(partialTick);
            int separationTicks = blockEntity.getSeparationTicks();
            int cycleCount = blockEntity.getCycleCount();
            jobPoolFraction = CondensationVisual.poolFraction(progress, separationTicks, cycleCount);
            phase = CondensationVisual.cyclePhase(progress, separationTicks, cycleCount);
            state.gasDensity = CondensationVisual.gasDensity(phase);
            blockEntity.updateCoreVisual(nowTicks, true,
                    CondensationVisual.coreLiftPx(phase),
                    CondensationVisual.frostStrength(progress, separationTicks, cycleCount));
        } else {
            blockEntity.updateCoreVisual(nowTicks, false, 0.0F, 0.0F);
        }
        state.coreLiftPx = blockEntity.getVisualCoreLiftPx();
        state.frostStrength = blockEntity.getVisualFrostStrength();

        if (drainPoolFraction <= 0.0F && !hasJob) {
            return;
        }
        boolean useDrainPool = drainPoolFraction > 0.0F && drainPoolFraction >= jobPoolFraction;
        FluidStack poolFluid = useDrainPool ? blockEntity.getDrainResult() : blockEntity.getResult();
        state.visible = true;
        state.poolFraction = useDrainPool ? drainPoolFraction : jobPoolFraction;
        state.poolLight = fluidLight(state, poolFluid);
        state.poolSprite = FluidRenderer.getFluidTexture(poolFluid, FluidRenderer.FluidTextureType.STILL);
        state.poolColor = level != null
                ? FluidRenderer.getFluidColor(poolFluid, level, blockEntity.getBlockPos())
                : FluidRenderer.getFluidColor(poolFluid);
        if (!hasJob || state.gasDensity <= 0.0F) {
            return;
        }
        FluidStack steamStack = new FluidStack(FluidRegistry.STEAM.get(), 1);
        int sourceColor = blockEntity.getEvaporant().isEmpty()
                ? FluidRenderer.getRepresentativeColor(steamStack, level, blockEntity.getBlockPos())
                : FluidRenderer.getRepresentativeColor(blockEntity.getEvaporant(), level, blockEntity.getBlockPos());
        int resultColor = FluidRenderer.getRepresentativeColor(blockEntity.getResult(), level, blockEntity.getBlockPos());
        int gas = CondensationVisual.gasColor(sourceColor, resultColor, phase);
        int alpha = Math.round(255.0F * state.gasDensity * 0.85F);
        state.gasColor = (alpha << 24) | (gas & 0x00FFFFFF);
        state.gasSprite = FluidRenderer.getFluidTexture(steamStack, FluidRenderer.FluidTextureType.STILL);
        state.gasLight = fluidLight(state, blockEntity.getResult());
        boolean running = blockEntity.isSeparating() && blockEntity.getProgressPerTick() > 0.0;
        state.gasDriftTicks = blockEntity.getGasDriftTicks() + (running ? partialTick : 0.0F);
    }

    @Override
    public void preRenderPass(RenderPassInfo<RenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
        super.preRenderPass(renderPassInfo, renderTasks);
        renderPassInfo.addBoneUpdater((info, snapshots) -> {
            float liftPx = info.renderState().coreLiftPx;
            snapshots.ifPresent("vapor_core", bone -> bone.setTranslateY(liftPx));
        });
    }

    private static int fluidLight(BlockEntityRenderState state, FluidStack stack) {
        int blockLightIn = (state.lightCoords >> 4) & 0xF;
        int luminosity = Math.max(blockLightIn, stack.getFluid().getFluidType().getLightLevel(stack));
        return (state.lightCoords & 0xF00000) | luminosity << 4;
    }

    @Override
    public void submitRenderTasks(RenderPassInfo<RenderState> renderPassInfo, OrderedSubmitNodeCollector renderTasks, @Nullable RenderType renderType) {
        super.submitRenderTasks(renderPassInfo, renderTasks, renderType);
        ApparatusGeoBlockRenderer.submitCrumblingOverlay(renderPassInfo, renderTasks, renderType);
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
                       CameraRenderState cameraRenderState) {
        super.submit(state, poseStack, submitNodeCollector, cameraRenderState);

        // Explicit order buckets guarantee frost -> pool -> gas even across different RenderTypes.
        if (state.frostStrength > 0.0F) {
            int alpha = Math.round(255.0F * state.frostStrength);
            if (alpha > 0) {
                float lift = state.coreLiftPx / 16.0F;
                int light = state.lightCoords;
                poseStack.pushPose();
                rotateByFacing(poseStack, state.facing);
                submitNodeCollector.order(0).submitCustomGeometry(poseStack,
                        RenderTypes.entityTranslucentCullNoDepth(FROST_TEXTURE),
                        (pose, builder) -> renderFrost(builder, pose, lift, alpha, light));
                poseStack.popPose();
            }
        }
        if (!state.visible) {
            return;
        }

        // Pool second, gas on top: both use the translucent fluid type.
        if (state.poolFraction > 0.0F && state.poolSprite != null) {
            float top = POOL_BOTTOM + state.poolFraction * (POOL_TOP - POOL_BOTTOM);
            submitNodeCollector.order(1).submitCustomGeometry(poseStack, RenderTypes.fluid(), (pose, builder) ->
                    TiledFluidBox.renderTopAndSides(builder, pose, POOL_MIN, POOL_BOTTOM, POOL_MIN, POOL_MAX, top, POOL_MAX,
                            state.poolSprite, state.poolColor, state.poolLight));
        }
        if (state.gasDensity > 0.0F && state.gasSprite != null) {
            float shiftU = (float) state.gasDriftTicks * DRIFT_U_PER_TICK;
            float shiftV = (float) state.gasDriftTicks * DRIFT_V_PER_TICK;
            submitNodeCollector.order(2).submitCustomGeometry(poseStack, RenderTypes.fluid(), (pose, builder) -> {
                renderGasTop(builder, pose, GAS_TOP, state.gasColor, state, shiftU, shiftV);
                // Side panels only across the rod-free middle span.
                for (Direction face : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
                    float plane = face == Direction.NORTH || face == Direction.WEST ? GAS_MIN : GAS_MAX;
                    TiledFluidBox.renderFacePanel(builder, pose, face, ROD_INNER_MIN, GAS_BOTTOM, ROD_INNER_MAX, GAS_TOP,
                            plane, state.gasSprite, state.gasColor, state.gasLight, shiftU, shiftV);
                }
                // Fainter second layer, drifting at half speed.
                int layerColor = (Math.round(((state.gasColor >> 24 & 0xFF) * 0.45F)) << 24) | (state.gasColor & 0x00FFFFFF);
                renderGasTop(builder, pose, GAS_LAYER_Y, layerColor, state, shiftU * 0.5F, shiftV * 0.5F);
            });
        }
    }

    private static void rotateByFacing(PoseStack poseStack, Direction facing) {
        if (facing == Direction.NORTH) {
            return;
        }
        poseStack.translate(0.5, 0.0, 0.5);
        switch (facing) {
            case SOUTH -> poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
            case WEST -> poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
            case EAST -> poseStack.mulPose(Axis.YN.rotationDegrees(90.0F));
            default -> {
            }
        }
        poseStack.translate(-0.5, 0.0, -0.5);
    }

    private static void renderFrost(VertexConsumer builder, PoseStack.Pose pose, float lift, int alpha, int light) {
        float coreBottom = FROST_CORE_BOTTOM + lift;
        float coreTop = FROST_CORE_TOP + lift;
        float lowerBottom = FROST_LOWER_TRAY_BOTTOM + lift;
        float lowerTop = FROST_LOWER_TRAY_TOP + lift;
        float upperBottom = FROST_UPPER_TRAY_BOTTOM + lift;
        float upperTop = FROST_UPPER_TRAY_TOP + lift;
        float icicleBottom = FROST_ICICLE_BOTTOM + lift;
        float icicleTop = FROST_ICICLE_TOP + lift;

        // Core sides N, E, S, W: regions (0,0), (4,0), (8,0), (12,0), 3x4 texels.
        for (int i = 0; i < HORIZONTAL_FACES.length; i++) {
            Direction face = HORIZONTAL_FACES[i];
            frostSideQuad(builder, pose, face, FROST_CORE_MIN, FROST_CORE_MAX, coreBottom, coreTop,
                    CORE_UV_U[i], 0, 3, 4, alpha, light);

            // Lower tray edges: A (6,5), B (6,7), 5x1 texels, order A,B,A,B.
            int lowerV = i % 2 == 0 ? 5 : 7;
            frostSideQuad(builder, pose, face, FROST_TRAY_MIN, FROST_TRAY_MAX, lowerBottom, lowerTop,
                    6, lowerV, 5, 1, alpha, light);

            // Upper tray edges: B,A,B,A.
            int upperV = i % 2 == 0 ? 7 : 5;
            frostSideQuad(builder, pose, face, FROST_TRAY_MIN, FROST_TRAY_MAX, upperBottom, upperTop,
                    6, upperV, 5, 1, alpha, light);

            // Icicles hanging from the upper tray: A (6,9), B (6,12), 5x2 texels, order A,B,A,B.
            int icicleV = i % 2 == 0 ? 9 : 12;
            frostSideQuad(builder, pose, face, FROST_TRAY_MIN, FROST_TRAY_MAX, icicleBottom, icicleTop,
                    6, icicleV, 5, 2, alpha, light);
        }

        // Tray tops (no undersides): region (0,5), 5x5 texels.
        frostTopQuad(builder, pose, FROST_TRAY_MIN, FROST_TRAY_MAX, lowerTop, 0, 5, 5, 5, alpha, light);
        frostTopQuad(builder, pose, FROST_TRAY_MIN, FROST_TRAY_MAX, upperTop, 0, 5, 5, 5, alpha, light);
    }

    private static void frostSideQuad(VertexConsumer builder, PoseStack.Pose pose, Direction face,
                                      float min, float max, float yBottom, float yTop,
                                      int texU, int texV, int texW, int texH, int alpha, int light) {
        float u0 = texU / FROST_TEX_SIZE;
        float v0 = texV / FROST_TEX_SIZE;
        float u1 = (texU + texW) / FROST_TEX_SIZE;
        float v1 = (texV + texH) / FROST_TEX_SIZE;
        switch (face) {
            case NORTH -> {
                frostVertex(builder, pose, max, yTop, min, u0, v0, 0.0F, 0.0F, -1.0F, alpha, light);
                frostVertex(builder, pose, max, yBottom, min, u0, v1, 0.0F, 0.0F, -1.0F, alpha, light);
                frostVertex(builder, pose, min, yBottom, min, u1, v1, 0.0F, 0.0F, -1.0F, alpha, light);
                frostVertex(builder, pose, min, yTop, min, u1, v0, 0.0F, 0.0F, -1.0F, alpha, light);
            }
            case EAST -> {
                frostVertex(builder, pose, max, yTop, max, u0, v0, 1.0F, 0.0F, 0.0F, alpha, light);
                frostVertex(builder, pose, max, yBottom, max, u0, v1, 1.0F, 0.0F, 0.0F, alpha, light);
                frostVertex(builder, pose, max, yBottom, min, u1, v1, 1.0F, 0.0F, 0.0F, alpha, light);
                frostVertex(builder, pose, max, yTop, min, u1, v0, 1.0F, 0.0F, 0.0F, alpha, light);
            }
            case SOUTH -> {
                frostVertex(builder, pose, min, yTop, max, u0, v0, 0.0F, 0.0F, 1.0F, alpha, light);
                frostVertex(builder, pose, min, yBottom, max, u0, v1, 0.0F, 0.0F, 1.0F, alpha, light);
                frostVertex(builder, pose, max, yBottom, max, u1, v1, 0.0F, 0.0F, 1.0F, alpha, light);
                frostVertex(builder, pose, max, yTop, max, u1, v0, 0.0F, 0.0F, 1.0F, alpha, light);
            }
            case WEST -> {
                frostVertex(builder, pose, min, yTop, min, u0, v0, -1.0F, 0.0F, 0.0F, alpha, light);
                frostVertex(builder, pose, min, yBottom, min, u0, v1, -1.0F, 0.0F, 0.0F, alpha, light);
                frostVertex(builder, pose, min, yBottom, max, u1, v1, -1.0F, 0.0F, 0.0F, alpha, light);
                frostVertex(builder, pose, min, yTop, max, u1, v0, -1.0F, 0.0F, 0.0F, alpha, light);
            }
            default -> {
            }
        }
    }

    private static void frostTopQuad(VertexConsumer builder, PoseStack.Pose pose,
                                     float min, float max, float y,
                                     int texU, int texV, int texW, int texH, int alpha, int light) {
        float u0 = texU / FROST_TEX_SIZE;
        float v0 = texV / FROST_TEX_SIZE;
        float u1 = (texU + texW) / FROST_TEX_SIZE;
        float v1 = (texV + texH) / FROST_TEX_SIZE;
        frostVertex(builder, pose, min, y, min, u0, v0, 0.0F, 1.0F, 0.0F, alpha, light);
        frostVertex(builder, pose, min, y, max, u0, v1, 0.0F, 1.0F, 0.0F, alpha, light);
        frostVertex(builder, pose, max, y, max, u1, v1, 0.0F, 1.0F, 0.0F, alpha, light);
        frostVertex(builder, pose, max, y, min, u1, v0, 0.0F, 1.0F, 0.0F, alpha, light);
    }

    private static void frostVertex(VertexConsumer builder, PoseStack.Pose pose,
                                    float x, float y, float z, float u, float v,
                                    float nx, float ny, float nz, int alpha, int light) {
        builder.addVertex(pose.pose(), x, y, z)
                .setColor(255, 255, 255, alpha)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, nx, ny, nz);
    }

    private static void renderGasTop(VertexConsumer builder, PoseStack.Pose pose,
                                     float y, int color, RenderState state, float shiftU, float shiftV) {
        TiledFluidBox.renderTopPanel(builder, pose, GAS_MIN, y, ROD_INNER_MIN, GAS_MAX, ROD_INNER_MAX,
                state.gasSprite, color, state.gasLight, shiftU, shiftV);
        TiledFluidBox.renderTopPanel(builder, pose, ROD_INNER_MIN, y, GAS_MIN, ROD_INNER_MAX, ROD_INNER_MIN,
                state.gasSprite, color, state.gasLight, shiftU, shiftV);
        TiledFluidBox.renderTopPanel(builder, pose, ROD_INNER_MIN, y, ROD_INNER_MAX, ROD_INNER_MAX, GAS_MAX,
                state.gasSprite, color, state.gasLight, shiftU, shiftV);
    }

    public static class RenderState extends BlockEntityRenderState implements GeoRenderState {
        private final Map<DataTicket<?>, Object> dataMap = new HashMap<>();
        public boolean visible;
        public Direction facing = Direction.NORTH;
        public float coreLiftPx;
        public float frostStrength;
        public TextureAtlasSprite poolSprite;
        public int poolColor;
        public int poolLight;
        public float poolFraction;
        public TextureAtlasSprite gasSprite;
        public int gasColor;
        public int gasLight;
        public float gasDensity;
        public double gasDriftTicks;

        @Override
        public <D> void addGeckolibData(DataTicket<D> dataTicket, D data) {
            this.dataMap.put(dataTicket, data);
        }

        @Override
        public boolean hasGeckolibData(DataTicket<?> dataTicket) {
            return this.dataMap.containsKey(dataTicket);
        }

        @Override
        public Map<DataTicket<?>, Object> getDataMap() {
            return this.dataMap;
        }
    }
}
