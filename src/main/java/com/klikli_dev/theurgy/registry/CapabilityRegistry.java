// SPDX-FileCopyrightText: 2023 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.registry;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.calcinationoven.CalcinationOvenBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.distiller.DistillerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.incubator.IncubatorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.liquefactioncauldron.LiquefactionCauldronBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.boiler.BoilerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.calcinationkiln.CalcinationKilnBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation.ExcitationCoilBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.collector.CollectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.HeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pump.PumpBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.tank.TankBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxemitter.MercuryFluxEmitterBlockEntity;
import com.klikli_dev.theurgy.content.capability.HeatProvider;
import com.klikli_dev.theurgy.content.capability.HeatReceiver;
import com.klikli_dev.theurgy.content.capability.MercuryFluxHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiFunction;

public class CapabilityRegistry {

    public static final BlockCapability<ResourceHandler<ItemResource>, @Nullable Direction> ITEM_HANDLER = Capabilities.Item.BLOCK;
    public static final BlockCapability<ResourceHandler<FluidResource>, @Nullable Direction> FLUID_HANDLER = Capabilities.Fluid.BLOCK;

    public static final BlockCapability<MercuryFluxHandler, @Nullable Direction> MERCURY_FLUX_HANDLER = BlockCapability.createSided(
            Theurgy.loc("mercury_flux_handler"),
            MercuryFluxHandler.class);
    public static BlockCapability<HeatProvider, @Nullable Direction> HEAT_PROVIDER = BlockCapability.createSided(
            Theurgy.loc("heat_provider"),
            HeatProvider.class);
    public static BlockCapability<HeatReceiver, @Nullable Direction> HEAT_RECEIVER = BlockCapability.createSided(
            Theurgy.loc("heat_receiver"),
            HeatReceiver.class);

    private static <E extends BlockEntity, T, C> T doubleBlockCapability(Level level, BlockPos pos, @Nullable BlockEntity blockEntity, C context, Class<E> clazz, BiFunction<E, C, T> propertyGetter) {
        if (clazz.isInstance(blockEntity)) {
            return propertyGetter.apply(clazz.cast(blockEntity), context);
        } else if (level.getBlockState(pos).getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) {
            BlockPos below = pos.below();
            BlockEntity blockEntityBelow = level.getBlockEntity(below);
            if (clazz.isInstance(blockEntityBelow)) {
                return propertyGetter.apply(clazz.cast(blockEntityBelow), context);
            }
        }
        return null;
    }

    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        registerCalcinationOven(event);
        registerCaloricFluxEmitter(event);
        registerDigestionVat(event);
        registerDistiller(event);
        registerFermentationVat(event);
        registerIncubator(event);
        registerDivinationCradle(event);
        registerApparatusParts(event);
        registerHeater(event);
        registerBoiler(event);
        registerMercurialEngine(event);
        registerGrinder(event);
        registerCrucible(event);
        registerLiquefactionCauldron(event);
        registerLogisticsCapabilityProxy(event);
        registerLogisticsMercuryFluxConnector(event);
        registerMercuryCatalyst(event);
        registerMercuryCapacitor(event);
        registerMercuryFluxBattery(event);
        registerLegacyMercuryFluxEmitter(event);
        registerPyromanticBrazier(event);
        registerReformationArray(event);
    }

    public static void registerCalcinationOven(RegisterCapabilitiesEvent event) {
        event.registerBlock(
                ITEM_HANDLER,
                (level, pos, state, be, context) ->
                        doubleBlockCapability(level, pos, be, context, CalcinationOvenBlockEntity.class,
                                (blockEntity, side) -> {
                                    if (side == Direction.UP) {
                                        return blockEntity.storageBehaviour.inputInventory;
                                    } else if (side == Direction.DOWN) {
                                        return blockEntity.storageBehaviour.outputInventoryExtractOnlyWrapper;
                                    } else {
                                        return blockEntity.storageBehaviour.inventory;
                                    }
                                }
                        ),
                BlockRegistry.CALCINATION_OVEN.get()
        );

        event.registerBlockEntity(
                HEAT_RECEIVER,
                BlockEntityRegistry.CALCINATION_OVEN.get(),
                (blockEntity, side) -> blockEntity.heatReceiver);
    }

    public static void registerCaloricFluxEmitter(@NotNull RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                MERCURY_FLUX_HANDLER,
                BlockEntityRegistry.CALORIC_FLUX_EMITTER.get(),
                (blockEntity, side) -> blockEntity.mercuryFluxHandler);
    }

    public static void registerDigestionVat(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                ITEM_HANDLER,
                BlockEntityRegistry.DIGESTION_VAT.get(),
                (blockEntity, side) -> {
                    if (side == Direction.UP) {
                        return blockEntity.storageBehaviour.inputInventoryOpenCloseAwareWrapper;
                    } else if (side == Direction.DOWN) {
                        return blockEntity.storageBehaviour.outputInventoryOpenCloseAwareWrapper;
                    } else {
                        return blockEntity.storageBehaviour.inventoryOpenCloseAwareWrapper;
                    }
                }
        );

        event.registerBlockEntity(
                FLUID_HANDLER,
                BlockEntityRegistry.DIGESTION_VAT.get(),
                (blockEntity, side) -> blockEntity.storageBehaviour.fluidTankCloseAwareWrapper
        );
    }

    public static void registerDistiller(RegisterCapabilitiesEvent event) {
        event.registerBlock(
                ITEM_HANDLER,
                (level, pos, state, be, context) ->
                        doubleBlockCapability(level, pos, be, context, DistillerBlockEntity.class,
                                (blockEntity, side) -> {
                                    if (side == Direction.UP) {
                                        return blockEntity.storageBehaviour.inputInventory;
                                    } else if (side == Direction.DOWN) {
                                        return blockEntity.storageBehaviour.outputInventoryExtractOnlyWrapper;
                                    } else {
                                        return blockEntity.storageBehaviour.inventory;
                                    }
                                }
                        ),
                BlockRegistry.DISTILLER.get()
        );

        event.registerBlockEntity(
                HEAT_RECEIVER,
                BlockEntityRegistry.DISTILLER.get(),
                (blockEntity, side) -> blockEntity.heatReceiver);
    }

    public static void registerFermentationVat(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                ITEM_HANDLER,
                BlockEntityRegistry.FERMENTATION_VAT.get(),
                (blockEntity, side) -> {
                    if (side == Direction.UP) {
                        return blockEntity.storageBehaviour.inputInventoryOpenCloseAwareWrapper;
                    } else if (side == Direction.DOWN) {
                        return blockEntity.storageBehaviour.outputInventoryOpenCloseAwareWrapper;
                    } else {
                        return blockEntity.storageBehaviour.inventoryOpenCloseAwareWrapper;
                    }
                }
        );

        event.registerBlockEntity(
                FLUID_HANDLER,
                BlockEntityRegistry.FERMENTATION_VAT.get(),
                (blockEntity, side) -> blockEntity.storageBehaviour.fluidTankCloseAwareWrapper
        );
    }

    public static void registerIncubator(RegisterCapabilitiesEvent event) {
        event.registerBlock(
                ITEM_HANDLER,
                (level, pos, state, be, context) ->
                        doubleBlockCapability(level, pos, be, context, IncubatorBlockEntity.class,
                                (blockEntity, side) -> blockEntity.outputInventoryTakeOnlyWrapper
                        ),
                BlockRegistry.INCUBATOR.get()
        );

        event.registerBlockEntity(
                HEAT_RECEIVER,
                BlockEntityRegistry.INCUBATOR.get(),
                (blockEntity, side) -> blockEntity.heatReceiver);

        event.registerBlockEntity(
                ITEM_HANDLER,
                BlockEntityRegistry.INCUBATOR_SULFUR_VESSEL.get(),
                (blockEntity, side) -> blockEntity.inputInventory);

        event.registerBlockEntity(
                ITEM_HANDLER,
                BlockEntityRegistry.INCUBATOR_SALT_VESSEL.get(),
                (blockEntity, side) -> blockEntity.inputInventory);

        event.registerBlockEntity(
                ITEM_HANDLER,
                BlockEntityRegistry.INCUBATOR_MERCURY_VESSEL.get(),
                (blockEntity, side) -> blockEntity.inputInventory);
    }

    public static void registerDivinationCradle(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                ITEM_HANDLER,
                BlockEntityRegistry.DIVINATION_CRADLE.get(),
                (blockEntity, side) -> blockEntity.rodCapability);
    }

    public static void registerApparatusParts(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                FLUID_HANDLER,
                BlockEntityRegistry.TANK.get(),
                (blockEntity, side) -> blockEntity.tank);
        event.registerBlockEntity(
                ITEM_HANDLER,
                BlockEntityRegistry.TANK.get(),
                (blockEntity, side) -> blockEntity.itemHandler);

        event.registerBlockEntity(
                ITEM_HANDLER,
                BlockEntityRegistry.COLLECTOR.get(),
                (blockEntity, side) -> blockEntity.extractOnly);

        event.registerBlockEntity(
                ITEM_HANDLER,
                BlockEntityRegistry.CALCINATION_KILN.get(),
                (blockEntity, side) -> blockEntity.getItemCapability());

        event.registerBlockEntity(
                FLUID_HANDLER,
                BlockEntityRegistry.PUMP.get(),
                (blockEntity, side) -> blockEntity.tank);

        event.registerBlockEntity(
                ITEM_HANDLER,
                BlockEntityRegistry.PELICAN_VESSEL.get(),
                (blockEntity, side) -> blockEntity.inputInsertOnly);

        event.registerBlockEntity(
                ITEM_HANDLER,
                BlockEntityRegistry.DIGESTION_VESSEL.get(),
                (blockEntity, side) -> {
                    var master = blockEntity.getMasterVessel();
                    return master != null ? master.inputInsertOnly : blockEntity.inputInsertOnly;
                });

        event.registerBlockEntity(
                ITEM_HANDLER,
                BlockEntityRegistry.FERMENTER.get(),
                (blockEntity, side) -> {
                    var master = blockEntity.getMasterFermenter();
                    return master != null ? master.inputInsertOnly : blockEntity.inputInsertOnly;
                });

        event.registerBlockEntity(
                ITEM_HANDLER,
                BlockEntityRegistry.ALUDEL.get(),
                (blockEntity, side) -> {
                    var master = blockEntity.getMasterAludel();
                    return master != null ? master.inputInsertOnly : blockEntity.inputInsertOnly;
                });

        event.registerBlockEntity(
                ITEM_HANDLER,
                BlockEntityRegistry.REFORMATION_STILL.get(),
                (blockEntity, side) -> {
                    var master = blockEntity.getMasterStill();
                    return master != null ? master.inputInsertOnly : blockEntity.inputInsertOnly;
                });

        event.registerBlockEntity(
                ITEM_HANDLER,
                BlockEntityRegistry.EXCITATION_COIL.get(),
                (blockEntity, side) -> {
                    var master = blockEntity.getMasterCoil();
                    return master != null ? master.inputInsertOnly : blockEntity.inputInsertOnly;
                });

        event.registerBlockEntity(
                FLUID_HANDLER,
                BlockEntityRegistry.SAL_AMMONIAC_ACCUMULATOR.get(),
                (blockEntity, side) -> blockEntity.tank);

        event.registerBlockEntity(
                ITEM_HANDLER,
                BlockEntityRegistry.SALT_VESSEL.get(),
                (blockEntity, side) -> blockEntity.insertOnly);

        event.registerBlockEntity(
                ITEM_HANDLER,
                BlockEntityRegistry.MERCURY_VESSEL.get(),
                (blockEntity, side) -> blockEntity.insertOnly);

        event.registerBlockEntity(
                ITEM_HANDLER,
                BlockEntityRegistry.SULFUR_VESSEL.get(),
                (blockEntity, side) -> blockEntity.insertOnly);

        event.registerBlockEntity(
                MERCURY_FLUX_HANDLER,
                BlockEntityRegistry.FLUX_COIL.get(),
                (blockEntity, side) -> blockEntity.mercuryFlux);
    }

    public static void registerBoiler(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                FLUID_HANDLER,
                BlockEntityRegistry.BOILER.get(),
                (blockEntity, side) -> blockEntity.tanks);
    }

    public static void registerGrinder(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                ITEM_HANDLER,
                BlockEntityRegistry.GRINDER.get(),
                (blockEntity, side) -> blockEntity.inputInsertOnly);
    }

    public static void registerCrucible(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                ITEM_HANDLER,
                BlockEntityRegistry.CRUCIBLE.get(),
                (blockEntity, side) -> {
                    if (side == Direction.UP) {
                        return blockEntity.inputInsertOnly;
                    }
                    if (side == Direction.DOWN) {
                        return blockEntity.outputExtractOnly;
                    }
                    return blockEntity.sideCombined;
                });
    }

    public static void registerMercurialEngine(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                MERCURY_FLUX_HANDLER,
                BlockEntityRegistry.MERCURIAL_ENGINE_PEDESTAL.get(),
                (blockEntity, side) -> blockEntity.mercuryFlux);
    }

    public static void registerHeater(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                ITEM_HANDLER,
                BlockEntityRegistry.HEATER.get(),
                (blockEntity, side) -> blockEntity.fuel);

        event.registerBlockEntity(
                MERCURY_FLUX_HANDLER,
                BlockEntityRegistry.MERCURIAL_HEATER.get(),
                (blockEntity, side) -> blockEntity.mercuryFlux);
    }

    public static void registerLiquefactionCauldron(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                HEAT_RECEIVER,
                BlockEntityRegistry.LIQUEFACTION_CAULDRON.get(),
                (blockEntity, side) -> blockEntity.heatReceiver);

        event.registerBlock(
                ITEM_HANDLER,
                (level, pos, state, be, context) ->
                        doubleBlockCapability(level, pos, be, context, LiquefactionCauldronBlockEntity.class, (blockEntity, side) -> {
                                    if (side == Direction.UP) {
                                        return blockEntity.storageBehaviour.inputInventory;
                                    } else if (side == Direction.DOWN) {
                                        return blockEntity.storageBehaviour.outputInventory;
                                    } else {
                                        return blockEntity.storageBehaviour.inventory;
                                    }
                                }
                        ),
                BlockRegistry.LIQUEFACTION_CAULDRON.get()
        );

        event.registerBlock(
                FLUID_HANDLER,
                (level, pos, state, be, context) ->
                        doubleBlockCapability(level, pos, be, context, LiquefactionCauldronBlockEntity.class, (blockEntity, c) -> blockEntity.storageBehaviour.solventTank),
                BlockRegistry.LIQUEFACTION_CAULDRON.get()
        );
    }

    public static void registerLogisticsCapabilityProxy(RegisterCapabilitiesEvent event) {
        BlockCapability.getAllProxyable().forEach(capability -> registerLogisticsCapabilityProxy(event, capability));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void registerLogisticsCapabilityProxy(RegisterCapabilitiesEvent event, BlockCapability capability) {
        event.registerBlockEntity(
                capability,
                BlockEntityRegistry.LOGISTICS_CAPABILITY_PROXY.get(),
                (blockEntity, side) -> blockEntity.resolveProbeCapability(capability)
        );
    }

    public static void registerLogisticsMercuryFluxConnector(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                MERCURY_FLUX_HANDLER,
                BlockEntityRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get(),
                // Expose the connector's own buffer so source blocks can push into it.
                // The connector then forwards buffer contents through the logistics network.
                (blockEntity, side) -> blockEntity.leafNode().buffer());

        event.registerBlockEntity(
                Capabilities.Energy.BLOCK,
                BlockEntityRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get(),
                (blockEntity, side) -> blockEntity.energyLeafNode().buffer());
    }


    public static void registerMercuryCatalyst(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                MERCURY_FLUX_HANDLER,
                BlockEntityRegistry.MERCURY_CATALYST.get(),
                (blockEntity, side) -> blockEntity.mercuryFluxHandler);

        event.registerBlockEntity(
                ITEM_HANDLER,
                BlockEntityRegistry.MERCURY_CATALYST.get(),
                (blockEntity, side) -> blockEntity.inventory);
    }

    public static void registerMercuryCapacitor(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                MERCURY_FLUX_HANDLER,
                BlockEntityRegistry.MERCURY_CAPACITOR.get(),
                (blockEntity, side) -> blockEntity.getMercuryFluxHandler(side));
    }

    public static void registerMercuryFluxBattery(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                MERCURY_FLUX_HANDLER,
                BlockEntityRegistry.MERCURY_FLUX_BATTERY.get(),
                (blockEntity, side) -> blockEntity.getMercuryFluxHandler(side));
    }

    public static void registerPyromanticBrazier(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                ITEM_HANDLER,
                BlockEntityRegistry.PYROMANTIC_BRAZIER.get(),
                (blockEntity, side) -> blockEntity.inventory);
        event.registerBlockEntity(
                HEAT_PROVIDER,
                BlockEntityRegistry.PYROMANTIC_BRAZIER.get(),
                (blockEntity, side) -> blockEntity.heatProvider);
    }

    public static void registerReformationArray(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                MERCURY_FLUX_HANDLER,
                BlockEntityRegistry.SULFURIC_FLUX_EMITTER.get(),
                (blockEntity, side) -> blockEntity.mercuryFluxHandler);

        registerMercuryFluxTransporter(event, BlockEntityRegistry.MERCURY_FLUX_TRANSMITTER.get());
        registerMercuryFluxTransporter(event, BlockEntityRegistry.MERCURY_FLUX_RELAY.get());

        event.registerBlockEntity(
                MERCURY_FLUX_HANDLER,
                BlockEntityRegistry.MERCURY_FLUX_RECEIVER.get(),
                (blockEntity, side) -> blockEntity.fluxHandlerForSide(side));
        event.registerBlockEntity(
                Capabilities.Energy.BLOCK,
                BlockEntityRegistry.MERCURY_FLUX_RECEIVER.get(),
                (blockEntity, side) -> blockEntity.energyStorageForSide(side));

        event.registerBlockEntity(
                ITEM_HANDLER,
                BlockEntityRegistry.REFORMATION_RESULT_PEDESTAL.get(),
                (blockEntity, side) -> blockEntity.outputInventoryTakeOnlyWrapper);

        event.registerBlockEntity(
                ITEM_HANDLER,
                BlockEntityRegistry.REFORMATION_TARGET_PEDESTAL.get(),
                (blockEntity, side) -> blockEntity.inputInventory);

        event.registerBlockEntity(
                ITEM_HANDLER,
                BlockEntityRegistry.REFORMATION_SOURCE_PEDESTAL.get(),
                (blockEntity, side) -> blockEntity.inputInventory);
    }

    @SuppressWarnings({"deprecation", "removal"})
    private static void registerLegacyMercuryFluxEmitter(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                MERCURY_FLUX_HANDLER,
                BlockEntityRegistry.MERCURY_FLUX_EMITTER.get(),
                (blockEntity, side) -> {
                    MercuryFluxEmitterBlockEntity emitter = blockEntity;
                    // Only expose capability on the side the emitter is attached to (opposite to FACING).
                    var facing = emitter.getBlockState().getValue(BlockStateProperties.FACING);
                    var attachedSide = facing.getOpposite();
                    if (side == null || side == attachedSide) {
                        return emitter.mercuryFluxHandler;
                    }
                    return null;
                });

        event.registerBlockEntity(
                Capabilities.Energy.BLOCK,
                BlockEntityRegistry.MERCURY_FLUX_EMITTER.get(),
                (blockEntity, side) -> {
                    MercuryFluxEmitterBlockEntity emitter = blockEntity;
                    var facing = emitter.getBlockState().getValue(BlockStateProperties.FACING);
                    var attachedSide = facing.getOpposite();
                    if (side == null || side == attachedSide) {
                        return emitter.energyStorage;
                    }
                    return null;
                });
    }

    private static <T extends MercuryFluxTransporterBlockEntity> void registerMercuryFluxTransporter(
            RegisterCapabilitiesEvent event, BlockEntityType<T> type) {
        event.registerBlockEntity(
                MERCURY_FLUX_HANDLER,
                type,
                (blockEntity, side) -> {
                    // Only expose the capability on the side opposite to FACING (the attached side), or unrestricted.
                    var facing = blockEntity.getBlockState().getValue(BlockStateProperties.FACING);
                    var attachedSide = facing.getOpposite();
                    if (side == null || side == attachedSide) {
                        return blockEntity.mercuryFluxHandler;
                    }
                    return null;
                });

        event.registerBlockEntity(
                Capabilities.Energy.BLOCK,
                type,
                (blockEntity, side) -> {
                    var facing = blockEntity.getBlockState().getValue(BlockStateProperties.FACING);
                    var attachedSide = facing.getOpposite();
                    if (side == null || side == attachedSide) {
                        return blockEntity.energyStorage;
                    }
                    return null;
                });
    }

}
