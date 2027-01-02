// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock;

import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionPlants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.ApparatusPipe;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pump.PumpBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * An apparatus network: all brass pipes and apparatus blocks reachable from a start position.
 * <p>
 * Connectivity:
 * <ul>
 *     <li>Brass pipe to brass pipe: both pipes have the connection bit set on the shared face.</li>
 *     <li>Brass pipe to apparatus block: the pipe has the connection bit set on the shared face.</li>
 *     <li>Apparatus block to apparatus block: only when both blocks explicitly couple via
 *     {@link ApparatusBlock#connectsDirectlyTo} (e.g. stacked kiln/heater, boiler/heater, bellows/heater, engine/pedestal).</li>
 * </ul>
 * The connection bits are maintained by {@link ApparatusPipe} implementations, so the scan only reads block states.
 * <p>
 * Unloaded chunks are treated as a boundary: the scan is then marked {@link Status#NOT_LOADED} and must not be trusted.
 */
public final class ApparatusNetwork {

    /**
     * Maximum number of pipes and apparatus blocks in one network. Larger networks are reported as {@link Status#TOO_LARGE}.
     */
    public static final int MAX_SIZE = 512;

    public enum Status {
        COMPLETE,
        NOT_LOADED,
        TOO_LARGE
    }

    private final Status status;
    private final Set<BlockPos> pipes;
    private final Set<BlockPos> apparatus;
    private final Set<BlockPos> parts;
    private final Map<ApparatusRole, Set<BlockPos>> partsByRole;
    private final Map<Identifier, List<BlockPos>> controllers;
    private final Map<Identifier, ApparatusMachineType> machineTypes;

    private ApparatusNetwork(Status status, Set<BlockPos> pipes, Set<BlockPos> apparatus, Set<BlockPos> parts,
                             Map<ApparatusRole, Set<BlockPos>> partsByRole, Map<Identifier, List<BlockPos>> controllers,
                             Map<Identifier, ApparatusMachineType> machineTypes) {
        this.status = status;
        this.pipes = Collections.unmodifiableSet(pipes);
        this.apparatus = Collections.unmodifiableSet(apparatus);
        this.parts = Collections.unmodifiableSet(parts);
        this.partsByRole = Collections.unmodifiableMap(partsByRole);
        this.controllers = Collections.unmodifiableMap(controllers);
        this.machineTypes = Collections.unmodifiableMap(machineTypes);
    }

    /**
     * Scans the network from a single start position with the default size cap.
     */
    public static ApparatusNetwork scan(LevelReader level, BlockPos start) {
        return scan(level, List.of(start), MAX_SIZE);
    }

    /**
     * Scans the network reachable from any of the start positions.
     *
     * @param maxSize maximum number of pipes and apparatus blocks to visit
     */
    public static ApparatusNetwork scan(LevelReader level, Collection<BlockPos> starts, int maxSize) {
        Set<BlockPos> pipes = new HashSet<>();
        Set<BlockPos> apparatus = new HashSet<>();
        Set<BlockPos> parts = new HashSet<>();
        Map<ApparatusRole, Set<BlockPos>> partsByRole = new HashMap<>();
        Map<Identifier, List<BlockPos>> controllers = new HashMap<>();
        Map<Identifier, ApparatusMachineType> machineTypes = new HashMap<>();

        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        for (BlockPos start : starts) {
            if (visited.add(start)) {
                queue.add(start);
            }
        }

        boolean notLoaded = false;
        boolean tooLarge = false;
        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            if (!level.hasChunkAt(pos)) {
                notLoaded = true;
                continue;
            }

            BlockState state = level.getBlockState(pos);
            boolean isPipe = state.getBlock() instanceof ApparatusPipe;
            boolean isApparatus = !isPipe && state.getBlock() instanceof ApparatusBlock node && node.isNetworkNode(state);
            if (!isPipe && !isApparatus) {
                continue;
            }

            if (pipes.size() + apparatus.size() >= maxSize) {
                tooLarge = true;
                break;
            }

            if (isPipe) {
                pipes.add(pos);
            } else {
                apparatus.add(pos);
            }

            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof ApparatusPart part && part.getApparatusRole() != null) {
                parts.add(pos);
                partsByRole.computeIfAbsent(part.getApparatusRole(), role -> new HashSet<>()).add(pos);
            }
            if (blockEntity instanceof ApparatusControllerBlockEntity controller) {
                ApparatusMachineType type = controller.getMachineType();
                machineTypes.putIfAbsent(type.id(), type);
                controllers.computeIfAbsent(type.id(), id -> new ArrayList<>()).add(pos);
            }

            for (Direction direction : Direction.values()) {
                if (!isLinked(level, pos, state, isPipe, direction)) {
                    continue;
                }
                BlockPos next = pos.relative(direction);
                if (visited.add(next)) {
                    queue.add(next);
                }
            }
        }

        Status status;
        if (tooLarge) {
            status = Status.TOO_LARGE;
        } else if (notLoaded) {
            status = Status.NOT_LOADED;
        } else {
            status = Status.COMPLETE;
        }

        return new ApparatusNetwork(status, pipes, apparatus, parts, partsByRole, controllers, machineTypes);
    }

    /**
     * Whether the block at {@code pos} (with state {@code state}) links to its neighbour in the given direction.
     * Neighbours in unloaded chunks count as linked, so they get visited and mark the scan as not loaded.
     */
    private static boolean isLinked(LevelReader level, BlockPos pos, BlockState state, boolean fromPipe, Direction direction) {
        if (fromPipe && !ApparatusPipe.isConnected(state, direction)) {
            return false;
        }

        BlockPos neighbourPos = pos.relative(direction);
        if (!level.hasChunkAt(neighbourPos)) {
            return true;
        }

        BlockState neighbour = level.getBlockState(neighbourPos);
        if (neighbour.getBlock() instanceof ApparatusPipe) {
            //pipe to pipe, or apparatus to pipe (including pipe-mounted parts): the pipe must point back at us
            return ApparatusPipe.isConnected(neighbour, direction.getOpposite());
        }
        if (neighbour.getBlock() instanceof ApparatusBlock neighbourApparatus) {
            if (!neighbourApparatus.isNetworkNode(neighbour)) {
                return false;
            }
            if (fromPipe) {
                //pipe already checked its own connection bit above; ignore stale bits to blocks without anchors there
                return !neighbourApparatus.getPipeAnchors(neighbour, direction.getOpposite()).isEmpty();
            }
            return state.getBlock() instanceof ApparatusBlock selfApparatus
                    && selfApparatus.connectsDirectlyTo(state, direction, neighbour)
                    && neighbourApparatus.connectsDirectlyTo(neighbour, direction.getOpposite(), state);
        }
        return false;
    }

    public Status getStatus() {
        return this.status;
    }

    public boolean isComplete() {
        return this.status == Status.COMPLETE;
    }

    public Set<BlockPos> getPipes() {
        return this.pipes;
    }

    public Set<BlockPos> getApparatus() {
        return this.apparatus;
    }

    /**
     * @return all block entities that are apparatus parts with a role
     */
    public Set<BlockPos> getParts() {
        return this.parts;
    }

    public Set<BlockPos> getPartsWithRole(ApparatusRole role) {
        return this.partsByRole.getOrDefault(role, Collections.emptySet());
    }

    public Map<ApparatusRole, Set<BlockPos>> getPartsByRole() {
        return this.partsByRole;
    }

    /**
     * @return all controllers, grouped by machine type identifier
     */
    public Map<Identifier, List<BlockPos>> getControllers() {
        return this.controllers;
    }

    /**
     * @return the machine types of all controllers in this network
     */
    public Set<ApparatusMachineType> getMachineTypes() {
        return Set.copyOf(this.machineTypes.values());
    }

    public Optional<ApparatusMachineType> getMachineType(Identifier id) {
        return Optional.ofNullable(this.machineTypes.get(id));
    }

    /**
     * @return true if controllers of more than one machine type are present. Such a network is invalid.
     */
    public boolean hasMixedMachines() {
        return this.controllers.size() > 1;
    }

    /**
     * @return the master controller position of the given machine type: the lowest position, or empty if there is none.
     */
    public Optional<BlockPos> getMasterController(Identifier machineId) {
        return this.controllers.getOrDefault(machineId, List.of()).stream().min(BlockPos::compareTo);
    }

    /**
     * @return true if the given controller is the elected master of its machine type in a network that is not mixed.
     */
    public boolean isMasterController(Identifier machineId, BlockPos pos) {
        return !this.hasMixedMachines() && this.getMasterController(machineId).filter(pos::equals).isPresent();
    }

    /**
     * Resolves the position a player, the HUD or Jade interacts with to the network node that represents it, e.g. the
     * lower half of a two-block apparatus. Returns {@code pos} itself for everything else.
     */
    public static BlockPos resolveNodePos(LevelReader level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) {
            return pos;
        }
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof ApparatusBlock apparatus ? apparatus.interactionPos(state, pos) : pos;
    }

    /**
     * @return true if {@code pos} has at least one neighbouring {@link ApparatusPipe} connected to it.
     */
    public static boolean hasDirectPipe(LevelReader level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            BlockPos neighbourPos = pos.relative(direction);
            if (!level.hasChunkAt(neighbourPos)) {
                continue;
            }
            BlockState neighbour = level.getBlockState(neighbourPos);
            if (neighbour.getBlock() instanceof ApparatusPipe
                    && ApparatusPipe.isConnected(neighbour, direction.getOpposite())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Marks all controllers in the network(s) touching the changed position as dirty, so that they rescan next tick.
     * Call this whenever a pipe or apparatus block is placed, removed, or changes its connections.
     * <p>
     * The scan starts from all neighbours of the changed position, which covers every network that the change may have split or joined.
     * Does nothing on the client.
     */
    public static void onChanged(LevelReader level, BlockPos changed) {
        if (level instanceof Level serverOrClient && serverOrClient.isClientSide()) {
            return;
        }
        //the plant of any host may have changed, so the motion system scans again
        MotionPlants.invalidate(level);

        List<BlockPos> neighbours = new ArrayList<>(6);
        for (Direction direction : Direction.values()) {
            neighbours.add(changed.relative(direction));
        }

        ApparatusNetwork network = scan(level, neighbours, MAX_SIZE);
        for (List<BlockPos> controllerPositions : network.getControllers().values()) {
            for (BlockPos controllerPos : controllerPositions) {
                if (level.getBlockEntity(controllerPos) instanceof ApparatusControllerBlockEntity controller) {
                    controller.markNetworkDirty();
                }
            }
        }
        for (BlockPos pumpPos : network.getPartsWithRole(ApparatusRole.PUMP)) {
            if (level.getBlockEntity(pumpPos) instanceof PumpBlockEntity pump) {
                pump.markNetworkDirty();
            }
        }
    }
}
