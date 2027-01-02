// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.recipe;

import com.klikli_dev.theurgy.registry.DataComponentRegistry;
import com.klikli_dev.theurgy.util.TagUtil;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.Optional;

/**
 * Optional block or block tag a signature incubation recipe result can be found as.
 * <p>
 * A target names exactly one of a block or a block tag. The divination cradle attunes a rod to it without consuming
 * anything; the incubation apparatus itself ignores it.
 */
public record FindTarget(Optional<Holder<Block>> block, Optional<TagKey<Block>> tag) {

    public static final Codec<FindTarget> CODEC = RecordCodecBuilder.<FindTarget>create(instance -> instance.group(
            BuiltInRegistries.BLOCK.holderByNameCodec().optionalFieldOf("block").forGetter(FindTarget::block),
            TagKey.codec(Registries.BLOCK).optionalFieldOf("tag").forGetter(FindTarget::tag)
    ).apply(instance, FindTarget::new)).validate(FindTarget::validate);

    public static final StreamCodec<RegistryFriendlyByteBuf, FindTarget> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(ByteBufCodecs.holderRegistry(Registries.BLOCK)),
            FindTarget::block,
            ByteBufCodecs.optional(TagKey.streamCodec(Registries.BLOCK)),
            FindTarget::tag,
            FindTarget::new
    );

    public static FindTarget ofBlock(Block block) {
        return new FindTarget(Optional.of(BuiltInRegistries.BLOCK.wrapAsHolder(block)), Optional.empty());
    }

    public static FindTarget ofBlock(Holder<Block> block) {
        return new FindTarget(Optional.of(block), Optional.empty());
    }

    public static FindTarget ofTag(TagKey<Block> tag) {
        return new FindTarget(Optional.empty(), Optional.of(tag));
    }

    private static DataResult<FindTarget> validate(FindTarget target) {
        if (target.block.isPresent() == target.tag.isPresent()) {
            return DataResult.error(() -> "Find target must specify exactly one of 'block' or 'tag'");
        }
        return DataResult.success(target);
    }

    public boolean isTag() {
        return this.tag.isPresent();
    }

    /**
     * Display name of the target: the block's item name, or for a tag the first block in the tag, falling back to the
     * tag id.
     */
    public Component displayName() {
        if (this.block.isPresent()) {
            return new ItemStack(this.block.get().value()).getHoverName();
        }
        TagKey<Block> tag = this.tag.orElseThrow();
        Block block = TagUtil.getBlockForTag(tag);
        if (block != null) {
            return new ItemStack(block).getHoverName();
        }
        return Component.literal("#" + tag.location());
    }

    /**
     * @return true if the rod already carries exactly this target
     */
    public boolean matchesRod(ItemStack rod) {
        if (this.block.isPresent()) {
            return rod.has(DataComponentRegistry.DIVINATION_LINKED_BLOCK)
                    && rod.get(DataComponentRegistry.DIVINATION_LINKED_BLOCK).value() == this.block.get().value();
        }
        return rod.has(DataComponentRegistry.DIVINATION_LINKED_TAG)
                && rod.get(DataComponentRegistry.DIVINATION_LINKED_TAG).equals(this.tag.orElseThrow());
    }
}
