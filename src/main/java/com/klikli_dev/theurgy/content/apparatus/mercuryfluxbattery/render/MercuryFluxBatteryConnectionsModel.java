// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.render;

import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryConnections;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryConnections.ConnectionType;
import com.mojang.math.Quadrant;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.SingleVariant;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Dynamic face model of the mercury flux battery. The baked multipart still draws the state-driven parts (body, lid or
 * link, base or link, battery links); this model draws the parts that depend on the neighbours: the windings on free
 * east and west faces, the sockets on mounted emitters/relays/flux connectors and on excitation coils above or below,
 * and the pipe ports for brass pipes and side-touching excitation coils.
 * <p>
 * Kept out of the block state so the number of states does not explode; the block re-meshes its chunk when a neighbour
 * changes (see {@code MercuryFluxBatteryBlock#neighborChanged}).
 */
public class MercuryFluxBatteryConnectionsModel implements DynamicBlockStateModel {

    private final Map<Direction, BlockStateModel> mounts;
    private final Map<Direction, BlockStateModel> pipes;
    private final BlockStateModel coilEast;
    private final BlockStateModel coilWest;
    private final Material.Baked particleMaterial;
    @BakedQuad.MaterialFlags
    private final int materialFlags;

    private MercuryFluxBatteryConnectionsModel(Map<Direction, BlockStateModel> mounts, Map<Direction, BlockStateModel> pipes,
                                               BlockStateModel coilEast, BlockStateModel coilWest) {
        this.mounts = mounts;
        this.pipes = pipes;
        this.coilEast = coilEast;
        this.coilWest = coilWest;
        this.particleMaterial = coilEast.particleMaterial();
        int flags = coilEast.materialFlags() | coilWest.materialFlags();
        for (BlockStateModel model : mounts.values()) {
            flags |= model.materialFlags();
        }
        for (BlockStateModel model : pipes.values()) {
            flags |= model.materialFlags();
        }
        this.materialFlags = flags;
    }

    @Nullable
    private BlockStateModel modelFor(BlockAndTintGetter level, BlockPos pos, BlockState state, Direction face) {
        ConnectionType type = MercuryFluxBatteryConnections.connectionType(level, pos, state, face);
        return switch (type) {
            case BATTERY -> null;
            case MOUNT -> this.mounts.get(face);
            case PIPE -> this.pipes.get(face);
            case NONE -> face == Direction.EAST ? this.coilEast : face == Direction.WEST ? this.coilWest : null;
        };
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
                             List<BlockStateModelPart> parts) {
        for (Direction face : Direction.values()) {
            BlockStateModel model = this.modelFor(level, pos, state, face);
            if (model != null) {
                model.collectParts(level, pos, state, random, parts);
            }
        }
    }

    @Override
    public @Nullable Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
        List<BlockStateModel> selected = new ArrayList<>(Direction.values().length);
        for (Direction face : Direction.values()) {
            BlockStateModel model = this.modelFor(level, pos, state, face);
            if (model != null) {
                selected.add(model);
            }
        }
        return List.copyOf(selected);
    }

    @Override
    public Material.Baked particleMaterial() {
        return this.particleMaterial;
    }

    @Override
    public Material.Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        return this.particleMaterial;
    }

    @Override
    @BakedQuad.MaterialFlags
    public int materialFlags() {
        return this.materialFlags;
    }

    @Override
    @BakedQuad.MaterialFlags
    public int materialFlags(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        int flags = 0;
        for (Direction face : Direction.values()) {
            BlockStateModel model = this.modelFor(level, pos, state, face);
            if (model != null) {
                flags |= model.materialFlags(level, pos, state);
            }
        }
        return flags;
    }

    private static BlockStateModel bakePart(ModelBaker baker, Variant variant) {
        return new SingleVariant(variant.bake(baker));
    }

    private static BlockStateModel bakeRotatedPart(ModelBaker baker, Variant variant) {
        return new SingleVariant(variant.withYRot(Quadrant.R180).bake(baker));
    }

    public record Unbaked(Variant coilEast,
                          Variant mountUp, Variant mountDown, Variant mountEast, Variant mountSouth,
                          Variant pipeUp, Variant pipeDown, Variant pipeEast, Variant pipeSouth) implements CustomUnbakedBlockStateModel {

        public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Variant.CODEC.fieldOf("coil_east").forGetter(Unbaked::coilEast),
                Variant.CODEC.fieldOf("mount_up").forGetter(Unbaked::mountUp),
                Variant.CODEC.fieldOf("mount_down").forGetter(Unbaked::mountDown),
                Variant.CODEC.fieldOf("mount_east").forGetter(Unbaked::mountEast),
                Variant.CODEC.fieldOf("mount_south").forGetter(Unbaked::mountSouth),
                Variant.CODEC.fieldOf("pipe_up").forGetter(Unbaked::pipeUp),
                Variant.CODEC.fieldOf("pipe_down").forGetter(Unbaked::pipeDown),
                Variant.CODEC.fieldOf("pipe_east").forGetter(Unbaked::pipeEast),
                Variant.CODEC.fieldOf("pipe_south").forGetter(Unbaked::pipeSouth)
        ).apply(instance, Unbaked::new));

        @Override
        public BlockStateModel bake(ModelBaker baker) {
            Map<Direction, BlockStateModel> mounts = new EnumMap<>(Direction.class);
            mounts.put(Direction.UP, bakePart(baker, this.mountUp));
            mounts.put(Direction.DOWN, bakePart(baker, this.mountDown));
            mounts.put(Direction.EAST, bakePart(baker, this.mountEast));
            mounts.put(Direction.WEST, bakeRotatedPart(baker, this.mountEast));
            mounts.put(Direction.SOUTH, bakePart(baker, this.mountSouth));
            mounts.put(Direction.NORTH, bakeRotatedPart(baker, this.mountSouth));

            Map<Direction, BlockStateModel> pipes = new EnumMap<>(Direction.class);
            pipes.put(Direction.UP, bakePart(baker, this.pipeUp));
            pipes.put(Direction.DOWN, bakePart(baker, this.pipeDown));
            pipes.put(Direction.EAST, bakePart(baker, this.pipeEast));
            pipes.put(Direction.WEST, bakeRotatedPart(baker, this.pipeEast));
            pipes.put(Direction.SOUTH, bakePart(baker, this.pipeSouth));
            pipes.put(Direction.NORTH, bakeRotatedPart(baker, this.pipeSouth));

            BlockStateModel eastCoil = bakePart(baker, this.coilEast);
            BlockStateModel westCoil = bakeRotatedPart(baker, this.coilEast);
            return new MercuryFluxBatteryConnectionsModel(mounts, pipes, eastCoil, westCoil);
        }

        @Override
        public void resolveDependencies(ResolvableModel.Resolver resolver) {
            this.coilEast.resolveDependencies(resolver);
            this.mountUp.resolveDependencies(resolver);
            this.mountDown.resolveDependencies(resolver);
            this.mountEast.resolveDependencies(resolver);
            this.mountSouth.resolveDependencies(resolver);
            this.pipeUp.resolveDependencies(resolver);
            this.pipeDown.resolveDependencies(resolver);
            this.pipeEast.resolveDependencies(resolver);
            this.pipeSouth.resolveDependencies(resolver);
        }

        @Override
        public MapCodec<? extends CustomUnbakedBlockStateModel> codec() {
            return MAP_CODEC;
        }
    }
}
