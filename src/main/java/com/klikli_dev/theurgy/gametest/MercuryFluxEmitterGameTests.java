// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.LogisticsMercuryFluxConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercurycapacitor.MercuryCapacitorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercurycatalyst.MercuryCatalystBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxBeamTargets;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterSelectedPoint;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterStatus;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxemitter.MercuryFluxEmitterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxrelay.MercuryFluxRelayBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxtransmitter.MercuryFluxTransmitterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxemitter.MercuryFluxEmitterSelectedPoint;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.DataComponentRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.List;

@SuppressWarnings({"deprecation", "removal"})
public class MercuryFluxEmitterGameTests {

    private static final BlockPos CATALYST_POS = new BlockPos(2, 1, 2);
    private static final BlockPos EMITTER_POS = new BlockPos(2, 2, 2);  // Above the catalyst
    private static final BlockPos CAPACITOR_POS = new BlockPos(5, 1, 2); // A few blocks away

    // --- Placement & State ---

    public static void placementWithFacing(GameTestHelper helper) {
        helper.setBlock(EMITTER_POS, BlockRegistry.MERCURY_FLUX_EMITTER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));

        helper.assertBlockPresent(BlockRegistry.MERCURY_FLUX_EMITTER.get(), EMITTER_POS);
        helper.assertBlockProperty(EMITTER_POS, BlockStateProperties.FACING, Direction.UP);
        helper.succeed();
    }

    // --- Energy ---

    public static void hasEnergyStorage(GameTestHelper helper) {
        helper.setBlock(EMITTER_POS, BlockRegistry.MERCURY_FLUX_EMITTER.get());

        helper.succeedWhen(() -> {
            var blockEntity = helper.getBlockEntity(EMITTER_POS, MercuryFluxEmitterBlockEntity.class);
            helper.assertTrue(blockEntity != null, "Block entity should exist");
            helper.assertTrue(blockEntity.mercuryFluxHandler.getCapacityAsInt() == MercuryFluxEmitterBlockEntity.CAPACITY, "Should have correct energy capacity (" + MercuryFluxEmitterBlockEntity.CAPACITY + ")");
        });
    }

    // --- Target Selection (Linking) ---

    public static void linkTarget(GameTestHelper helper) {
        // Setup: Catalyst generates flux, Emitter on top, Capacitor a few blocks away
        helper.setBlock(CATALYST_POS, BlockRegistry.MERCURY_CATALYST.get());
        helper.setBlock(EMITTER_POS, BlockRegistry.MERCURY_FLUX_EMITTER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        helper.setBlock(CAPACITOR_POS, BlockRegistry.MERCURY_CAPACITOR.get());

        helper.runAtTickTime(1, () -> {
            var emitter = helper.getBlockEntity(EMITTER_POS, MercuryFluxEmitterBlockEntity.class);
            emitter.setSelectedPoints(
                    List.of(new MercuryFluxEmitterSelectedPoint(helper.absolutePos(CAPACITOR_POS)))
            );
        });

        helper.succeedWhen(() -> {
            var emitter = helper.getBlockEntity(EMITTER_POS, MercuryFluxEmitterBlockEntity.class);
            helper.assertTrue(emitter.getSelectedPoints().size() == 1, "Should have one target linked");
            helper.assertTrue(emitter.getSelectionBehaviour().canCreate(helper.getLevel(),
                            helper.absolutePos(CAPACITOR_POS), helper.getBlockState(CAPACITOR_POS)),
                    "The released emitter must accept a direct flux block as target");
        });
    }

    // --- Flux Transfer Test ---

    public static void transferFluxFromCatalystToCapacitor(GameTestHelper helper) {
        // Setup: Catalyst generates flux, Emitter on top, Capacitor a few blocks away
        helper.setBlock(CATALYST_POS, BlockRegistry.MERCURY_CATALYST.get());
        helper.setBlock(EMITTER_POS, BlockRegistry.MERCURY_FLUX_EMITTER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        helper.setBlock(CAPACITOR_POS, BlockRegistry.MERCURY_CAPACITOR.get());

        // Link emitter to capacitor
        helper.runAtTickTime(1, () -> {
            var emitter = helper.getBlockEntity(EMITTER_POS, MercuryFluxEmitterBlockEntity.class);
            emitter.setSelectedPoints(
                    List.of(new MercuryFluxEmitterSelectedPoint(helper.absolutePos(CAPACITOR_POS)))
            );
        });

        // Insert crude mercury into catalyst to generate flux
        helper.runAtTickTime(2, () -> {
            var catalyst = helper.getBlockEntity(CATALYST_POS, MercuryCatalystBlockEntity.class);
            catalyst.inventory.set(0, ItemResource.of(new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 1)), new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 1).getCount());
        });

        // Wait for flux to be transferred from catalyst -> emitter -> capacitor
        // The transfer happens every 20 ticks (1 second)
        helper.succeedWhen(() -> {
            var capacitor = helper.getBlockEntity(CAPACITOR_POS, MercuryCapacitorBlockEntity.class);
            helper.assertTrue(
                    capacitor.mercuryFluxHandler.getAmountAsInt() > 0,
                    "Mercury Capacitor should have received flux from Mercury Flux Emitter"
            );
        });
    }

    // --- Direct transfer into machines and FE targets ---

    public static void directFluxAndFeTransfer(GameTestHelper helper) {
        // Flux can be inserted straight into a machine/store without a receiver.
        BlockPos fluxEmitterPos = new BlockPos(2, 2, 2);
        BlockPos batteryPos = new BlockPos(7, 1, 2);
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.STONE);
        helper.setBlock(fluxEmitterPos, BlockRegistry.MERCURY_FLUX_EMITTER.get());
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());

        // The connector exposes both a mercury flux and a NeoForge Energy capability, so the released emitter
        // can feed both channels directly into the same linked target.
        BlockPos dualEmitterPos = new BlockPos(2, 2, 8);
        BlockPos connectorPos = new BlockPos(7, 1, 8);
        helper.setBlock(new BlockPos(2, 1, 8), Blocks.STONE);
        helper.setBlock(dualEmitterPos, BlockRegistry.MERCURY_FLUX_EMITTER.get());
        helper.setBlock(connectorPos, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));

        helper.runAfterDelay(1, () -> {
            var fluxEmitter = helper.getBlockEntity(fluxEmitterPos, MercuryFluxEmitterBlockEntity.class);
            fluxEmitter.setSelectedPoints(List.of(new MercuryFluxEmitterSelectedPoint(helper.absolutePos(batteryPos))));
            fluxEmitter.mercuryFluxHandler.set(1000);

            var dualEmitter = helper.getBlockEntity(dualEmitterPos, MercuryFluxEmitterBlockEntity.class);
            dualEmitter.setSelectedPoints(List.of(new MercuryFluxEmitterSelectedPoint(helper.absolutePos(connectorPos))));
            dualEmitter.mercuryFluxHandler.set(1000);
            dualEmitter.energyStorage.set(1000);
        });

        helper.succeedWhen(() -> {
            var fluxEmitter = helper.getBlockEntity(fluxEmitterPos, MercuryFluxEmitterBlockEntity.class);
            var battery = helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class);
            helper.assertTrue(battery.getBankStoredFlux() > 0, "Legacy emitter must insert flux directly into a machine");
            helper.assertTrue(battery.getBankStoredFlux() + fluxEmitter.mercuryFluxHandler.getAmountAsInt() == 1000,
                    "Direct machine transfer must conserve flux");

            var dualEmitter = helper.getBlockEntity(dualEmitterPos, MercuryFluxEmitterBlockEntity.class);
            var connector = helper.getBlockEntity(connectorPos, LogisticsMercuryFluxConnectorBlockEntity.class);
            helper.assertTrue(connector.leafNode().buffer().getAmountAsInt() > 0,
                    "Legacy emitter must insert flux directly into a flux target");
            helper.assertTrue(connector.energyLeafNode().buffer().getAmountAsInt() > 0,
                    "Legacy emitter must insert FE directly into an energy target");
            long fluxTotal = connector.leafNode().buffer().getAmountAsInt() + dualEmitter.mercuryFluxHandler.getAmountAsInt();
            long energyTotal = connector.energyLeafNode().buffer().getAmountAsInt() + dualEmitter.energyStorage.getAmountAsInt();
            helper.assertTrue(fluxTotal == 1000, "Direct flux target must conserve flux, total=" + fluxTotal);
            helper.assertTrue(energyTotal == 1000, "Direct FE target must conserve energy, total=" + energyTotal);
        });
    }

    // --- Redstone ---

    public static void redstoneDisabledState(GameTestHelper helper) {
        // The released 26.1.2 emitter has an ENABLED block state and stops transferring while it is false.
        // It does not update that state from neighbouring signals itself (that stayed unchanged on restore).
        BlockPos emitterPos = new BlockPos(2, 2, 4);
        BlockPos supportPos = new BlockPos(2, 1, 4);
        BlockPos capacitorPos = new BlockPos(6, 1, 4);
        helper.setBlock(supportPos, Blocks.STONE);
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_EMITTER.get()
                .defaultBlockState().setValue(BlockStateProperties.ENABLED, false));
        helper.setBlock(capacitorPos, BlockRegistry.MERCURY_CAPACITOR.get());
        helper.runAfterDelay(1, () -> {
            var emitter = helper.getBlockEntity(emitterPos, MercuryFluxEmitterBlockEntity.class);
            emitter.setSelectedPoints(List.of(new MercuryFluxEmitterSelectedPoint(helper.absolutePos(capacitorPos))));
            emitter.mercuryFluxHandler.set(1000);
            helper.runAfterDelay(25, () -> {
                var capacitor = helper.getBlockEntity(capacitorPos, MercuryCapacitorBlockEntity.class);
                helper.assertTrue(capacitor.mercuryFluxHandler.getAmountAsInt() == 0,
                        "A disabled legacy emitter must not transfer flux");
                helper.assertTrue(emitter.mercuryFluxHandler.getAmountAsInt() == 1000,
                        "A disabled legacy emitter must keep its buffer");
                helper.setBlock(emitterPos, helper.getBlockState(emitterPos)
                        .setValue(BlockStateProperties.ENABLED, true));
                helper.succeedWhen(() -> helper.assertTrue(capacitor.mercuryFluxHandler.getAmountAsInt() > 0,
                        "Enabling the legacy emitter must resume transfer"));
            });
        });
    }

    // --- Loading data saved by the released emitter ---

    public static void loadReleasedSavedData(GameTestHelper helper) {
        BlockPos emitterPos = new BlockPos(2, 2, 4);
        BlockPos supportPos = new BlockPos(2, 1, 4);
        BlockPos capacitorPos = new BlockPos(6, 1, 4);
        helper.setBlock(supportPos, Blocks.STONE);
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_EMITTER.get());
        helper.setBlock(capacitorPos, BlockRegistry.MERCURY_CAPACITOR.get());

        helper.runAfterDelay(1, () -> {
            var emitter = helper.getBlockEntity(emitterPos, MercuryFluxEmitterBlockEntity.class);
            var registries = helper.getLevel().registryAccess();
            // The released saved data format: mercuryFluxHandler.energy, energyStorage.energy and selectedPoints.
            TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
            ValueOutput fluxOutput = output.child("mercuryFluxHandler");
            fluxOutput.putInt("energy", 456);
            ValueOutput energyOutput = output.child("energyStorage");
            energyOutput.putInt("energy", 123);
            output.store("selectedPoints", MercuryFluxEmitterSelectedPoint.LIST_CODEC,
                    List.of(new MercuryFluxEmitterSelectedPoint(helper.absolutePos(capacitorPos))));

            emitter.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, output.buildResult()));
            emitter.onLoad();

            helper.assertTrue(emitter.mercuryFluxHandler.getAmountAsInt() == 456,
                    "Released saved data must restore stored mercury flux");
            helper.assertTrue(emitter.energyStorage.getAmountAsInt() == 123,
                    "Released saved data must restore stored FE");
            helper.assertTrue(emitter.getSelectedPoints().size() == 1
                            && emitter.getSelectedPoints().getFirst().getBlockPos().equals(helper.absolutePos(capacitorPos)),
                    "Released saved data must restore the selected link");

            helper.succeedWhen(() -> {
                var capacitor = helper.getBlockEntity(capacitorPos, MercuryCapacitorBlockEntity.class);
                helper.assertTrue(capacitor.mercuryFluxHandler.getAmountAsInt() > 0,
                        "A loaded released emitter must keep transferring to its saved link without player action");
            });
        });
    }

    // --- Not a beam target for the new transporters ---

    public static void notBeamTarget(GameTestHelper helper) {
        BlockPos legacyPos = new BlockPos(2, 2, 4);
        BlockPos transmitterPos = new BlockPos(6, 2, 4);
        BlockPos relayPos = new BlockPos(6, 2, 8);
        helper.setBlock(new BlockPos(2, 1, 4), Blocks.STONE);
        helper.setBlock(new BlockPos(6, 1, 4), Blocks.STONE);
        helper.setBlock(new BlockPos(6, 1, 8), Blocks.STONE);
        helper.setBlock(legacyPos, BlockRegistry.MERCURY_FLUX_EMITTER.get());
        helper.setBlock(transmitterPos, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.setBlock(relayPos, BlockRegistry.MERCURY_FLUX_RELAY.get());
        helper.assertTrue(!MercuryFluxBeamTargets.isValidTarget(helper.getBlockState(legacyPos)),
                "The legacy emitter must not be a valid transporter beam target");
        var transmitter = helper.getBlockEntity(transmitterPos, MercuryFluxTransmitterBlockEntity.class);
        var relay = helper.getBlockEntity(relayPos, MercuryFluxRelayBlockEntity.class);
        var legacyPoint = new MercuryFluxTransporterSelectedPoint(helper.absolutePos(legacyPos));
        transmitter.setSelectedPoints(List.of(legacyPoint));
        relay.setSelectedPoints(List.of(legacyPoint));
        helper.assertTrue(transmitter.validateConfiguration() == MercuryFluxTransporterStatus.TARGET_INVALID,
                "Transmitter must reject the legacy emitter as target, got " + transmitter.validateConfiguration());
        helper.assertTrue(relay.validateConfiguration() == MercuryFluxTransporterStatus.TARGET_INVALID,
                "Relay must reject the legacy emitter as target, got " + relay.validateConfiguration());
        helper.succeed();
    }

    // --- Drops ---

    public static void dropsWithComponents(GameTestHelper helper) {
        BlockPos emitterPos = new BlockPos(4, 2, 4);
        BlockPos supportPos = new BlockPos(4, 1, 4);
        helper.setBlock(supportPos, Blocks.STONE);
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_EMITTER.get());
        var emitter = helper.getBlockEntity(emitterPos, MercuryFluxEmitterBlockEntity.class);
        emitter.mercuryFluxHandler.set(321);
        helper.getLevel().destroyBlock(helper.absolutePos(emitterPos), true, null);
        helper.succeedWhen(() -> {
            boolean found = false;
            for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                    new AABB(helper.absolutePos(emitterPos)).inflate(2.0))) {
                ItemStack stack = entity.getItem();
                if (stack.is(ItemRegistry.MERCURY_FLUX_EMITTER.get())) {
                    int stored = stack.getOrDefault(DataComponentRegistry.MERCURY_FLUX_STORAGE.get(), -1);
                    helper.assertTrue(stored == 321, "Dropped emitter should keep its flux component, got " + stored);
                    found = true;
                }
            }
            helper.assertTrue(found, "Breaking the legacy emitter must drop a Mercury Flux Emitter item");
        });
    }

    // --- No recipe for the deprecated block ---

    public static void noRecipe(GameTestHelper helper) {
        var recipes = helper.getLevel().getServer().getRecipeManager().recipeMap().byType(RecipeType.CRAFTING);
        boolean found = false;
        for (var holder : recipes) {
            if (holder.value() instanceof ShapedRecipe shaped
                    && shaped.assemble(CraftingInput.EMPTY).is(ItemRegistry.MERCURY_FLUX_EMITTER.get())) {
                found = true;
                break;
            }
        }
        helper.assertTrue(!found, "The deprecated Mercury Flux Emitter must not have a crafting recipe");
        helper.succeed();
    }
}
