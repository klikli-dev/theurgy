/*
 * SPDX-FileCopyrightText: 2022 klikli-dev
 *
 * SPDX-License-Identifier: MIT
 */

package com.klikli_dev.theurgy.registry;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.behaviour.filter.FilterMode;
import com.klikli_dev.theurgy.logistics.WireEndPoint;
import com.klikli_dev.theurgy.util.TheurgyExtraCodecs;
import com.klikli_dev.theurgy.util.TheurgyExtraStreamCodecs;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Map;
import java.util.UUID;

public class DataComponentRegistry {

    public static final DeferredRegister.DataComponents DATA_COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Theurgy.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> MERCURY_FLUX_STORAGE = DATA_COMPONENTS.registerComponentType("mercury_flux_storage", builder -> builder
            .persistent(Codec.INT)
            .networkSynchronized(ByteBufCodecs.INT)
            .cacheEncoding()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> MERCURY_FLUX_TO_CONVERT = DATA_COMPONENTS.registerComponentType("mercury_flux_to_convert", builder -> builder
            .persistent(Codec.INT)
            .networkSynchronized(ByteBufCodecs.INT)
            .cacheEncoding()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CURRENT_MERCURY_FLUX_PER_TICK = DATA_COMPONENTS.registerComponentType("current_mercury_flux_per_tick", builder -> builder
            .persistent(Codec.INT)
            .networkSynchronized(ByteBufCodecs.INT)
            .cacheEncoding()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<TagKey<Block>>> DIVINATION_SETTINGS_ALLOWED_BLOCKS_TAG = DATA_COMPONENTS.registerComponentType("divination_settings_allowed_blocks_tag", builder -> builder
            .persistent(TagKey.codec(Registries.BLOCK))
            .networkSynchronized(ByteBufCodecs.fromCodec(TagKey.codec(Registries.BLOCK)))
            .cacheEncoding()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<TagKey<Block>>> DIVINATION_SETTINGS_DISALLOWED_BLOCKS_TAG = DATA_COMPONENTS.registerComponentType("divination_settings_disallowed_blocks_tag", builder -> builder
            .persistent(TagKey.codec(Registries.BLOCK))
            .networkSynchronized(ByteBufCodecs.fromCodec(TagKey.codec(Registries.BLOCK)))
            .cacheEncoding()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> DIVINATION_SETTINGS_DURATION = DATA_COMPONENTS.registerComponentType("divination_settings_duration", builder -> builder
            .persistent(Codec.INT)
            .networkSynchronized(ByteBufCodecs.INT)
            .cacheEncoding()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> DIVINATION_SETTINGS_MAX_DAMAGE = DATA_COMPONENTS.registerComponentType("divination_settings_max_damage", builder -> builder
            .persistent(Codec.INT)
            .networkSynchronized(ByteBufCodecs.INT)
            .cacheEncoding()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> DIVINATION_SETTINGS_RANGE = DATA_COMPONENTS.registerComponentType("divination_settings_range", builder -> builder
            .persistent(Codec.INT)
            .networkSynchronized(ByteBufCodecs.INT)
            .cacheEncoding()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ToolMaterial>> DIVINATION_SETTINGS_TIER = DATA_COMPONENTS.registerComponentType("divination_settings_tier", builder -> builder
            .persistent(TheurgyExtraCodecs.TIERS_CODEC)
            .networkSynchronized(TheurgyExtraStreamCodecs.TIERS_STREAM_CODEC)
            .cacheEncoding()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> DIVINATION_SETTINGS_ALLOW_ATTUNING = DATA_COMPONENTS.registerComponentType("divination_settings_allow_attuning", builder -> builder
            .persistent(Codec.BOOL)
            .networkSynchronized(ByteBufCodecs.BOOL)
            .cacheEncoding()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> DIVINATION_DISTANCE = DATA_COMPONENTS.registerComponentType("divination_distance", builder -> builder
            .persistent(Codec.FLOAT)
            .networkSynchronized(ByteBufCodecs.FLOAT)
            .cacheEncoding()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BlockPos>> DIVINATION_POS = DATA_COMPONENTS.registerComponentType("divination_pos", builder -> builder
            .persistent(BlockPos.CODEC)
            .networkSynchronized(BlockPos.STREAM_CODEC)
            .cacheEncoding()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Holder<Block>>> DIVINATION_LINKED_BLOCK = DATA_COMPONENTS.registerComponentType("divination_linked_block", builder -> builder
            .persistent(BuiltInRegistries.BLOCK.holderByNameCodec())
            .networkSynchronized(ByteBufCodecs.holderRegistry(Registries.BLOCK))
            .cacheEncoding()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<TagKey<Block>>> DIVINATION_LINKED_TAG = DATA_COMPONENTS.registerComponentType("divination_linked_tag", builder -> builder
            .persistent(TagKey.codec(Registries.BLOCK))
            .networkSynchronized(ByteBufCodecs.fromCodec(TagKey.codec(Registries.BLOCK)))
            .cacheEncoding()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<WireEndPoint>> WIRE_END_POINT = DATA_COMPONENTS.registerComponentType("wire_end_point", builder -> builder
            .persistent(WireEndPoint.CODEC)
            .networkSynchronized(WireEndPoint.STREAM_CODEC)
            .cacheEncoding()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GlobalPos>> MERCURIAL_WAND_LINK_POS = DATA_COMPONENTS.registerComponentType("mercurial_wand_link_pos", builder -> builder
            .persistent(GlobalPos.CODEC)
            .networkSynchronized(GlobalPos.STREAM_CODEC)
            .cacheEncoding()
    );

    @Deprecated(forRemoval = true)
    // TODO remove in the next Minecraft version once old wand item stacks no longer exist.
    // Kept registered as a plain string so stacks saved with the old wand mode component still load without errors.
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> MERCURIAL_WAND_ITEM_MODE = DATA_COMPONENTS.registerComponentType("mercurial_wand_item_mode", builder -> builder
            .persistent(Codec.STRING)
            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
            .cacheEncoding()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Holder<Item>>> SOURCE_ITEM = DATA_COMPONENTS.registerComponentType("source_item", builder -> builder
            .persistent(BuiltInRegistries.ITEM.holderByNameCodec())
            .networkSynchronized(ByteBufCodecs.holderRegistry(Registries.ITEM))
            .cacheEncoding()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<TagKey<Item>>> SOURCE_TAG = DATA_COMPONENTS.registerComponentType("source_tag", builder -> builder
            .persistent(TagKey.codec(Registries.ITEM))
            .networkSynchronized(ByteBufCodecs.fromCodec(TagKey.codec(Registries.ITEM)))
            .cacheEncoding()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> MERCURY_CATALYST_INVENTORY = DATA_COMPONENTS.registerComponentType("mercury_catalyst_inventory", builder -> builder
            .persistent(ItemContainerContents.CODEC)
            .networkSynchronized(ItemContainerContents.STREAM_CODEC)
            .cacheEncoding()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Map<Identifier, Integer>>> CRUCIBLE_YIELD_REMAINDERS = DATA_COMPONENTS.registerComponentType("crucible_yield_remainders", builder -> builder
            .persistent(Codec.unboundedMap(Identifier.CODEC, Codec.INT))
            .networkSynchronized(ByteBufCodecs.fromCodec(Codec.unboundedMap(Identifier.CODEC, Codec.INT)))
            .cacheEncoding()
    );


    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> FILTER_ITEMS = DATA_COMPONENTS.registerComponentType("filter_items", builder -> builder
            .persistent(ItemContainerContents.CODEC)
            .networkSynchronized(ItemContainerContents.STREAM_CODEC)
            .cacheEncoding()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> FILTER_IS_DENY_LIST = DATA_COMPONENTS.registerComponentType("filter_is_deny_list", builder -> builder
            .persistent(Codec.BOOL)
            .networkSynchronized(ByteBufCodecs.BOOL)
            .cacheEncoding()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> FILTER_RESPECTS_DATA_COMPONENTS = DATA_COMPONENTS.registerComponentType("filter_respects_data_components", builder -> builder
            .persistent(Codec.BOOL)
            .networkSynchronized(ByteBufCodecs.BOOL)
            .cacheEncoding()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<FilterMode>> FILTER_MODE = DATA_COMPONENTS.registerComponentType("filter_mode", builder -> builder
            .persistent(FilterMode.CODEC)
            .networkSynchronized(FilterMode.STREAM_CODEC)
            .cacheEncoding()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CustomData>> FILTER_ATTRIBUTES = DATA_COMPONENTS.registerComponentType("filter_attributes", builder -> builder
            .persistent(CustomData.CODEC)
            .networkSynchronized(CustomData.STREAM_CODEC)
            .cacheEncoding()
    );

    @Deprecated(forRemoval = true)
    // TODO remove in the next Minecraft version once old wand item stacks no longer exist.
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SELECTED_FREQUENCY = DATA_COMPONENTS.registerComponentType("selected_frequency", builder -> builder
            .persistent(Codec.INT)
            .networkSynchronized(ByteBufCodecs.INT)
            .cacheEncoding()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<UUID>> LOGISTICS_NEXUS_ID = DATA_COMPONENTS.registerComponentType("logistics_nexus_id", builder -> builder
            .persistent(UUIDUtil.CODEC)
            .networkSynchronized(UUIDUtil.STREAM_CODEC)
            .cacheEncoding()
    );

}
