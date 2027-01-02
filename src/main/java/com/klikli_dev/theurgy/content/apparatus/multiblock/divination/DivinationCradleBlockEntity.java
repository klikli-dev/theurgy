// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.divination;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusControllerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusMachineType;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationSignatureResolver;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.MercurySelectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SaltSelectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SulfurRegulatorBlockEntity;
import com.klikli_dev.theurgy.content.item.divinationrod.DivinationRodItem;
import com.klikli_dev.theurgy.content.principle.IncubationSignature;
import com.klikli_dev.theurgy.content.principle.MercuryTier;
import com.klikli_dev.theurgy.content.principle.SaltDomain;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import com.klikli_dev.theurgy.content.recipe.FindTarget;
import com.klikli_dev.theurgy.content.recipe.SignatureIncubationRecipe;
import com.klikli_dev.theurgy.content.storage.MonitoredItemStackHandler;
import com.klikli_dev.theurgy.content.storage.SettableItemStorage;
import com.klikli_dev.theurgy.recipe.TheurgyRecipeManager;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.DataComponentRegistry;
import com.klikli_dev.theurgy.registry.SoundRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Controller of the divination cradle multiblock apparatus. Holds one divination rod and attunes it to the find
 * target of the signature dialed at the salt, sulfur and mercury regulators, without consuming any materials.
 */
public class DivinationCradleBlockEntity extends ApparatusControllerBlockEntity implements GeoBlockEntity {

    public static final int RESONANCE_TICKS = 40;

    public static final int LAMP_SALT = 1;
    public static final int LAMP_SULFUR = 2;
    public static final int LAMP_MERCURY = 4;

    public static final ApparatusMachineType MACHINE_TYPE = ApparatusMachineType.builder(Theurgy.loc("divination_cradle"))
            .require(ApparatusRole.DIVINATION_CRADLE, 1)
            .require(ApparatusRole.SULFUR_REGULATOR, 1)
            .require(ApparatusRole.SALT_SELECTOR, 1)
            .require(ApparatusRole.MERCURY_SELECTOR, 1)
            .build();

    public enum State {
        NO_ROD,
        CONFIG_ERROR,
        UNKNOWN_SIGNATURE,
        NOTHING_TO_FIND,
        TIER_TOO_LOW,
        NOT_ALLOWED,
        ATTUNING,
        ATTUNED
    }

    public record Status(State state, Component message, @Nullable FindTarget target, boolean blocker) {
    }

    public record CachedProfile(
            IncubationSignatureResolver.Parts parts,
            @Nullable Component configError,
            @Nullable IncubationSignature signature,
            @Nullable RecipeHolder<SignatureIncubationRecipe> recipe
    ) {
    }

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final RawAnimation idleAnimation = RawAnimation.begin().thenLoop("animation.divination_cradle.idle");
    private final RawAnimation resonateAnimation = RawAnimation.begin().thenPlay("animation.divination_cradle.resonate");
    private boolean wasResonatingAnimation;

    public final MonitoredItemStackHandler rodInventory;
    public final SettableItemStorage rodCapability;

    private boolean loading;
    private int resonanceTicks;
    @Nullable
    private IncubationSignature resonanceSignature;
    @Nullable
    private FindTarget resonanceTarget;

    private int syncedLamps;
    private float syncedSaltKnobDegrees = 180.0F;
    private float syncedSulfurKnobDegrees = 180.0F;
    private float syncedMercuryKnobDegrees = 180.0F;

    @Nullable
    private CachedProfile profile;
    private boolean profileDirty = true;

    public DivinationCradleBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.DIVINATION_CRADLE.get(), pos, state);
        this.rodInventory = new MonitoredItemStackHandler(1) {
            @Override
            public boolean isValid(int index, ItemResource resource) {
                return isAttunableRod(resource.toStack(1));
            }

            @Override
            protected void onContentsChanged(int slot) {
                DivinationCradleBlockEntity.this.onRodContentsChanged();
            }
        };
        this.rodCapability = new SettableItemStorage() {
            @Override
            public int size() {
                return DivinationCradleBlockEntity.this.rodInventory.size();
            }

            @Override
            public ItemResource getResource(int index) {
                return DivinationCradleBlockEntity.this.rodInventory.getResource(index);
            }

            @Override
            public long getAmountAsLong(int index) {
                return DivinationCradleBlockEntity.this.rodInventory.getAmountAsLong(index);
            }

            @Override
            public long getCapacityAsLong(int index, ItemResource resource) {
                return DivinationCradleBlockEntity.this.rodInventory.getCapacityAsLong(index, resource);
            }

            @Override
            public boolean isValid(int index, ItemResource resource) {
                return DivinationCradleBlockEntity.this.rodInventory.isValid(index, resource);
            }

            @Override
            public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
                return DivinationCradleBlockEntity.this.rodInventory.insert(index, resource, amount, transaction);
            }

            @Override
            public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
                if (DivinationCradleBlockEntity.this.isResonating()) {
                    return 0;
                }
                return DivinationCradleBlockEntity.this.rodInventory.extract(index, resource, amount, transaction);
            }

            @Override
            public void set(int index, ItemResource resource, int amount) {
                DivinationCradleBlockEntity.this.rodInventory.set(index, resource, amount);
            }
        };
    }

    public static boolean isAttunableRod(ItemStack stack) {
        return stack.getItem() instanceof DivinationRodItem
                && stack.getOrDefault(DataComponentRegistry.DIVINATION_SETTINGS_ALLOW_ATTUNING, false);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.DIVINATION_CRADLE;
    }

    @Override
    public ApparatusMachineType getMachineType() {
        return MACHINE_TYPE;
    }

    public ItemStack getRod() {
        return ItemUtil.getStack(this.rodInventory, 0);
    }

    public boolean isResonating() {
        BlockState state = this.getBlockState();
        return state.hasProperty(DivinationCradleBlock.ACTIVE) && state.getValue(DivinationCradleBlock.ACTIVE);
    }

    public int getResonanceTicks() {
        return this.resonanceTicks;
    }

    public int getSyncedLamps() {
        return this.syncedLamps;
    }

    public boolean isSaltLampLit() {
        return (this.syncedLamps & LAMP_SALT) != 0;
    }

    public boolean isSulfurLampLit() {
        return (this.syncedLamps & LAMP_SULFUR) != 0;
    }

    public boolean isMercuryLampLit() {
        return (this.syncedLamps & LAMP_MERCURY) != 0;
    }

    public float getSaltKnobDegrees() {
        return this.syncedSaltKnobDegrees;
    }

    public float getSulfurKnobDegrees() {
        return this.syncedSulfurKnobDegrees;
    }

    public float getMercuryKnobDegrees() {
        return this.syncedMercuryKnobDegrees;
    }

    public void invalidateProfile() {
        this.profileDirty = true;
    }

    @Override
    protected void onMasterPartChanged() {
        super.onMasterPartChanged();
        this.invalidateProfile();
    }

    @Override
    public void rescan() {
        super.rescan();
        this.invalidateProfile();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<DivinationCradleBlockEntity>("controller", 4, this::handleAnimation));
    }

    private PlayState handleAnimation(AnimationTest<DivinationCradleBlockEntity> event) {
        AnimationController<DivinationCradleBlockEntity> controller = event.controller();
        boolean resonating = this.isResonating();
        if (resonating != this.wasResonatingAnimation || !controller.isAnimatingBones()) {
            controller.setAnimation(resonating ? this.resonateAnimation : this.idleAnimation);
            this.wasResonatingAnimation = resonating;
        }
        return PlayState.CONTINUE;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    private void onRodContentsChanged() {
        if (this.loading) {
            return;
        }
        if (this.level != null && !this.level.isClientSide() && this.resonanceTicks > 0) {
            this.cancelResonance();
        }
        this.syncToClient();
    }

    private void syncToClient() {
        this.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            BlockState state = this.getBlockState();
            this.level.sendBlockUpdated(this.getBlockPos(), state, state, Block.UPDATE_CLIENTS);
        }
    }

    public ItemStack insertRodFromPlayer(ItemStack stack) {
        if (stack.isEmpty() || !isAttunableRod(stack)) {
            return stack;
        }
        try (var tx = Transaction.openRoot()) {
            ItemStack remainder = ItemUtil.insertItemReturnRemaining(this.rodInventory, 0, stack, false, tx);
            if (remainder.getCount() != stack.getCount()) {
                tx.commit();
                return remainder;
            }
            return stack;
        }
    }

    public ItemStack extractRodForPlayer() {
        ItemStack stored = this.getRod();
        if (stored.isEmpty()) {
            return ItemStack.EMPTY;
        }
        try (var tx = Transaction.openRoot()) {
            int extracted = this.rodInventory.extract(0, ItemResource.of(stored), stored.getCount(), tx);
            if (extracted > 0) {
                tx.commit();
                return stored.copyWithCount(extracted);
            }
        }
        return ItemStack.EMPTY;
    }

    public void tickServer() {
        this.serverTick();

        ApparatusControllerBlockEntity master = this.getMaster();
        if (master == null || master != this) {
            this.cancelResonance();
            return;
        }
        if (this.level == null) {
            return;
        }

        ApparatusNetwork scan = this.getLastScan();
        if (scan == null || !scan.isComplete() || scan.hasMixedMachines() || !this.evaluate(scan).valid()) {
            this.cancelResonance();
            this.syncVisual(0, 180.0F, 180.0F, 180.0F);
            return;
        }

        CachedProfile prof = this.getCachedProfile(scan);
        if (prof == null) {
            return;
        }

        IncubationSignatureResolver.Parts parts = prof.parts;
        this.syncVisual(
                computeLamps(parts),
                computeSaltKnobDegrees(parts),
                computeSulfurKnobDegrees(parts),
                computeMercuryKnobDegrees(parts)
        );

        Status status = this.computeStatus(prof);
        boolean shouldResonate = false;

        if (status.state == State.ATTUNING && prof.signature != null && status.target != null) {
            IncubationSignature signature = prof.signature;
            FindTarget target = status.target;
            if (this.resonanceTicks > 0
                    && (!signature.equals(this.resonanceSignature) || !target.equals(this.resonanceTarget))) {
                this.cancelResonance();
            }
            if (this.resonanceTicks == 0) {
                this.resonanceSignature = signature;
                this.resonanceTarget = target;
            }
            this.resonanceTicks++;
            if (this.resonanceTicks >= RESONANCE_TICKS) {
                ItemStack rod = this.getRod();
                if (rod.getItem() instanceof DivinationRodItem rodItem) {
                    rodItem.attuneTo(rod, target);
                    this.resonanceTicks = 0;
                    this.resonanceSignature = null;
                    this.resonanceTarget = null;
                    this.rodInventory.set(0, ItemResource.of(rod), rod.getCount());
                } else {
                    this.cancelResonance();
                }
            } else {
                shouldResonate = true;
            }
        } else {
            this.cancelResonance();
        }

        boolean wasActive = this.isResonating();
        this.setResonanceActive(shouldResonate);
        if (shouldResonate && !wasActive && this.level != null) {
            this.level.playSound(null, this.worldPosition, SoundRegistry.DIVINATION_CRADLE_RESONATE.get(),
                    SoundSource.BLOCKS, 0.5F, 1.0F);
        }
    }

    private void cancelResonance() {
        this.resonanceTicks = 0;
        this.resonanceSignature = null;
        this.resonanceTarget = null;
        this.setResonanceActive(false);
    }

    private void setResonanceActive(boolean active) {
        if (this.level == null) {
            return;
        }
        BlockState state = this.getBlockState();
        if (state.hasProperty(DivinationCradleBlock.ACTIVE) && state.getValue(DivinationCradleBlock.ACTIVE) != active) {
            this.level.setBlock(this.worldPosition, state.setValue(DivinationCradleBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }

    private void syncVisual(int lamps, float saltDegrees, float sulfurDegrees, float mercuryDegrees) {
        if (this.syncedLamps == lamps
                && this.syncedSaltKnobDegrees == saltDegrees
                && this.syncedSulfurKnobDegrees == sulfurDegrees
                && this.syncedMercuryKnobDegrees == mercuryDegrees) {
            return;
        }
        this.syncedLamps = lamps;
        this.syncedSaltKnobDegrees = saltDegrees;
        this.syncedSulfurKnobDegrees = sulfurDegrees;
        this.syncedMercuryKnobDegrees = mercuryDegrees;
        this.syncToClient();
    }

    public @Nullable CachedProfile getCachedProfile(@Nullable ApparatusNetwork network) {
        if (network == null) {
            return null;
        }
        if (this.profileDirty || this.profile == null) {
            this.profile = this.buildProfile(network);
            this.profileDirty = false;
        }
        return this.profile;
    }

    private CachedProfile buildProfile(ApparatusNetwork network) {
        IncubationSignatureResolver.Parts parts = this.level != null
                ? IncubationSignatureResolver.collect(this.level, network)
                : new IncubationSignatureResolver.Parts(List.of(), List.of(), Map.of(), List.of(), List.of(), List.of());
        IncubationSignatureResolver.Resolution resolution = IncubationSignatureResolver.resolve(parts);
        IncubationSignature signature = resolution.signature();
        Component configError = resolution.configError();
        RecipeHolder<SignatureIncubationRecipe> recipe = null;
        if (configError == null && signature != null && this.level != null) {
            recipe = TheurgyRecipeManager.get().getSignatureIncubationRecipe(signature, this.level).orElse(null);
        }
        return new CachedProfile(parts, configError, signature, recipe);
    }

    public Status getStatus(@Nullable ApparatusNetwork network) {
        CachedProfile prof = this.getCachedProfile(network);
        if (prof == null) {
            return new Status(State.NO_ROD, Component.translatable("theurgy.apparatus.divination_cradle.status.no_rod"),
                    null, true);
        }
        return this.computeStatus(prof);
    }

    public Status computeStatus(CachedProfile prof) {
        ItemStack rod = this.getRod();
        if (rod.isEmpty()) {
            return new Status(State.NO_ROD,
                    Component.translatable("theurgy.apparatus.divination_cradle.status.no_rod"), null, true);
        }
        if (prof.configError != null) {
            return new Status(State.CONFIG_ERROR, prof.configError, null, true);
        }
        if (prof.recipe == null) {
            return new Status(State.UNKNOWN_SIGNATURE,
                    Component.translatable("theurgy.apparatus.divination_cradle.status.unknown_signature"), null, true);
        }
        Optional<FindTarget> targetOptional = prof.recipe.value().findTarget();
        if (targetOptional.isEmpty()) {
            return new Status(State.NOTHING_TO_FIND,
                    Component.translatable("theurgy.apparatus.divination_cradle.status.nothing_to_find"), null, true);
        }
        FindTarget target = targetOptional.get();
        Component targetName = target.displayName();

        if (!(rod.getItem() instanceof DivinationRodItem rodItem)
                || !rod.getOrDefault(DataComponentRegistry.DIVINATION_SETTINGS_ALLOW_ATTUNING, false)) {
            return new Status(State.NOT_ALLOWED,
                    Component.translatable(TheurgyConstants.I18n.Message.DIVINATION_ROD_ATTUNING_NOT_ALLOWED),
                    target, true);
        }

        DivinationRodItem.AttunementCheck check = rodItem.checkTargetAttunement(rod, target);
        if (check.result() == DivinationRodItem.AttunementResult.TIER_TOO_LOW) {
            return new Status(State.TIER_TOO_LOW,
                    Component.translatable("theurgy.apparatus.divination_cradle.status.tier_too_low", targetName),
                    target, true);
        }
        if (!check.allowed()) {
            return new Status(State.NOT_ALLOWED,
                    Component.translatable("theurgy.apparatus.divination_cradle.status.not_allowed", targetName),
                    target, true);
        }

        if (target.matchesRod(rod)) {
            return new Status(State.ATTUNED,
                    Component.translatable("theurgy.apparatus.divination_cradle.status.attuned", targetName),
                    target, false);
        }

        int percent = Mth.clamp(this.resonanceTicks * 100 / RESONANCE_TICKS, 0, 100);
        return new Status(State.ATTUNING,
                Component.translatable("theurgy.apparatus.divination_cradle.status.attuning", targetName, percent),
                target, false);
    }

    @Override
    protected List<Component> describeRuntime(ApparatusNetwork network) {
        Status status = this.getStatus(network);
        Component line = status.message().copy().withStyle(status.blocker() ? ChatFormatting.YELLOW : ChatFormatting.AQUA);
        return List.of(line);
    }

    @Override
    public Optional<Component> getHudBlocker(ApparatusNetwork network, BlockPos lookedAtPos) {
        Status status = this.getStatus(network);
        return status.blocker() ? Optional.of(status.message()) : Optional.empty();
    }

    @Override
    public float getOverallCraftingProgress(ApparatusNetwork network) {
        if (!this.isResonating() || this.resonanceTicks <= 0) {
            return -1.0F;
        }
        return Mth.clamp((float) this.resonanceTicks / RESONANCE_TICKS, 0.0F, 1.0F);
    }

    private static int computeLamps(IncubationSignatureResolver.Parts parts) {
        int lamps = 0;

        if (parts.saltSelectors().size() == 1) {
            SaltDomain domain = parts.saltSelectors().getFirst().getPrinciple();
            if (domain != null) {
                lamps |= LAMP_SALT;
            }
        }

        if (parts.mercurySelectors().size() == 1) {
            MercuryTier tier = parts.mercurySelectors().getFirst().getPrinciple();
            if (tier != null) {
                lamps |= LAMP_MERCURY;
            }
        }

        List<SulfurRegulatorBlockEntity> sulfurRegulators = parts.sulfurRegulators();
        if (!sulfurRegulators.isEmpty() && sulfurRegulators.size() <= IncubationConstants.MAX_REGULATORS) {
            EnumSet<SulfurAspect> seen = EnumSet.noneOf(SulfurAspect.class);
            boolean sulfurReady = true;
            for (SulfurRegulatorBlockEntity regulator : sulfurRegulators) {
                SulfurAspect aspect = regulator.getAspect();
                if (aspect == null || !seen.add(aspect)) {
                    sulfurReady = false;
                    break;
                }
            }
            if (sulfurReady) {
                lamps |= LAMP_SULFUR;
            }
        }

        return lamps;
    }

    private static float computeSaltKnobDegrees(IncubationSignatureResolver.Parts parts) {
        if (parts.saltSelectors().size() == 1) {
            SaltSelectorBlockEntity regulator = parts.saltSelectors().getFirst();
            SaltDomain domain = regulator.getPrinciple();
            if (domain != null) {
                return -150.0F + domain.ordinal() * 60.0F;
            }
        }
        return 180.0F;
    }

    private static float computeMercuryKnobDegrees(IncubationSignatureResolver.Parts parts) {
        if (parts.mercurySelectors().size() == 1) {
            MercurySelectorBlockEntity regulator = parts.mercurySelectors().getFirst();
            MercuryTier tier = regulator.getPrinciple();
            if (tier != null) {
                return -90.0F + tier.ordinal() * 90.0F;
            }
        }
        return 180.0F;
    }

    private static float computeSulfurKnobDegrees(IncubationSignatureResolver.Parts parts) {
        List<SulfurRegulatorBlockEntity> regulators = parts.sulfurRegulators();
        if (regulators.isEmpty() || regulators.size() > IncubationConstants.MAX_REGULATORS) {
            return 180.0F;
        }
        int totalParts = 0;
        for (SulfurRegulatorBlockEntity regulator : regulators) {
            totalParts += regulator.getDial();
        }
        int positions = IncubationConstants.MAX_REGULATORS * IncubationConstants.MAX_DIAL;
        int dial = Mth.clamp(totalParts, 1, positions);
        return SulfurRegulatorBlockEntity.dialAngleDegrees(dial, positions);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level != null) {
            ItemStack rod = this.getRod();
            if (!rod.isEmpty()) {
                Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), rod);
            }
        }
        this.resonanceTicks = 0;
        this.resonanceSignature = null;
        this.resonanceTarget = null;
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        ValueOutput rodOut = output.child("rod");
        this.rodInventory.serialize(rodOut);
        if (rodOut.isEmpty()) {
            output.discard("rod");
        }
        output.putInt("resonanceTicks", this.resonanceTicks);
        if (this.resonanceSignature != null) {
            output.store("resonanceSignature", IncubationSignature.CODEC, this.resonanceSignature);
        } else {
            output.discard("resonanceSignature");
        }
        if (this.resonanceTarget != null) {
            output.store("resonanceTarget", FindTarget.CODEC, this.resonanceTarget);
        } else {
            output.discard("resonanceTarget");
        }
        output.putInt("syncedLamps", this.syncedLamps);
        output.putFloat("syncedSaltKnob", this.syncedSaltKnobDegrees);
        output.putFloat("syncedSulfurKnob", this.syncedSulfurKnobDegrees);
        output.putFloat("syncedMercuryKnob", this.syncedMercuryKnobDegrees);
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        this.loading = true;
        try {
            input.child("rod").ifPresentOrElse(this.rodInventory::deserialize,
                    () -> this.rodInventory.set(0, ItemResource.EMPTY, 0));
            this.resonanceTicks = input.getIntOr("resonanceTicks", 0);
            this.resonanceSignature = input.read("resonanceSignature", IncubationSignature.CODEC).orElse(null);
            this.resonanceTarget = input.read("resonanceTarget", FindTarget.CODEC).orElse(null);
            this.syncedLamps = input.getIntOr("syncedLamps", 0);
            this.syncedSaltKnobDegrees = input.getFloatOr("syncedSaltKnob", 180.0F);
            this.syncedSulfurKnobDegrees = input.getFloatOr("syncedSulfurKnob", 180.0F);
            this.syncedMercuryKnobDegrees = input.getFloatOr("syncedMercuryKnob", 180.0F);
        } finally {
            this.loading = false;
        }
        this.profileDirty = true;
    }
}
