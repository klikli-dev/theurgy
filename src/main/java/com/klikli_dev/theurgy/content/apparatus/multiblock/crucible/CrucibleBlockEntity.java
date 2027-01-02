// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.crucible;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusControllerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusMachineType;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.MercuryTierHeating;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.AbstractHeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.MercurialHeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.MercuryVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.PrincipleStorageBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SaltVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionWork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.content.principle.MercuryTier;
import com.klikli_dev.theurgy.content.recipe.CrucibleRecipe;
import com.klikli_dev.theurgy.content.recipe.input.CrucibleRecipeInput;
import com.klikli_dev.theurgy.content.storage.CombinedItemStorage;
import com.klikli_dev.theurgy.content.storage.MonitoredItemStackHandler;
import com.klikli_dev.theurgy.content.storage.PreventExtractWrapper;
import com.klikli_dev.theurgy.content.storage.PreventInsertWrapper;
import com.klikli_dev.theurgy.recipe.TheurgyRecipeManager;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.DataComponentRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Early-tier Crucible block entity and controller. Runs slowly over any heat source (fire, lit campfire, lava, or a
 * Heater) at the same speed. Heat level sets the ore yield: fire/campfire 125%, lava 140%, Heater CRUDE 150%, REFINED
 * 175%, SUBLIMATED 200%; ground ore from a Grinder adds +50%, and smelting aids from connected Salt and Mercury Vessels
 * add +25% each on ground ore, capped at 250%. Only the lowest heat seen during working ticks counts for a job, and
 * ticks without progress do not count. Alloys (non-grindable recipes) keep their fixed yield whatever the heat. Exact
 * fractional yields are tracked per result item via integer-percent remainders, which survive breaking and placing.
 */
public class CrucibleBlockEntity extends ApparatusControllerBlockEntity implements GeoBlockEntity {

    public static final ApparatusMachineType MACHINE_TYPE = ApparatusMachineType.builder(Theurgy.loc("crucible"))
            .require(ApparatusRole.CRUCIBLE, 1)
            .optional(ApparatusRole.GRINDER)
            .optional(ApparatusRole.HEATER)
            .optional(ApparatusRole.BELLOWS)
            .optional(ApparatusRole.FLUX_COIL)
            .optional(ApparatusRole.SALT_VESSEL)
            .optional(ApparatusRole.MERCURY_VESSEL)
            .build();

    public enum HeatStatus {
        HEATED_PASSIVE,
        HEATED_HEATER,
        HEATER_NO_FUEL,
        NO_HEAT;

        public boolean isHeated() {
            return this == HEATED_PASSIVE || this == HEATED_HEATER;
        }
    }

    public enum GrindWaitReason {
        NONE,
        NO_POWER,
        BUSY
    }

    public final InputInventory input;
    public final PreventExtractWrapper inputInsertOnly;
    /** Internal slot holding raw ore already ground by a Grinder, waiting for the refining job to start. */
    public final GroundInputInventory groundInput;
    public final OutputInventory output;
    public final PreventInsertWrapper outputExtractOnly;
    /** Capability view for horizontal sides: ore input insertion and output extraction only. */
    public final CombinedItemStorage sideCombined;

    /** Exact accumulated yield remainder per result item ID in integer percent [0..99]. */
    private final Map<Identifier, Integer> yieldRemainders = new HashMap<>();

    private @Nullable ItemStack activeResult = null;
    private List<ItemStack> activeConsumed = List.of();
    /** Fixed promised yield for legacy jobs loaded from old saves. */
    private int activeYieldPercent = 0;
    /** Recipe reference yield for a new job (unground or ground CRUDE reference). */
    private int activeBaseYieldPercent = 0;
    private boolean activeGrindable = false;
    private int activeAidMask = 0;
    private @Nullable CrucibleHeatLevel activeLowestHeat = null;
    private boolean activeLegacyYield = false;
    private int activeTotalTime = 0;
    private boolean activeFromGround = false;
    private double progress = 0;
    private boolean outputBlocked = false;
    /** True once direct input in {@link #waitingGrindSlot} was committed to the Grinder path. */
    private boolean waitingForGrind = false;
    private int waitingGrindSlot = -1;
    /** Aids found in the removed Crucible aid slots of an old save; dropped once when the Crucible loads/tick. */
    private final List<ItemStack> pendingLegacyAids = new ArrayList<>();

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.StateDriver<CrucibleBlockEntity> animationDriver =
            new ApparatusAnimationHelper.StateDriver<>("crucible", true);

    public CrucibleBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.CRUCIBLE.get(), pos, state);
        this.input = new InputInventory();
        this.inputInsertOnly = new PreventExtractWrapper(this.input);
        this.groundInput = new GroundInputInventory();
        this.output = new OutputInventory();
        this.outputExtractOnly = new PreventInsertWrapper(this.output);
        this.sideCombined = new CombinedItemStorage(this.inputInsertOnly, this.outputExtractOnly);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<CrucibleBlockEntity>("controller", 8,
                event -> this.animationDriver.handle(event, this.getBlockState().getValue(CrucibleBlock.ACTIVE))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.CRUCIBLE;
    }

    @Override
    public ApparatusMachineType getMachineType() {
        return MACHINE_TYPE;
    }

    public @Nullable CrucibleBlockEntity getMasterCrucible() {
        return this.getMaster() instanceof CrucibleBlockEntity crucible ? crucible : null;
    }

    /**
     * @return all crucibles of the network, sorted by position
     */
    private List<CrucibleBlockEntity> crucibles(ApparatusNetwork scan) {
        List<CrucibleBlockEntity> result = new ArrayList<>();
        if (this.level == null) {
            return result;
        }
        List<BlockPos> positions = new ArrayList<>(scan.getControllers().getOrDefault(MACHINE_TYPE.id(), List.of()));
        positions.sort(Comparator.naturalOrder());
        for (BlockPos pos : positions) {
            if (this.level.hasChunkAt(pos) && this.level.getBlockEntity(pos) instanceof CrucibleBlockEntity crucible) {
                result.add(crucible);
            }
        }
        return result;
    }

    private boolean isValidStructure(@Nullable ApparatusNetwork scan) {
        if (scan == null || this.level == null || !scan.isComplete() || scan.hasMixedMachines()) {
            return false;
        }
        for (var required : MACHINE_TYPE.requiredRoles().entrySet()) {
            if (scan.getPartsWithRole(required.getKey()).size() < required.getValue()) {
                return false;
            }
        }
        return true;
    }

    /**
     * @return the Crucibles in the network that currently have direct input committed to grinding, sorted by position.
     * These are the Crucibles the Grinder works for, and their count scales the Grinder's demand and throughput.
     */
    public static List<CrucibleBlockEntity> pendingGrindCrucibles(ApparatusNetwork scan, Level level) {
        List<CrucibleBlockEntity> result = new ArrayList<>();
        List<BlockPos> positions = new ArrayList<>(scan.getControllers().getOrDefault(MACHINE_TYPE.id(), List.of()));
        positions.sort(Comparator.naturalOrder());
        for (BlockPos pos : positions) {
            if (level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof CrucibleBlockEntity crucible
                    && crucible.isWaitingForGrind() && crucible.canAcceptMorePendingGround()) {
                result.add(crucible);
            }
        }
        return result;
    }

    public boolean isWaitingForGrind() {
        if (!this.waitingForGrind || this.level == null || this.waitingGrindSlot < 0
                || this.waitingGrindSlot >= this.input.size()) {
            return false;
        }
        ItemStack stack = ItemUtil.getStack(this.input, this.waitingGrindSlot);
        if (stack.isEmpty()) {
            return false;
        }
        Optional<RecipeHolder<CrucibleRecipe>> recipe = findGroundRecipe(this.level, stack);
        return recipe.isPresent()
                && stack.getCount() >= recipe.get().value().getSizedIngredients().getFirst().count();
    }

    public Optional<RecipeHolder<CrucibleRecipe>> pendingGrindRecipe() {
        if (!this.isWaitingForGrind()) {
            return Optional.empty();
        }
        return findGroundRecipe(this.level, ItemUtil.getStack(this.input, this.waitingGrindSlot));
    }

    public GrindWaitReason getGrindWaitReason() {
        if (!this.isWaitingForGrind()) {
            return GrindWaitReason.NONE;
        }
        if (this.level == null) {
            return GrindWaitReason.NO_POWER;
        }
        if (!this.canAcceptMorePendingGround()) {
            return GrindWaitReason.BUSY;
        }
        ApparatusNetwork scan = this.getLastScan();
        if (scan == null || !scan.isComplete()) {
            return GrindWaitReason.NO_POWER;
        }
        GrinderBlockEntity worker = GrinderBlockEntity.firstWithWork(scan, this.level);
        return worker != null && worker.getMotionRatio() > 1e-9 ? GrindWaitReason.BUSY : GrindWaitReason.NO_POWER;
    }

    private String grindWaitStatusKey() {
        String prefix = "theurgy.apparatus.crucible.status.waiting_grind";
        return switch (this.getGrindWaitReason()) {
            case NO_POWER -> prefix + "_no_power";
            case BUSY -> prefix + "_busy";
            default -> prefix;
        };
    }

    private String grindWaitHudKey() {
        String prefix = "theurgy.apparatus.hud.crucible.waiting_grind";
        return switch (this.getGrindWaitReason()) {
            case NO_POWER -> prefix + "_no_power";
            case BUSY -> prefix + "_busy";
            default -> prefix;
        };
    }

    private boolean canAcceptMorePendingGround() {
        if (this.level == null || !this.waitingForGrind || this.waitingGrindSlot < 0
                || this.waitingGrindSlot >= this.input.size()) {
            return false;
        }
        ItemStack stack = ItemUtil.getStack(this.input, this.waitingGrindSlot);
        if (stack.isEmpty()) {
            return false;
        }
        Optional<RecipeHolder<CrucibleRecipe>> recipe = findGroundRecipe(this.level, stack);
        if (recipe.isEmpty()) {
            return false;
        }
        int needed = recipe.get().value().getSizedIngredients().getFirst().count();
        return stack.getCount() >= needed && this.acceptsIntoGroundInput(stack.copyWithCount(needed));
    }

    /**
     * Completes one grinding batch for this Crucible: consumes the ground batch from its input slot and moves it to the
     * ground buffer. The raw item stays on this Crucible's own path, so it cannot be lost or duplicated.
     */
    public boolean completeGrinding(RecipeHolder<CrucibleRecipe> holder) {
        if (this.level == null || !this.waitingForGrind || this.waitingGrindSlot < 0
                || this.waitingGrindSlot >= this.input.size()) {
            return false;
        }
        ItemStack stack = ItemUtil.getStack(this.input, this.waitingGrindSlot);
        CrucibleRecipe recipe = holder.value();
        if (stack.isEmpty() || !recipe.matchesSingleGround(stack)) {
            this.clearPendingGrind();
            return false;
        }
        int needed = recipe.getSizedIngredients().getFirst().count();
        if (stack.getCount() < needed) {
            this.clearPendingGrind();
            return false;
        }
        ItemStack grounded = stack.copyWithCount(needed);
        if (!this.acceptsIntoGroundInput(grounded)) {
            return false;
        }
        this.shrinkSlot(this.input, this.waitingGrindSlot, needed);
        this.insertGroundInput(grounded);
        if (!this.isWaitingForGrind()) {
            this.waitingForGrind = false;
            this.waitingGrindSlot = -1;
        }
        this.setChanged();
        this.sendBlockUpdated();
        return true;
    }

    private void validatePendingGrind(@Nullable ApparatusNetwork scan) {
        if (!this.waitingForGrind) {
            return;
        }
        if (this.level == null || !this.isWaitingForGrind()) {
            this.clearPendingGrind();
            return;
        }
        // An incomplete scan (e.g. NOT_LOADED) is not evidence that the Grinder is gone: keep waiting for it.
        if (scan == null || !scan.isComplete()) {
            return;
        }
        if (!this.hasConnectedGrinder(scan)) {
            this.clearPendingGrind();
        }
    }

    private void clearPendingGrind() {
        if (!this.waitingForGrind && this.waitingGrindSlot < 0) {
            return;
        }
        this.waitingForGrind = false;
        this.waitingGrindSlot = -1;
        this.setChanged();
        this.sendBlockUpdated();
    }

    private boolean acceptsIntoGroundInput(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        ItemStack existing = ItemUtil.getStack(this.groundInput, 0);
        if (existing.isEmpty()) {
            return stack.getCount() <= stack.getMaxStackSize();
        }
        return ItemStack.isSameItemSameComponents(existing, stack)
                && existing.getCount() + stack.getCount() <= existing.getMaxStackSize();
    }

    private void insertGroundInput(ItemStack stack) {
        ItemStack existing = ItemUtil.getStack(this.groundInput, 0);
        if (existing.isEmpty()) {
            this.groundInput.set(0, ItemResource.of(stack), stack.getCount());
        } else {
            this.groundInput.set(0, ItemResource.of(existing), existing.getCount() + stack.getCount());
        }
    }

    public static boolean acceptsAnyInput(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.CRUCIBLE.get(), level).stream()
                .anyMatch(holder -> holder.value().acceptsIngredient(stack));
    }

    public boolean acceptsAnyInput(ItemStack stack) {
        return this.level != null && acceptsAnyInput(this.level, stack);
    }

    public static Optional<RecipeHolder<CrucibleRecipe>> findGroundRecipe(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        return TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.CRUCIBLE.get(), level).stream()
                .filter(holder -> holder.value().matchesSingleGround(stack))
                .findFirst();
    }

    /**
     * Finds a matching crucible recipe for the given input, preferring two-ingredient recipes (such as alloying) over
     * single-ingredient recipes so copper + zinc always match brass when both are present.
     */
    public static Optional<RecipeHolder<CrucibleRecipe>> findRecipe(Level level, CrucibleRecipeInput input) {
        Collection<RecipeHolder<CrucibleRecipe>> recipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.CRUCIBLE.get(), level);
        Optional<RecipeHolder<CrucibleRecipe>> singleMatch = Optional.empty();
        for (RecipeHolder<CrucibleRecipe> holder : recipes) {
            CrucibleRecipe recipe = holder.value();
            if (!recipe.matches(input, level)) {
                continue;
            }
            if (recipe.getSizedIngredients().size() == 2) {
                return Optional.of(holder);
            }
            if (singleMatch.isEmpty()) {
                singleMatch = Optional.of(holder);
            }
        }
        return singleMatch;
    }

    public HeatStatus getHeatStatus() {
        if (this.level == null) {
            return HeatStatus.NO_HEAT;
        }
        BlockPos belowPos = this.worldPosition.below();
        if (this.level.getBlockEntity(belowPos) instanceof AbstractHeaterBlockEntity heater) {
            return heater.hasHeatSource() ? HeatStatus.HEATED_HEATER : HeatStatus.HEATER_NO_FUEL;
        }
        if (passiveHeatLevel(this.level.getBlockState(belowPos)) != null) {
            return HeatStatus.HEATED_PASSIVE;
        }
        return HeatStatus.NO_HEAT;
    }

    private static @Nullable CrucibleHeatLevel passiveHeatLevel(BlockState below) {
        if (below.is(Blocks.FIRE) || below.is(Blocks.SOUL_FIRE)) {
            return CrucibleHeatLevel.FIRE;
        }
        if (below.getBlock() instanceof CampfireBlock && below.getValue(CampfireBlock.LIT)) {
            return CrucibleHeatLevel.FIRE;
        }
        if (below.getFluidState().is(FluidTags.LAVA) || below.is(Blocks.LAVA_CAULDRON)) {
            return CrucibleHeatLevel.LAVA;
        }
        return null;
    }

    /**
     * @return the best heat level currently available at this Crucible, or null if it has no heat source
     */
    public @Nullable CrucibleHeatLevel getAvailableHeatLevel() {
        if (this.level == null) {
            return null;
        }
        BlockPos belowPos = this.worldPosition.below();
        if (this.level.getBlockEntity(belowPos) instanceof AbstractHeaterBlockEntity heater) {
            return this.heaterHeatLevel(heater);
        }
        return passiveHeatLevel(this.level.getBlockState(belowPos));
    }

    private @Nullable CrucibleHeatLevel heaterHeatLevel(AbstractHeaterBlockEntity heater) {
        if (!heater.hasHeatSource()) {
            return null;
        }
        if (heater instanceof MercurialHeaterBlockEntity) {
            if (this.level != null && MercuryTierHeating.findFluxCoilWithFlux(this.level, this.worldPosition,
                    IncubationConstants.FLUX_COIL_CONSUMPTION_PER_TICK) != null) {
                return CrucibleHeatLevel.SUBLIMATED;
            }
            return CrucibleHeatLevel.REFINED;
        }
        return MercuryTierHeating.providesRefinedHeat(heater) ? CrucibleHeatLevel.REFINED : CrucibleHeatLevel.CRUDE;
    }

    /**
     * Consumes one working tick of heat (and flux where applicable) and returns the heat level that produced it, or
     * null if the Crucible cannot progress this tick. All heat sources progress at the same speed; bellows only make
     * fuel burn faster through {@link MercuryTierHeating}.
     */
    private @Nullable CrucibleHeatLevel consumeWorkingHeatTick() {
        if (this.level == null) {
            return null;
        }
        BlockPos belowPos = this.worldPosition.below();
        if (this.level.getBlockEntity(belowPos) instanceof AbstractHeaterBlockEntity heater) {
            CrucibleHeatLevel best = this.heaterHeatLevel(heater);
            if (best == null) {
                return null;
            }
            MercuryTier requested = switch (best) {
                case CRUDE -> MercuryTier.CRUDE;
                case REFINED -> MercuryTier.REFINED;
                case SUBLIMATED -> this.jobBenefitsFromSublimated() ? MercuryTier.SUBLIMATED : MercuryTier.REFINED;
                default -> MercuryTier.CRUDE;
            };
            if (!MercuryTierHeating.tryProvideTierHeat(this.level, this.worldPosition, heater, requested)) {
                return null;
            }
            if (best == CrucibleHeatLevel.SUBLIMATED && requested == MercuryTier.REFINED) {
                return CrucibleHeatLevel.REFINED;
            }
            return best;
        }
        return passiveHeatLevel(this.level.getBlockState(belowPos));
    }

    private static int computeYieldPercent(int baseYieldPercent, boolean grindable, int aidMask,
                                           @Nullable CrucibleHeatLevel heatLevel) {
        if (!grindable) {
            return CrucibleConstants.clampYieldPercent(baseYieldPercent);
        }
        int yield = baseYieldPercent;
        if (heatLevel != null) {
            yield += heatLevel.yieldOffsetPercent();
        }
        int aidBonus = 0;
        for (SmeltingAid aid : SmeltingAid.values()) {
            if ((aidMask & aid.mask()) != 0) {
                aidBonus += aid.yieldBonusPercent();
            }
        }
        return CrucibleConstants.clampYieldPercent(yield + aidBonus);
    }

    private static boolean aidWouldRaiseYield(int baseYieldPercent, int currentMask, CrucibleHeatLevel heatLevel,
                                              SmeltingAid aid) {
        int before = computeYieldPercent(baseYieldPercent, true, currentMask, heatLevel);
        int after = computeYieldPercent(baseYieldPercent, true, currentMask | aid.mask(), heatLevel);
        return after > before;
    }

    private boolean jobBenefitsFromSublimated() {
        if (this.activeResult == null || this.activeLegacyYield || !this.activeGrindable || this.activeLowestHeat == null) {
            return false;
        }
        int withSublimated = computeYieldPercent(this.activeBaseYieldPercent, true, this.activeAidMask,
                CrucibleHeatLevel.lower(this.activeLowestHeat, CrucibleHeatLevel.SUBLIMATED));
        int withRefined = computeYieldPercent(this.activeBaseYieldPercent, true, this.activeAidMask,
                CrucibleHeatLevel.lower(this.activeLowestHeat, CrucibleHeatLevel.REFINED));
        return withSublimated > withRefined;
    }

    private void recordWorkingHeat(CrucibleHeatLevel heatLevel) {
        if (this.activeResult == null || this.activeLegacyYield) {
            return;
        }
        if (this.activeLowestHeat == null || heatLevel.ordinal() < this.activeLowestHeat.ordinal()) {
            this.activeLowestHeat = heatLevel;
            this.setChanged();
        }
    }

    @Override
    public boolean isApparatusOperating(ApparatusNetwork network) {
        CrucibleBlockEntity master = this.getMasterCrucible();
        if (master == null) {
            master = this;
        }
        if (master.level == null || !master.isValidStructure(network)) {
            return false;
        }
        for (CrucibleBlockEntity crucible : master.crucibles(network)) {
            if (crucible.hasActiveJob() || crucible.isWaitingForGrind()) {
                return true;
            }
        }
        return GrinderBlockEntity.firstWithWork(network, master.level) != null;
    }

    public void tickServer() {
        if (this.level == null || this.level.isClientSide()) {
            return;
        }
        this.dropLegacyAidsIfNeeded();
        this.serverTick();

        CrucibleBlockEntity master = this.getMasterCrucible();
        if (master == null) {
            this.setActive(false);
            this.deactivateFluxCoils();
            return;
        }
        ApparatusNetwork scan = this.getLastScan();
        if (!this.isValidStructure(scan)) {
            this.setActive(false);
            this.deactivateFluxCoils();
            return;
        }
        this.validatePendingGrind(scan);

        if (master == this) {
            this.driveGrinders(scan);
        }

        if (this.activeResult == null) {
            if (!this.tryStartJob(scan)) {
                this.setActive(false);
                if (this.activeResult == null) {
                    this.deactivateFluxCoils();
                }
                return;
            }
        }

        if (this.activeResult == null) {
            this.setActive(false);
            this.deactivateFluxCoils();
            return;
        }

        if (this.progress >= this.activeTotalTime) {
            if (!this.tryFinishJob()) {
                this.outputBlocked = true;
                this.setActive(false);
                return;
            }
            this.outputBlocked = false;
            this.setActive(false);
            this.deactivateFluxCoils();
            return;
        }

        CrucibleHeatLevel workingHeat = this.consumeWorkingHeatTick();
        if (workingHeat != null) {
            this.recordWorkingHeat(workingHeat);
            this.progress += 1.0;
            this.outputBlocked = false;
            this.setActive(true);
            this.setChanged();
            if (this.progress >= this.activeTotalTime) {
                if (this.tryFinishJob()) {
                    this.outputBlocked = false;
                } else {
                    this.outputBlocked = true;
                    this.setActive(false);
                }
                this.setActive(false);
                this.deactivateFluxCoils();
            }
        } else {
            this.setActive(false);
            this.deactivateFluxCoils();
        }
    }

    private void deactivateFluxCoils() {
        if (this.level != null && !this.level.isClientSide()) {
            MercuryTierHeating.setFluxCoilsActive(this.level, this.worldPosition, false);
        }
    }

    /**
     * Drives the connected grinders through the shared motion system. Grinder demand and throughput scale with the
     * number of Crucibles that have grind work for it; each pending Crucible gets its own ground buffer.
     */
    private void driveGrinders(ApparatusNetwork scan) {
        if (this.level == null) {
            return;
        }
        List<GrinderBlockEntity> grinders = MotionWork.partsOf(this.level, scan, ApparatusRole.GRINDER, GrinderBlockEntity.class);
        if (grinders.isEmpty()) {
            return;
        }
        GrinderBlockEntity first = GrinderBlockEntity.firstWithWork(scan, this.level);
        if (first == null) {
            return;
        }
        double speed = MotionWork.speed(this.level, grinders, GrinderBlockEntity::hasWork);
        if (speed <= 0) {
            return;
        }
        if (!pendingGrindCrucibles(scan, this.level).isEmpty()) {
            first.serveCrucibles(scan, speed);
        }
        if (first.hasOwnWork()) {
            first.grind(speed);
        }
    }

    private boolean tryStartJob(ApparatusNetwork scan) {
        CrucibleHeatLevel availableHeat = this.getAvailableHeatLevel();
        if (this.level == null || availableHeat == null) {
            this.outputBlocked = false;
            return false;
        }

        // Priority 1: raw ore already ground into this Crucible's own buffer.
        ItemStack bufferedStack = ItemUtil.getStack(this.groundInput, 0);
        if (!bufferedStack.isEmpty()) {
            Optional<RecipeHolder<CrucibleRecipe>> bufferedOpt = findGroundRecipe(this.level, bufferedStack);
            if (bufferedOpt.isPresent()) {
                CrucibleRecipe recipe = bufferedOpt.get().value();
                int needed = recipe.getSizedIngredients().getFirst().count();
                if (bufferedStack.getCount() >= needed) {
                    ItemStack baseResult = recipe.getResultItem(this.level.registryAccess());
                    int baseYield = recipe.getGroundYieldPercent();
                    int aidMask = this.selectGroundAidMask(baseYield, availableHeat, scan);
                    int yieldPercent = computeYieldPercent(baseYield, true, aidMask, availableHeat);
                    int expected = this.previewOutputCount(baseResult, yieldPercent);
                    if (this.canFitOutput(baseResult, expected)) {
                        List<ItemStack> consumed = new ArrayList<>();
                        consumed.add(bufferedStack.copyWithCount(needed));
                        this.shrinkSlot(this.groundInput, 0, needed);
                        int takenMask = this.takeGroundAids(scan, baseYield, availableHeat, consumed);
                        this.beginJob(baseResult, consumed, baseYield, true, takenMask, availableHeat,
                                recipe.getTime(), true);
                        return true;
                    }
                    this.outputBlocked = true;
                    return false;
                }
            }
        }

        // Priority 2: ground raw ore from a Grinder connected through brass pipes (manual Grinder input).
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.GRINDER).stream().sorted().toList()) {
            if (!this.level.hasChunkAt(pos) || !(this.level.getBlockEntity(pos) instanceof GrinderBlockEntity grinder)) {
                continue;
            }
            ItemStack groundStack = grinder.getGround();
            if (groundStack.isEmpty()) {
                continue;
            }
            Optional<RecipeHolder<CrucibleRecipe>> groundOpt = findGroundRecipe(this.level, groundStack);
            if (groundOpt.isEmpty()) {
                continue;
            }
            CrucibleRecipe recipe = groundOpt.get().value();
            int needed = recipe.getSizedIngredients().getFirst().count();
            if (groundStack.getCount() < needed) {
                continue;
            }
            ItemStack baseResult = recipe.getResultItem(this.level.registryAccess());
            int baseYield = recipe.getGroundYieldPercent();
            int aidMask = this.selectGroundAidMask(baseYield, availableHeat, scan);
            int yieldPercent = computeYieldPercent(baseYield, true, aidMask, availableHeat);
            int expected = this.previewOutputCount(baseResult, yieldPercent);
            if (this.canFitOutput(baseResult, expected)) {
                List<ItemStack> consumed = new ArrayList<>();
                consumed.add(groundStack.copyWithCount(needed));
                grinder.takeGround(needed);
                int takenMask = this.takeGroundAids(scan, baseYield, availableHeat, consumed);
                this.beginJob(baseResult, consumed, baseYield, true, takenMask, availableHeat,
                        recipe.getTime(), true);
                return true;
            }
            this.outputBlocked = true;
            return false;
        }

        // Priority 3: direct input slots (2-ingredient alloying preferred over 1-ingredient refining).
        ItemStack s0 = this.input.size() > 0 ? ItemUtil.getStack(this.input, 0) : ItemStack.EMPTY;
        ItemStack s1 = this.input.size() > 1 ? ItemUtil.getStack(this.input, 1) : ItemStack.EMPTY;
        if (s0.isEmpty() && s1.isEmpty()) {
            this.outputBlocked = false;
            return false;
        }
        CrucibleRecipeInput recipeInput = new CrucibleRecipeInput(List.of(s0, s1));
        Optional<RecipeHolder<CrucibleRecipe>> recipeOpt = findRecipe(this.level, recipeInput);
        if (recipeOpt.isEmpty()) {
            this.outputBlocked = false;
            return false;
        }
        CrucibleRecipe recipe = recipeOpt.get().value();
        int[] matchedSlots = recipe.matchSlots(recipeInput);
        if (matchedSlots == null) {
            this.outputBlocked = false;
            return false;
        }
        ItemStack baseResult = recipe.getResultItem(this.level.registryAccess());

        // Non-grindable recipes (alloying copper + zinc and any other direct recipe) never wait for the Grinder and keep
        // their fixed yield whatever the heat.
        if (!recipe.isGrindable() || matchedSlots.length != 1) {
            if (this.waitingForGrind && containsSlot(matchedSlots, this.waitingGrindSlot)) {
                this.clearPendingGrind();
            }
            int yieldPercent = computeYieldPercent(recipe.getYieldPercent(), false, 0, availableHeat);
            int expected = this.previewOutputCount(baseResult, yieldPercent);
            if (!this.canFitOutput(baseResult, expected)) {
                this.outputBlocked = true;
                return false;
            }
            List<ItemStack> consumed = new ArrayList<>(matchedSlots.length);
            List<SizedIngredient> ingredients = recipe.getSizedIngredients();
            for (int i = 0; i < matchedSlots.length; i++) {
                int slot = matchedSlots[i];
                int count = ingredients.get(i).count();
                consumed.add(ItemUtil.getStack(this.input, slot).copyWithCount(count));
                this.shrinkSlot(this.input, slot, count);
            }
            this.beginJob(baseResult, consumed, recipe.getYieldPercent(), false, 0, availableHeat,
                    recipe.getTime(), false);
            return true;
        }

        // Grindable single-ingredient input: with a connected Grinder it always waits for and uses the Grinder.
        int slot = matchedSlots[0];
        int needed = recipe.getSizedIngredients().getFirst().count();
        ItemStack rawStack = ItemUtil.getStack(this.input, slot);
        if (this.waitingForGrind) {
            // A valid pending commit is kept; if the flag became invalid it was already cleared by validatePendingGrind.
            if (this.isWaitingForGrind()) {
                this.outputBlocked = false;
                return false;
            }
            this.clearPendingGrind();
        }
        if (this.hasConnectedGrinder(scan)) {
            if (rawStack.getCount() < needed) {
                this.outputBlocked = false;
                return false;
            }
            // Output-space check reserves the highest ground yield this job could still reach at the current heat and
            // connected aids; heat can only lower the final yield from here.
            int baseYield = recipe.getGroundYieldPercent();
            int aidMask = this.selectGroundAidMask(baseYield, availableHeat, scan);
            int highestGroundYield = computeYieldPercent(baseYield, true, aidMask, availableHeat);
            if (!this.canFitOutput(baseResult, this.previewOutputCount(baseResult, highestGroundYield))) {
                this.outputBlocked = true;
                return false;
            }
            this.waitingForGrind = true;
            this.waitingGrindSlot = slot;
            this.outputBlocked = false;
            this.setChanged();
            this.sendBlockUpdated();
            return false;
        }

        // No Grinder connected: refine raw ore directly with the heat-based unground yield (no aids on unground ore).
        int ungroundYield = computeYieldPercent(recipe.getYieldPercent(), true, 0, availableHeat);
        int expected = this.previewOutputCount(baseResult, ungroundYield);
        if (!this.canFitOutput(baseResult, expected)) {
            this.outputBlocked = true;
            return false;
        }
        List<ItemStack> consumed = new ArrayList<>(matchedSlots.length);
        List<SizedIngredient> ingredients = recipe.getSizedIngredients();
        for (int i = 0; i < matchedSlots.length; i++) {
            int matchedSlot = matchedSlots[i];
            int count = ingredients.get(i).count();
            consumed.add(ItemUtil.getStack(this.input, matchedSlot).copyWithCount(count));
            this.shrinkSlot(this.input, matchedSlot, count);
        }
        this.beginJob(baseResult, consumed, recipe.getYieldPercent(), true, 0, availableHeat,
                recipe.getTime(), false);
        return true;
    }

    private List<SaltVesselBlockEntity> saltVessels(@Nullable ApparatusNetwork scan) {
        List<SaltVesselBlockEntity> result = new ArrayList<>();
        if (scan == null || this.level == null) {
            return result;
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.SALT_VESSEL).stream().sorted().toList()) {
            if (this.level.hasChunkAt(pos) && this.level.getBlockEntity(pos) instanceof SaltVesselBlockEntity vessel) {
                result.add(vessel);
            }
        }
        return result;
    }

    private List<MercuryVesselBlockEntity> mercuryVessels(@Nullable ApparatusNetwork scan) {
        List<MercuryVesselBlockEntity> result = new ArrayList<>();
        if (scan == null || this.level == null) {
            return result;
        }
        for (BlockPos pos : scan.getPartsWithRole(ApparatusRole.MERCURY_VESSEL).stream().sorted().toList()) {
            if (this.level.hasChunkAt(pos) && this.level.getBlockEntity(pos) instanceof MercuryVesselBlockEntity vessel) {
                result.add(vessel);
            }
        }
        return result;
    }

    private static boolean hasSaltAid(List<SaltVesselBlockEntity> vessels) {
        for (SaltVesselBlockEntity vessel : vessels) {
            if (vessel.getLocked() != null && SmeltingAid.SALT.matches(vessel.getStoredStack())) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasMercuryAid(List<MercuryVesselBlockEntity> vessels) {
        for (MercuryVesselBlockEntity vessel : vessels) {
            if (vessel.getLocked() == MercuryTier.CRUDE && SmeltingAid.MERCURY.matches(vessel.getStoredStack())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Simulates the aids that would be taken for a ground ore job at the given heat, salt first. No items are consumed.
     */
    private int selectGroundAidMask(int baseYieldPercent, CrucibleHeatLevel heatLevel, @Nullable ApparatusNetwork scan) {
        if (scan == null) {
            return 0;
        }
        int mask = 0;
        if (hasSaltAid(this.saltVessels(scan)) && aidWouldRaiseYield(baseYieldPercent, mask, heatLevel, SmeltingAid.SALT)) {
            mask |= SmeltingAid.SALT.mask();
        }
        if (hasMercuryAid(this.mercuryVessels(scan))
                && aidWouldRaiseYield(baseYieldPercent, mask, heatLevel, SmeltingAid.MERCURY)) {
            mask |= SmeltingAid.MERCURY.mask();
        }
        return mask;
    }

    /**
     * Transactionally takes the chosen aids from connected vessels in stable position order, salt first. Only aids that
     * still raise the yield under the cap at this heat are taken. Adds the consumed stacks to {@code consumed} and
     * returns the bit mask of the aids actually taken.
     */
    private int takeGroundAids(@Nullable ApparatusNetwork scan, int baseYieldPercent, CrucibleHeatLevel heatLevel,
                               List<ItemStack> consumed) {
        if (scan == null) {
            return 0;
        }
        int mask = 0;
        List<ItemStack> taken = new ArrayList<>();
        try (var tx = Transaction.openRoot()) {
            List<SaltVesselBlockEntity> saltVessels = this.saltVessels(scan);
            if (hasSaltAid(saltVessels) && aidWouldRaiseYield(baseYieldPercent, mask, heatLevel, SmeltingAid.SALT)) {
                List<ItemStack> temp = new ArrayList<>();
                if (extractOneAid(saltVessels, tx, temp) > 0) {
                    taken.addAll(temp);
                    mask |= SmeltingAid.SALT.mask();
                }
            }
            List<MercuryVesselBlockEntity> mercuryVessels = this.mercuryVessels(scan);
            if (hasMercuryAid(mercuryVessels)
                    && aidWouldRaiseYield(baseYieldPercent, mask, heatLevel, SmeltingAid.MERCURY)) {
                List<ItemStack> temp = new ArrayList<>();
                if (extractOneAid(mercuryVessels, tx, temp) > 0) {
                    taken.addAll(temp);
                    mask |= SmeltingAid.MERCURY.mask();
                }
            }
            if (!taken.isEmpty()) {
                tx.commit();
            }
        }
        consumed.addAll(taken);
        return mask;
    }

    private static <P extends Enum<P> & StringRepresentable, V extends PrincipleStorageBlockEntity<P>> int extractOneAid(
            List<V> vessels, TransactionContext tx, List<ItemStack> extractedOut) {
        for (V vessel : vessels) {
            ItemStack stored = vessel.getStoredStack();
            if (stored.isEmpty()) {
                continue;
            }
            int extracted = vessel.extractInTransaction(1, tx);
            if (extracted > 0) {
                extractedOut.add(stored.copyWithCount(extracted));
                return extracted;
            }
        }
        return 0;
    }

    private static boolean containsSlot(int[] slots, int slot) {
        for (int candidate : slots) {
            if (candidate == slot) {
                return true;
            }
        }
        return false;
    }

    private boolean hasConnectedGrinder(ApparatusNetwork scan) {
        if (this.level == null) {
            return false;
        }
        return scan.getPartsWithRole(ApparatusRole.GRINDER).stream()
                .anyMatch(pos -> this.level.hasChunkAt(pos) && this.level.getBlockEntity(pos) instanceof GrinderBlockEntity);
    }

    private void beginJob(ItemStack result, List<ItemStack> consumed, int baseYieldPercent, boolean grindable,
                          int aidMask, @Nullable CrucibleHeatLevel heatLevel, int totalTime, boolean fromGround) {
        this.activeResult = result.copy();
        this.activeConsumed = List.copyOf(consumed);
        this.activeBaseYieldPercent = baseYieldPercent;
        this.activeGrindable = grindable;
        this.activeAidMask = aidMask;
        this.activeLowestHeat = heatLevel;
        this.activeLegacyYield = false;
        this.activeYieldPercent = computeYieldPercent(baseYieldPercent, grindable, aidMask, heatLevel);
        this.activeTotalTime = Math.max(1, totalTime);
        this.activeFromGround = fromGround;
        this.progress = 0;
        this.outputBlocked = false;
        this.setChanged();
        this.sendBlockUpdated();
    }

    private int previewOutputCount(ItemStack baseResult, int yieldPercent) {
        Identifier itemId = BuiltInRegistries.ITEM.getKey(baseResult.getItem());
        int totalPercent = this.yieldRemainders.getOrDefault(itemId, 0) + baseResult.getCount() * yieldPercent;
        return totalPercent / 100;
    }

    private boolean canFitOutput(ItemStack baseResult, int amount) {
        if (amount <= 0) {
            return true;
        }
        ItemStack existing = ItemUtil.getStack(this.output, 0);
        if (existing.isEmpty()) {
            return amount <= baseResult.getMaxStackSize();
        }
        return ItemStack.isSameItemSameComponents(existing, baseResult)
                && existing.getCount() + amount <= existing.getMaxStackSize();
    }

    private boolean tryFinishJob() {
        if (this.activeResult == null) {
            return false;
        }
        Identifier itemId = BuiltInRegistries.ITEM.getKey(this.activeResult.getItem());
        int totalPercent = this.yieldRemainders.getOrDefault(itemId, 0) + this.activeResult.getCount() * this.getActiveYieldPercent();
        int produced = totalPercent / 100;
        int nextRemainder = totalPercent % 100;
        if (!this.canFitOutput(this.activeResult, produced)) {
            return false;
        }
        if (produced > 0) {
            ItemStack existing = ItemUtil.getStack(this.output, 0);
            if (existing.isEmpty()) {
                this.output.set(0, ItemResource.of(this.activeResult), produced);
            } else {
                this.output.set(0, ItemResource.of(existing), existing.getCount() + produced);
            }
        }
        if (nextRemainder == 0) {
            this.yieldRemainders.remove(itemId);
        } else {
            this.yieldRemainders.put(itemId, nextRemainder);
        }
        this.activeResult = null;
        this.activeConsumed = List.of();
        this.activeYieldPercent = 0;
        this.activeBaseYieldPercent = 0;
        this.activeGrindable = false;
        this.activeAidMask = 0;
        this.activeLowestHeat = null;
        this.activeLegacyYield = false;
        this.activeTotalTime = 0;
        this.activeFromGround = false;
        this.progress = 0;
        this.setChanged();
        this.sendBlockUpdated();
        return true;
    }

    private void shrinkSlot(MonitoredItemStackHandler handler, int slot, int amount) {
        ItemStack current = ItemUtil.getStack(handler, slot);
        int remaining = current.getCount() - amount;
        if (remaining <= 0) {
            handler.set(slot, ItemResource.of(ItemStack.EMPTY), 0);
        } else {
            handler.set(slot, ItemResource.of(current), remaining);
        }
    }

    private void setActive(boolean active) {
        this.setApparatusActive(active);
        BlockState state = this.getBlockState();
        if (this.level != null && state.getValue(CrucibleBlock.ACTIVE) != active) {
            this.level.setBlock(this.worldPosition, state.setValue(CrucibleBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }

    private void sendBlockUpdated() {
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public boolean giveNextTo(Player player) {
        ItemStack out = ItemUtil.getStack(this.output, 0);
        if (!out.isEmpty()) {
            player.getInventory().placeItemBackInInventory(out.copy());
            this.output.set(0, ItemResource.of(ItemStack.EMPTY), 0);
            this.outputBlocked = false;
            this.setChanged();
            this.sendBlockUpdated();
            return true;
        }
        boolean removed = false;
        for (int slot = 0; slot < this.input.size(); slot++) {
            ItemStack in = ItemUtil.getStack(this.input, slot);
            if (!in.isEmpty()) {
                player.getInventory().placeItemBackInInventory(in.copy());
                this.input.set(slot, ItemResource.of(ItemStack.EMPTY), 0);
                removed = true;
            }
        }
        ItemStack ground = ItemUtil.getStack(this.groundInput, 0);
        if (!ground.isEmpty()) {
            player.getInventory().placeItemBackInInventory(ground.copy());
            this.groundInput.set(0, ItemResource.of(ItemStack.EMPTY), 0);
            removed = true;
        }
        if (this.waitingForGrind) {
            this.waitingForGrind = false;
            this.waitingGrindSlot = -1;
            removed = true;
        }
        if (removed) {
            this.setChanged();
            this.sendBlockUpdated();
        }
        return removed;
    }

    public boolean hasActiveJob() {
        return this.activeResult != null;
    }

    public double getProgress() {
        return this.progress;
    }

    public int getActiveTotalTime() {
        return this.activeTotalTime;
    }

    /**
     * @return the yield of the running job in whole percent: fixed for legacy saves and non-grindable recipes, otherwise
     * the formula result for the lowest heat seen on its working ticks and the aids taken at its start.
     */
    public int getActiveYieldPercent() {
        if (this.activeResult == null) {
            return 0;
        }
        if (this.activeLegacyYield) {
            return this.activeYieldPercent;
        }
        return computeYieldPercent(this.activeBaseYieldPercent, this.activeGrindable, this.activeAidMask,
                this.activeLowestHeat);
    }

    public @Nullable CrucibleHeatLevel getEffectiveHudHeatLevel() {
        if (this.activeResult != null && !this.activeLegacyYield && this.activeLowestHeat != null) {
            return this.activeLowestHeat;
        }
        return this.getAvailableHeatLevel();
    }

    public int previewGroundYieldPercent(CrucibleHeatLevel heatLevel, @Nullable ApparatusNetwork network) {
        int base = CrucibleRecipe.DEFAULT_GROUND_YIELD_PERCENT;
        int mask = this.selectGroundAidMask(base, heatLevel, network);
        return computeYieldPercent(base, true, mask, heatLevel);
    }

    public boolean isAidAvailable(SmeltingAid aid, @Nullable ApparatusNetwork network) {
        return switch (aid) {
            case SALT -> hasSaltAid(this.saltVessels(network));
            case MERCURY -> hasMercuryAid(this.mercuryVessels(network));
        };
    }

    /**
     * @return true if the given aid (assuming it was available) would still be chosen for a ground ore job at this heat
     */
    public boolean isAidHelpful(SmeltingAid aid, CrucibleHeatLevel heatLevel, @Nullable ApparatusNetwork network) {
        int base = CrucibleRecipe.DEFAULT_GROUND_YIELD_PERCENT;
        boolean saltAvailable = isAidAvailable(SmeltingAid.SALT, network) || aid == SmeltingAid.SALT;
        boolean mercuryAvailable = isAidAvailable(SmeltingAid.MERCURY, network) || aid == SmeltingAid.MERCURY;
        int mask = 0;
        if (saltAvailable && aidWouldRaiseYield(base, mask, heatLevel, SmeltingAid.SALT)) {
            mask |= SmeltingAid.SALT.mask();
        }
        if (mercuryAvailable && aidWouldRaiseYield(base, mask, heatLevel, SmeltingAid.MERCURY)) {
            mask |= SmeltingAid.MERCURY.mask();
        }
        return (mask & aid.mask()) != 0;
    }

    private Component hudAidState(SmeltingAid aid, @Nullable ApparatusNetwork network, @Nullable CrucibleHeatLevel heatLevel) {
        boolean available = this.isAidAvailable(aid, network);
        boolean helpful = heatLevel != null && this.isAidHelpful(aid, heatLevel, network);
        Component name = Component.translatable(aid.displayNameKey());
        String suffix = available
                ? (helpful ? "ready_helps" : "ready_idle")
                : (helpful ? "missing_helps" : "missing_idle");
        String key = "theurgy.apparatus.hud.crucible.aid." + suffix;
        return helpful
                ? Component.translatable(key, name, aid.yieldBonusPercent())
                : Component.translatable(key, name);
    }

    public List<Component> hudInfoRows(@Nullable ApparatusNetwork network) {
        List<Component> rows = new ArrayList<>();
        CrucibleHeatLevel heat = this.getEffectiveHudHeatLevel();
        if (heat != null) {
            rows.add(Component.translatable("theurgy.apparatus.hud.crucible.heat", Component.translatable(heat.translationKey())));
        } else {
            rows.add(Component.translatable("theurgy.apparatus.hud.crucible.heat",
                    Component.translatable("theurgy.apparatus.hud.crucible.heat.none")));
        }
        if (this.activeResult != null) {
            rows.add(Component.translatable("theurgy.apparatus.hud.crucible.yield", this.getActiveYieldPercent()));
        } else {
            CrucibleHeatLevel available = this.getAvailableHeatLevel();
            if (available != null) {
                rows.add(Component.translatable("theurgy.apparatus.hud.crucible.yield",
                        this.previewGroundYieldPercent(available, network)));
            } else {
                rows.add(Component.translatable("theurgy.apparatus.hud.crucible.yield_none"));
            }
        }
        rows.add(Component.translatable("theurgy.apparatus.hud.crucible.aids",
                this.hudAidState(SmeltingAid.SALT, network, heat),
                this.hudAidState(SmeltingAid.MERCURY, network, heat)));
        return rows;
    }

    public boolean isActiveFromGround() {
        return this.activeFromGround;
    }

    public boolean isOutputBlocked() {
        return this.outputBlocked;
    }

    public float getHudProgress() {
        if (this.activeResult == null || this.activeTotalTime <= 0) {
            return -1.0F;
        }
        return (float) Math.max(0.0, Math.min(1.0, this.progress / this.activeTotalTime));
    }

    public int getYieldRemainder(Identifier itemId) {
        return this.yieldRemainders.getOrDefault(itemId, 0);
    }

    @Override
    public float getOverallCraftingProgress(ApparatusNetwork network) {
        CrucibleBlockEntity master = this.getMasterCrucible();
        if (master == null) {
            master = this;
        }
        if (master.level == null || !master.isValidStructure(network)) {
            return -1.0F;
        }
        float best = -1.0F;
        for (CrucibleBlockEntity crucible : master.crucibles(network)) {
            float progress = crucible.getHudProgress();
            if (progress > best) {
                best = progress;
            }
        }
        return best;
    }

    @Override
    public Optional<Component> getHudBlocker(ApparatusNetwork network, BlockPos lookedAtPos) {
        if (this.level == null) {
            return Optional.empty();
        }
        BlockEntity lookedAt = this.level.getBlockEntity(lookedAtPos);
        if (lookedAt instanceof CrucibleBlockEntity crucible) {
            HeatStatus heat = crucible.getHeatStatus();
            if (heat == HeatStatus.NO_HEAT) {
                return Optional.of(Component.translatable("theurgy.apparatus.hud.crucible.no_heat"));
            }
            if (heat == HeatStatus.HEATER_NO_FUEL) {
                return Optional.of(Component.translatable("theurgy.apparatus.hud.crucible.heater_no_fuel"));
            }
            if (crucible.isOutputBlocked()) {
                return Optional.of(Component.translatable("theurgy.apparatus.hud.crucible.output_full"));
            }
            return Optional.empty();
        }
        return Optional.empty();
    }

    public Optional<Component> hudStatus() {
        if (this.activeResult != null) {
            String key = this.activeFromGround
                    ? "theurgy.apparatus.hud.crucible.working_ground"
                    : "theurgy.apparatus.hud.crucible.working";
            return Optional.of(Component.translatable(key));
        }
        if (this.isWaitingForGrind()) {
            return Optional.of(Component.translatable(this.grindWaitHudKey()));
        }
        return Optional.of(Component.translatable("theurgy.apparatus.hud.crucible.idle"));
    }

    @Override
    protected List<Component> describeRuntime(ApparatusNetwork network) {
        List<Component> lines = new ArrayList<>();
        CrucibleBlockEntity master = this.getMasterCrucible();
        if (master == null) {
            master = this;
        }
        if (master.level == null) {
            return lines;
        }
        if (!master.isValidStructure(network)) {
            lines.add(Component.translatable("theurgy.apparatus.crucible.blocked.not_running").withStyle(ChatFormatting.YELLOW));
            return lines;
        }
        lines.addAll(master.describeStatus());
        for (CrucibleBlockEntity crucible : master.crucibles(network)) {
            if (crucible == master) {
                continue;
            }
            if (crucible.isWaitingForGrind() || crucible.hasActiveJob() || crucible.isOutputBlocked()) {
                lines.addAll(crucible.describeStatus());
            }
        }
        return lines;
    }

    public List<Component> describeStatus() {
        List<Component> lines = new ArrayList<>();
        HeatStatus heat = this.getHeatStatus();
        if (heat == HeatStatus.NO_HEAT) {
            lines.add(Component.translatable("theurgy.apparatus.crucible.status.no_heat").withStyle(ChatFormatting.YELLOW));
        } else if (heat == HeatStatus.HEATER_NO_FUEL) {
            lines.add(Component.translatable("theurgy.apparatus.crucible.status.heater_no_fuel").withStyle(ChatFormatting.YELLOW));
        } else if (this.outputBlocked) {
            lines.add(Component.translatable("theurgy.apparatus.crucible.status.output_full").withStyle(ChatFormatting.YELLOW));
        } else if (this.activeResult != null) {
            int pct = Math.round(Math.max(0.0F, this.getHudProgress()) * 100.0F);
            lines.add(Component.translatable("theurgy.apparatus.crucible.status.working",
                    this.activeResult.getHoverName(), this.getActiveYieldPercent(), pct).withStyle(ChatFormatting.GREEN));
        } else if (this.isWaitingForGrind()) {
            lines.add(Component.translatable(this.grindWaitStatusKey()).withStyle(ChatFormatting.YELLOW));
        } else {
            lines.add(Component.translatable("theurgy.apparatus.crucible.status.idle").withStyle(ChatFormatting.GRAY));
        }
        if (this.isWaitingForGrind() && (!heat.isHeated() || this.outputBlocked || this.activeResult != null)) {
            lines.add(Component.translatable(this.grindWaitStatusKey()).withStyle(ChatFormatting.YELLOW));
        }
        return lines;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level == null) {
            return;
        }
        for (int i = 0; i < this.input.size(); i++) {
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), ItemUtil.getStack(this.input, i));
        }
        Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), ItemUtil.getStack(this.groundInput, 0));
        Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), ItemUtil.getStack(this.output, 0));
        for (ItemStack legacyAid : this.pendingLegacyAids) {
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), legacyAid.copy());
        }
        this.pendingLegacyAids.clear();
        for (ItemStack consumed : this.activeConsumed) {
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), consumed);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        this.yieldRemainders.clear();
        Map<Identifier, Integer> stored = components.get(DataComponentRegistry.CRUCIBLE_YIELD_REMAINDERS.get());
        if (stored != null) {
            stored.forEach((id, value) -> {
                if (id != null && value != null && value > 0) {
                    this.yieldRemainders.put(id, Math.min(99, value));
                }
            });
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (!this.yieldRemainders.isEmpty()) {
            components.set(DataComponentRegistry.CRUCIBLE_YIELD_REMAINDERS.get(), Map.copyOf(this.yieldRemainders));
        }
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput out) {
        super.saveAdditional(out);
        ValueOutput inputOut = out.child("input");
        this.input.serialize(inputOut);
        if (inputOut.isEmpty()) {
            out.discard("input");
        }
        ValueOutput groundOut = out.child("groundInput");
        this.groundInput.serialize(groundOut);
        if (groundOut.isEmpty()) {
            out.discard("groundInput");
        }
        ValueOutput outputOut = out.child("output");
        this.output.serialize(outputOut);
        if (outputOut.isEmpty()) {
            out.discard("output");
        }
        out.putBoolean("waitingForGrind", this.waitingForGrind);
        out.putInt("waitingGrindSlot", this.waitingGrindSlot);
        if (!this.yieldRemainders.isEmpty()) {
            out.store("yieldRemainders", Codec.unboundedMap(Identifier.CODEC, Codec.INT), this.yieldRemainders);
        }
        if (this.activeResult != null) {
            out.store("activeResult", ItemStack.CODEC, this.activeResult);
            out.store("activeConsumed", ItemStack.CODEC.listOf(), this.activeConsumed);
            out.putInt("activeYieldPercent", this.getActiveYieldPercent());
            out.putInt("activeTotalTime", this.activeTotalTime);
            out.putBoolean("activeFromGround", this.activeFromGround);
            out.putDouble("progress", this.progress);
            if (this.activeLegacyYield) {
                out.putBoolean("activeLegacyYield", true);
            } else {
                out.putInt("activeBaseYieldPercent", this.activeBaseYieldPercent);
                out.putBoolean("activeGrindable", this.activeGrindable);
                out.putInt("activeAidMask", this.activeAidMask);
                if (this.activeLowestHeat != null) {
                    out.putInt("activeLowestHeat", this.activeLowestHeat.ordinal());
                }
            }
        }
        out.putBoolean("outputBlocked", this.outputBlocked);
    }

    @Override
    public void loadAdditional(@NotNull ValueInput in) {
        super.loadAdditional(in);
        in.child("input").ifPresentOrElse(this.input::deserialize, () -> {
            for (int i = 0; i < this.input.size(); i++) {
                this.input.set(i, ItemResource.of(ItemStack.EMPTY), 0);
            }
        });
        this.input.ensureSize(2);
        in.child("groundInput").ifPresentOrElse(this.groundInput::deserialize,
                () -> this.groundInput.set(0, ItemResource.of(ItemStack.EMPTY), 0));
        this.groundInput.ensureSize(1);
        in.child("output").ifPresentOrElse(this.output::deserialize,
                () -> this.output.set(0, ItemResource.of(ItemStack.EMPTY), 0));
        this.output.ensureSize(1);

        // Old saves may still have items in the removed Crucible aid slots: keep them and drop them once on load.
        this.pendingLegacyAids.clear();
        in.child("aids").ifPresent(legacyAidsInput -> {
            MonitoredItemStackHandler legacyAids = new MonitoredItemStackHandler(SmeltingAid.values().length) {
            };
            legacyAids.deserialize(legacyAidsInput);
            for (int i = 0; i < legacyAids.size(); i++) {
                ItemStack stack = ItemUtil.getStack(legacyAids, i);
                if (!stack.isEmpty()) {
                    this.pendingLegacyAids.add(stack.copy());
                }
            }
        });

        this.yieldRemainders.clear();
        in.read("yieldRemainders", Codec.unboundedMap(Identifier.CODEC, Codec.INT))
                .ifPresent(map -> map.forEach((id, val) -> {
                    if (val != null && val > 0) {
                        this.yieldRemainders.put(id, val);
                    }
                }));

        this.activeResult = in.read("activeResult", ItemStack.CODEC).orElse(null);
        this.activeConsumed = in.read("activeConsumed", ItemStack.CODEC.listOf()).orElse(List.of());
        this.activeYieldPercent = in.getIntOr("activeYieldPercent", 0);
        this.activeTotalTime = in.getIntOr("activeTotalTime", 0);
        this.activeFromGround = in.getBooleanOr("activeFromGround", false);
        this.progress = in.getDoubleOr("progress", 0.0);
        this.outputBlocked = in.getBooleanOr("outputBlocked", false);
        this.waitingForGrind = in.getBooleanOr("waitingForGrind", false);
        this.waitingGrindSlot = in.getIntOr("waitingGrindSlot", -1);

        var baseYieldRead = in.read("activeBaseYieldPercent", Codec.INT);
        var lowestHeatRead = in.read("activeLowestHeat", Codec.INT);
        if (this.activeResult != null && baseYieldRead.isPresent() && lowestHeatRead.isPresent()
                && !in.getBooleanOr("activeLegacyYield", false)) {
            this.activeLegacyYield = false;
            this.activeBaseYieldPercent = baseYieldRead.get();
            this.activeGrindable = in.getBooleanOr("activeGrindable", false);
            this.activeAidMask = in.getIntOr("activeAidMask", 0);
            this.activeLowestHeat = CrucibleHeatLevel.byOrdinal(lowestHeatRead.get());
        } else if (this.activeResult != null) {
            // Old save: activeYieldPercent was the promised final yield. Keep it fixed whatever the heat does.
            this.activeLegacyYield = true;
            this.activeBaseYieldPercent = 0;
            this.activeGrindable = false;
            this.activeAidMask = 0;
            this.activeLowestHeat = null;
        } else {
            this.activeLegacyYield = false;
            this.activeBaseYieldPercent = 0;
            this.activeGrindable = false;
            this.activeAidMask = 0;
            this.activeLowestHeat = null;
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        this.dropLegacyAidsIfNeeded();
    }

    private void dropLegacyAidsIfNeeded() {
        if (this.pendingLegacyAids.isEmpty() || this.level == null || this.level.isClientSide()) {
            return;
        }
        for (ItemStack stack : this.pendingLegacyAids) {
            if (!stack.isEmpty()) {
                Containers.dropItemStack(this.level, this.worldPosition.getX(), this.worldPosition.getY(),
                        this.worldPosition.getZ(), stack.copy());
            }
        }
        this.pendingLegacyAids.clear();
        this.setChanged();
        this.sendBlockUpdated();
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Override
    public @Nullable ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public class InputInventory extends MonitoredItemStackHandler {

        public InputInventory() {
            super(2);
        }

        @Override
        public boolean isValid(int index, ItemResource resource) {
            ItemStack candidate = resource.toStack(1);
            if (SmeltingAid.forStack(candidate) != null) {
                return false;
            }
            if (!CrucibleBlockEntity.this.acceptsAnyInput(candidate)) {
                return false;
            }
            // Prevent placing the same item in both slots so alloying inputs (copper + zinc) always occupy distinct slots.
            int otherSlot = index == 0 ? 1 : 0;
            if (otherSlot >= this.size()) {
                return true;
            }
            ItemStack other = ItemUtil.getStack(this, otherSlot);
            return other.isEmpty() || !ItemStack.isSameItemSameComponents(other, candidate);
        }

        @Override
        protected void onContentsChanged(int slot) {
            CrucibleBlockEntity.this.setChanged();
        }
    }

    public class GroundInputInventory extends MonitoredItemStackHandler {

        public GroundInputInventory() {
            super(1);
        }

        @Override
        public boolean isValid(int index, ItemResource resource) {
            return CrucibleBlockEntity.this.level != null
                    && findGroundRecipe(CrucibleBlockEntity.this.level, resource.toStack(1)).isPresent();
        }

        @Override
        protected void onContentsChanged(int slot) {
            CrucibleBlockEntity.this.setChanged();
        }
    }

    public class OutputInventory extends MonitoredItemStackHandler {

        public OutputInventory() {
            super(1);
        }

        @Override
        public boolean isValid(int index, ItemResource resource) {
            return true;
        }

        @Override
        protected void onContentsChanged(int slot) {
            CrucibleBlockEntity.this.setChanged();
        }
    }
}
