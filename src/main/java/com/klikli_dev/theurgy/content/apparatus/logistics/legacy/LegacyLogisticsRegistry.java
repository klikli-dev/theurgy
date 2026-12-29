// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.logistics.legacy;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Set;
import java.util.function.Supplier;

/**
 * Compatibility registry for blocks, items and block entities that existed before the inserter/extractor merge.
 * These entries only exist to load and convert old worlds. Remove this whole package in the next Minecraft version.
 */
@Deprecated(forRemoval = true)
// TODO remove in the next Minecraft version once legacy worlds no longer exist.
public final class LegacyLogisticsRegistry {
    private LegacyLogisticsRegistry() {
    }

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Theurgy.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Theurgy.MODID);

    @Deprecated(forRemoval = true)
    // TODO remove in the next Minecraft version once legacy worlds no longer exist.
    public static final DeferredBlock<LegacyLogisticsConnectorBlock> LEGACY_LOGISTICS_ITEM_INSERTER =
            BLOCKS.registerBlock("logistics_item_inserter",
                    p -> new LegacyLogisticsConnectorBlock(p, LegacyConnectorKind.ITEM_PUTS_IN),
                    () -> BlockBehaviour.Properties.of()
                            .strength(0.1f)
                            .noOcclusion()
                            .forceSolidOff());

    @Deprecated(forRemoval = true)
    // TODO remove in the next Minecraft version once legacy worlds no longer exist.
    public static final DeferredBlock<LegacyLogisticsConnectorBlock> LEGACY_LOGISTICS_ITEM_EXTRACTOR =
            BLOCKS.registerBlock("logistics_item_extractor",
                    p -> new LegacyLogisticsConnectorBlock(p, LegacyConnectorKind.ITEM_TAKES_OUT),
                    () -> BlockBehaviour.Properties.of()
                            .strength(0.1f)
                            .noOcclusion()
                            .forceSolidOff());

    @Deprecated(forRemoval = true)
    // TODO remove in the next Minecraft version once legacy worlds no longer exist.
    public static final DeferredBlock<LegacyLogisticsFluidConnectorBlock> LEGACY_LOGISTICS_FLUID_INSERTER =
            BLOCKS.registerBlock("logistics_fluid_inserter",
                    p -> new LegacyLogisticsFluidConnectorBlock(p, LegacyConnectorKind.FLUID_PUTS_IN),
                    () -> BlockBehaviour.Properties.of()
                            .strength(0.1f)
                            .noOcclusion()
                            .forceSolidOff());

    @Deprecated(forRemoval = true)
    // TODO remove in the next Minecraft version once legacy worlds no longer exist.
    public static final DeferredBlock<LegacyLogisticsFluidConnectorBlock> LEGACY_LOGISTICS_FLUID_EXTRACTOR =
            BLOCKS.registerBlock("logistics_fluid_extractor",
                    p -> new LegacyLogisticsFluidConnectorBlock(p, LegacyConnectorKind.FLUID_TAKES_OUT),
                    () -> BlockBehaviour.Properties.of()
                            .strength(0.1f)
                            .noOcclusion()
                            .forceSolidOff());

    @Deprecated(forRemoval = true)
    // TODO remove in the next Minecraft version once legacy worlds no longer exist.
    public static final Supplier<BlockEntityType<LegacyLogisticsConnectorBlockEntity>> LEGACY_LOGISTICS_ITEM_INSERTER_BE =
            BLOCK_ENTITIES.register("logistics_item_inserter",
                    () -> new BlockEntityType<>(LegacyLogisticsConnectorBlockEntity::new, Set.of(LEGACY_LOGISTICS_ITEM_INSERTER.get())));

    @Deprecated(forRemoval = true)
    // TODO remove in the next Minecraft version once legacy worlds no longer exist.
    public static final Supplier<BlockEntityType<LegacyLogisticsConnectorBlockEntity>> LEGACY_LOGISTICS_ITEM_EXTRACTOR_BE =
            BLOCK_ENTITIES.register("logistics_item_extractor",
                    () -> new BlockEntityType<>(LegacyLogisticsConnectorBlockEntity::new, Set.of(LEGACY_LOGISTICS_ITEM_EXTRACTOR.get())));

    @Deprecated(forRemoval = true)
    // TODO remove in the next Minecraft version once legacy worlds no longer exist.
    public static final Supplier<BlockEntityType<LegacyLogisticsConnectorBlockEntity>> LEGACY_LOGISTICS_FLUID_INSERTER_BE =
            BLOCK_ENTITIES.register("logistics_fluid_inserter",
                    () -> new BlockEntityType<>(LegacyLogisticsConnectorBlockEntity::new, Set.of(LEGACY_LOGISTICS_FLUID_INSERTER.get())));

    @Deprecated(forRemoval = true)
    // TODO remove in the next Minecraft version once legacy worlds no longer exist.
    public static final Supplier<BlockEntityType<LegacyLogisticsConnectorBlockEntity>> LEGACY_LOGISTICS_FLUID_EXTRACTOR_BE =
            BLOCK_ENTITIES.register("logistics_fluid_extractor",
                    () -> new BlockEntityType<>(LegacyLogisticsConnectorBlockEntity::new, Set.of(LEGACY_LOGISTICS_FLUID_EXTRACTOR.get())));

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);

        // Item stacks carry no direction, so both old inserter/extractor item ids can alias directly to the
        // unified connector item. NeoForge resolves aliases in item registry lookups (and thus ItemStack codecs)
        // and encoded stacks then use the new item id.
        ItemRegistry.ITEMS.addAlias(Theurgy.loc("logistics_item_inserter"), Theurgy.loc("logistics_item_connector"));
        ItemRegistry.ITEMS.addAlias(Theurgy.loc("logistics_item_extractor"), Theurgy.loc("logistics_item_connector"));
        ItemRegistry.ITEMS.addAlias(Theurgy.loc("logistics_fluid_inserter"), Theurgy.loc("logistics_fluid_connector"));
        ItemRegistry.ITEMS.addAlias(Theurgy.loc("logistics_fluid_extractor"), Theurgy.loc("logistics_fluid_connector"));
    }

    public static BlockEntityType<? extends LegacyLogisticsConnectorBlockEntity> blockEntityType(LegacyConnectorKind kind) {
        return switch (kind) {
            case ITEM_PUTS_IN -> LEGACY_LOGISTICS_ITEM_INSERTER_BE.get();
            case ITEM_TAKES_OUT -> LEGACY_LOGISTICS_ITEM_EXTRACTOR_BE.get();
            case FLUID_PUTS_IN -> LEGACY_LOGISTICS_FLUID_INSERTER_BE.get();
            case FLUID_TAKES_OUT -> LEGACY_LOGISTICS_FLUID_EXTRACTOR_BE.get();
        };
    }

    public static BlockEntity createBlockEntity(LegacyConnectorKind kind, BlockPos pos, BlockState state) {
        return blockEntityType(kind).create(pos, state);
    }

    public static Block newConnectorBlock(LegacyConnectorKind kind) {
        return kind.fluid() ? BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get() : BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get();
    }
}
