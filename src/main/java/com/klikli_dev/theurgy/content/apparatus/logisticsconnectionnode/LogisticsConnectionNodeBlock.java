// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.logisticsconnectionnode;

import com.klikli_dev.theurgy.content.apparatus.DirectionalBlockShape;
import com.klikli_dev.theurgy.content.apparatus.logistics.LogisticsConnectorGeometry;
import com.klikli_dev.theurgy.content.apparatus.logisticsnexus.LogisticsNexusBlockEntity;
import com.klikli_dev.theurgy.content.behaviour.logistics.HasWireEndPoint;
import com.klikli_dev.theurgy.logistics.Logistics;
import com.klikli_dev.theurgy.logistics.Wires;
import com.klikli_dev.theurgy.network.Networking;
import com.klikli_dev.theurgy.network.messages.MessageShowLogisticsNodeStatus;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;

public class LogisticsConnectionNodeBlock extends DirectionalBlock implements EntityBlock, HasWireEndPoint {
    public static final MapCodec<LogisticsConnectionNodeBlock> CODEC = simpleCodec(LogisticsConnectionNodeBlock::new);
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    private static final Map<ResourceKey<Level>, Set<BlockPos>> PENDING_RECONCILE = new ConcurrentHashMap<>();

    public static final DirectionalBlockShape SHAPE = new DirectionalBlockShape(6, 6, 9.9F);

    /**
     * Centre and bounding radius of the {@code orb} elements in {@code logistics_connector_node.json}
     * (all 9 elements span {@code 6.1..9.9} centred at {@code (8, 8, 8)} in model pixels).
     */
    public static final double ORB_CENTER_Y_PX = 8.0;
    public static final double ORB_RADIUS = 1.9 / 16.0;

    public static Vec3 orbCenterLocal(Direction facing) {
        return LogisticsConnectorGeometry.toBlockLocal(facing, 8.0, ORB_CENTER_Y_PX, 8.0);
    }

    /**
     * Central definition of whether a connection node is connected: either it has at least one wire
     * in {@link Wires}, or it has the edge to its attached nexus in {@link Logistics}.
     * Never force-loads chunks.
     */
    public static boolean isConnected(ServerLevel level, BlockPos pos, BlockState state) {
        if (!Wires.get(level).getWires(pos).isEmpty()) {
            return true;
        }
        GlobalPos nodePos = GlobalPos.of(level.dimension(), pos);
        GlobalPos attachedPos = GlobalPos.of(level.dimension(), pos.relative(state.getValue(FACING).getOpposite()));
        return Logistics.get().hasConnection(nodePos, attachedPos);
    }

    /**
     * Synchronizes {@link #ACTIVE} for the node at {@code pos} if its chunk is already loaded.
     */
    public static void updateActiveState(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof LogisticsConnectionNodeBlock)) {
            return;
        }
        boolean connected = isConnected(level, pos, state);
        if (state.getValue(ACTIVE) != connected) {
            level.setBlock(pos, state.setValue(ACTIVE, connected), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getChunk() instanceof LevelChunk chunk)) {
            return;
        }
        forEachNodeInChunk(chunk, pos -> PENDING_RECONCILE
                .computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet())
                .add(pos));
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING_RECONCILE.isEmpty()) {
            return;
        }
        var iterator = PENDING_RECONCILE.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            ServerLevel level = event.getServer().getLevel(entry.getKey());
            Set<BlockPos> positions = entry.getValue();
            iterator.remove();
            if (level == null) {
                continue;
            }
            Set<ChunkPos> chunksWithNewBlockEntities = new HashSet<>();
            for (BlockPos pos : positions) {
                if (reconcileNodeAt(level, pos)) {
                    chunksWithNewBlockEntities.add(ChunkPos.containing(pos));
                }
            }
            for (ChunkPos chunkPos : chunksWithNewBlockEntities) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(chunkPos.x(), chunkPos.z());
                if (chunk != null) {
                    sendChunkToTrackingPlayers(level, chunk);
                }
            }
        }
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        PENDING_RECONCILE.clear();
    }

    public static void reconcileNodesInChunk(ServerLevel level, LevelChunk chunk) {
        boolean createdAny = false;
        Block nodeBlock = BlockRegistry.LOGISTICS_CONNECTION_NODE.get();
        LevelChunkSection[] sections = chunk.getSections();
        int minSectionY = chunk.getMinSectionY();
        ChunkPos chunkPos = chunk.getPos();
        int baseX = chunkPos.getMinBlockX();
        int baseZ = chunkPos.getMinBlockZ();
        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection section = sections[i];
            if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(nodeBlock))) {
                continue;
            }
            int baseY = SectionPos.sectionToBlockCoord(minSectionY + i);
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        if (section.getBlockState(x, y, z).is(nodeBlock)) {
                            BlockPos pos = new BlockPos(baseX + x, baseY + y, baseZ + z);
                            createdAny |= ensureBlockEntity(chunk, pos);
                            updateActiveState(level, pos);
                        }
                    }
                }
            }
        }
        if (createdAny) {
            sendChunkToTrackingPlayers(level, chunk);
        }
    }

    /**
     * Ensures a node at {@code pos} (if its chunk is already loaded) has a block entity and up-to-date
     * {@link #ACTIVE} state. Returns {@code true} if a missing block entity was created and the chunk needs resync.
     */
    private static boolean reconcileNodeAt(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof LogisticsConnectionNodeBlock)) {
            return false;
        }
        LevelChunk chunk = level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(pos.getX()),
                SectionPos.blockToSectionCoord(pos.getZ()));
        boolean created = chunk != null && ensureBlockEntity(chunk, pos);
        updateActiveState(level, pos);
        return created;
    }

    private static boolean ensureBlockEntity(LevelChunk chunk, BlockPos pos) {
        if (chunk.getBlockEntity(pos) != null) {
            return false;
        }
        BlockEntity created = chunk.getBlockEntity(pos, LevelChunk.EntityCreationType.IMMEDIATE);
        if (created != null) {
            chunk.markUnsaved();
            return true;
        }
        return false;
    }

    /**
     * Resends the chunk packet to players already tracking it. On the client, {@code ClientPacketListener.handleBlockEntityData}
     * uses {@code CHECK} and never creates a missing block entity, whereas {@code LevelChunk.replaceWithPacketData}
     * (from {@link ClientboundLevelChunkWithLightPacket}) creates every block entity present in the chunk packet via {@code IMMEDIATE}.
     */
    private static void sendChunkToTrackingPlayers(ServerLevel level, LevelChunk chunk) {
        var packet = new ClientboundLevelChunkWithLightPacket(chunk, level.getLightEngine(), null, null);
        for (ServerPlayer player : level.getChunkSource().chunkMap.getPlayers(chunk.getPos(), false)) {
            player.connection.send(packet);
        }
    }

    private static void forEachNodeInChunk(LevelChunk chunk, Consumer<BlockPos> consumer) {
        Block nodeBlock = BlockRegistry.LOGISTICS_CONNECTION_NODE.get();
        LevelChunkSection[] sections = chunk.getSections();
        int minSectionY = chunk.getMinSectionY();
        ChunkPos chunkPos = chunk.getPos();
        int baseX = chunkPos.getMinBlockX();
        int baseZ = chunkPos.getMinBlockZ();
        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection section = sections[i];
            if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(nodeBlock))) {
                continue;
            }
            int baseY = SectionPos.sectionToBlockCoord(minSectionY + i);
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        if (section.getBlockState(x, y, z).is(nodeBlock)) {
                            consumer.accept(new BlockPos(baseX + x, baseY + y, baseZ + z));
                        }
                    }
                }
            }
        }
    }


    public LogisticsConnectionNodeBlock(Properties properties) {
        super(properties);

        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.UP)
                .setValue(ACTIVE, false));
    }

    @Override
    protected MapCodec<? extends DirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return BlockEntityRegistry.LOGISTICS_CONNECTION_NODE.get().create(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }


    @SuppressWarnings("deprecation")
    @Override
    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        return SHAPE.getShape(pState.getValue(FACING));
    }

    @Override
    protected InteractionResult useItemOn(ItemStack pStack, BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer, InteractionHand pHand, BlockHitResult pHitResult) {
        if (!pLevel.isClientSide() && pHand == InteractionHand.MAIN_HAND && pPlayer.getMainHandItem().isEmpty()) {
            List<Pair<BlockPos, Integer>> result = new ArrayList<>();
            var connected = Logistics.get().getNetwork(GlobalPos.of(pLevel.dimension(), pPos));

            if (connected != null) {
                for (var block : connected.nodes()) {
                    if (block.dimension().equals(pLevel.dimension())) {
                        result.add(Pair.of(block.pos(), 0xFFFF00));
                    }
                }
                Networking.sendTo((ServerPlayer) pPlayer, new MessageShowLogisticsNodeStatus(result));

            }
            return InteractionResult.SUCCESS;
        }

        return InteractionResult.PASS;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState pState, ServerLevel pLevel, BlockPos pPos, boolean pMovedByPiston) {
        Containers.updateNeighboursAfterDestroy(pState, pLevel, pPos);

        var removedWires = Wires.get(pLevel).removeWiresFor(pPos);
        Block.popResource(pLevel, pPos, new ItemStack(ItemRegistry.COPPER_WIRE.get(), removedWires));
        Logistics.get().remove(GlobalPos.of(pLevel.dimension(), pPos));
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (state.is(oldState.getBlock())) {
            if (state.getValue(FACING) != oldState.getValue(FACING)) {
                updateActiveState(serverLevel, pos);
            }
            return;
        }

        var attachedPos = pos.relative(state.getValue(FACING).getOpposite());
        if (level.getBlockEntity(attachedPos) instanceof LogisticsNexusBlockEntity nexus && nexus.nexusId() != null) {
            var logistics = Logistics.get();
            var nodePos = GlobalPos.of(level.dimension(), pos);
            var nexusPos = GlobalPos.of(level.dimension(), attachedPos);
            logistics.add(nodePos, nexusPos);
        } else {
            Logistics.get().add(GlobalPos.of(level.dimension(), pos));
        }
        updateActiveState(serverLevel, pos);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> pBuilder) {
        pBuilder.add(FACING, ACTIVE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext pContext) {
        Direction direction = pContext.getClickedFace();
        BlockState blockstate = pContext.getLevel().getBlockState(pContext.getClickedPos().relative(direction.getOpposite()));
        return blockstate.is(this) && blockstate.getValue(FACING) == direction
                ? this.defaultBlockState().setValue(FACING, direction.getOpposite())
                : this.defaultBlockState().setValue(FACING, direction);
    }

    @SuppressWarnings("deprecation")
    @Override
    public boolean canSurvive(BlockState pState, LevelReader pLevel, BlockPos pPos) {
//        //the connection node can only be placed on a solid face
//        Direction direction = pState.getValue(FACING);
//        BlockPos blockpos = pPos.relative(direction.getOpposite());
//        BlockState blockstate = pLevel.getBlockState(blockpos);
//        return blockstate.isFaceSturdy(pLevel, blockpos, direction);

        //The connection node can be connected to any block that is not air.
        Direction direction = pState.getValue(FACING);
        BlockPos blockpos = pPos.relative(direction.getOpposite());
        return !pLevel.getBlockState(blockpos).isAir();
    }

    @SuppressWarnings("deprecation")
    @Override
    public BlockState updateShape(BlockState pState, LevelReader pLevel, ScheduledTickAccess pTickAccess, BlockPos pCurrentPos, Direction pFacing, BlockPos pFacingPos, BlockState pFacingState, RandomSource pRandom) {
        return pFacing.getOpposite() == pState.getValue(FACING) && !pState.canSurvive(pLevel, pCurrentPos) ? Blocks.AIR.defaultBlockState() : pState;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (level.isClientSide() && state.getValue(ACTIVE)) {
            LogisticsConnectionNodeClientParticles.animateTick(state, level, pos, random);
        }
    }
}
