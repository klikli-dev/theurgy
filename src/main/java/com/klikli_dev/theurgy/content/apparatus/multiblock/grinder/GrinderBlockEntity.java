// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.grinder;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusControllerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.calcinationkiln.CalcinationKilnBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.crucible.CrucibleBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.macerationvessel.MacerationVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation.CatalysationConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation.ExcitationCoilBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.distillationchamber.DistillationChamberBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.fermenter.FermenterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionConsumer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionContext;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionWork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.content.recipe.CatalysationRecipe;
import com.klikli_dev.theurgy.content.recipe.CrucibleRecipe;
import com.klikli_dev.theurgy.content.recipe.MatterFermentationRecipe;
import com.klikli_dev.theurgy.content.recipe.MercuryExtractionRecipe;
import com.klikli_dev.theurgy.content.recipe.SaltExtractionRecipe;
import com.klikli_dev.theurgy.content.recipe.SulfurExtractionRecipe;
import com.klikli_dev.theurgy.content.storage.MonitoredItemStackHandler;
import com.klikli_dev.theurgy.content.storage.PreventExtractWrapper;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Grinder part of an apparatus. Items go in through its top (hopper) or by right-click, the calcination machine grinds
 * them, and the ground item waits for a calcination tower.
 * <p>
 * Grinding is one stage of the machine: only the first grinder with work grinds, at the speed factor of all grinders
 * times the motion ratio. The grinder demands {@link #DEMAND} motion while it works. Ground items calcine faster, see
 * {@link CalcinationKilnBlockEntity}.
 */
public class GrinderBlockEntity extends ApparatusPartBlockEntity implements MotionConsumer, GeoBlockEntity {

    /**
     * Share of the recipe time spent grinding. Ground items calcine faster, the calcination stage is shortened.
     */
    public static final double GRIND_SHARE = 0.2;

    /**
     * Motion units the grinder needs while it works.
     */
    public static final double DEMAND = 4;

    /**
     * Items waiting to be ground. Accepts calcination ingredients only.
     */
    public final InputSlot input;
    /**
     * What the outside sees of the input: insertion only.
     */
    public final PreventExtractWrapper inputInsertOnly;
    /**
     * The ground item, waiting for a calcination tower. Only the machine takes from it.
     */
    public final MonitoredItemStackHandler ground;

    private double progress = 0;
    private double motionRatio = 0;
    @Nullable
    private BlockPos activeCrucibleGrindPos;
    @Nullable
    private BlockPos lastServedCruciblePos;
    private double crucibleGrindProgress = 0;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.LoadDriver<GrinderBlockEntity> animDriver =
            new ApparatusAnimationHelper.LoadDriver<>("grinder", true);

    public GrinderBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.GRINDER.get(), pos, state);

        this.input = new InputSlot();
        this.inputInsertOnly = new PreventExtractWrapper(this.input);
        this.ground = new GroundSlot();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<GrinderBlockEntity>("controller", 10,
                event -> this.animDriver.handle(event, this.load)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.GRINDER;
    }

    /**
     * @return true if the grinder belongs to a complete, valid machine. A loose grinder never works, whatever it holds.
     */
    public boolean isInMachine() {
        ApparatusControllerBlockEntity controller = this.getController();
        if (controller == null) {
            return false;
        }
        ApparatusNetwork scan = controller.getLastScan();
        return scan != null && controller.evaluate(scan).valid();
    }

    /**
     * @return true if the grinder is in a complete, valid machine, has an item to grind that has a recipe, and has room
     * for the result. For a Crucible controller this also counts Crucibles waiting for the grinder to grind their direct
     * input.
     */
    public boolean hasWork() {
        if (this.level == null || !this.isInMachine()) {
            return false;
        }
        if (this.getController() instanceof CrucibleBlockEntity controller) {
            ApparatusNetwork scan = controller.getLastScan();
            if (scan != null && !CrucibleBlockEntity.pendingGrindCrucibles(scan, this.level).isEmpty()) {
                return true;
            }
        }
        return this.hasOwnWork();
    }

    /**
     * @return true if the grinder's own input slot holds something it can grind into its ground slot
     */
    public boolean hasOwnWork() {
        if (this.level == null || !this.isInMachine()) {
            return false;
        }
        ItemStack inputStack = ItemUtil.getStack(this.input, 0);
        return !inputStack.isEmpty()
                && this.canAcceptIntoGround(inputStack)
                && this.hasMatchingRecipe(inputStack);
    }

    private boolean canAcceptIntoGround(ItemStack inputStack) {
        ItemStack groundStack = ItemUtil.getStack(this.ground, 0);
        if (groundStack.isEmpty()) {
            return true;
        }
        if (!ItemStack.isSameItemSameComponents(groundStack, inputStack)) {
            return false;
        }
        int limit = groundStack.getMaxStackSize();
        ApparatusControllerBlockEntity controller = this.getController();
        if (controller instanceof ExcitationCoilBlockEntity) {
            ApparatusNetwork scan = controller.getLastScan();
            int coils = scan != null ? Math.max(1, scan.getPartsWithRole(ApparatusRole.EXCITATION_COIL).size()) : 1;
            limit = Math.min(limit, coils);
        }
        return groundStack.getCount() < limit;
    }

    public boolean hasMatchingRecipe(ItemStack stack) {
        if (this.level == null || stack.isEmpty()) {
            return false;
        }
        ApparatusControllerBlockEntity controller = this.getController();
        if (controller instanceof CrucibleBlockEntity) {
            return CrucibleBlockEntity.findGroundRecipe(this.level, stack).isPresent();
        }
        if (controller instanceof DistillationChamberBlockEntity) {
            return DistillationChamberBlockEntity.findRecipe(this.level, stack).isPresent();
        }
        if (controller instanceof CalcinationKilnBlockEntity) {
            return CalcinationKilnBlockEntity.findRecipe(this.level, stack).isPresent();
        }
        if (controller instanceof MacerationVesselBlockEntity) {
            return MacerationVesselBlockEntity.findRecipe(this.level, stack).isPresent();
        }
        if (controller instanceof FermenterBlockEntity) {
            return FermenterBlockEntity.findRecipe(this.level, stack).isPresent();
        }
        if (controller instanceof ExcitationCoilBlockEntity) {
            return ExcitationCoilBlockEntity.findRecipe(this.level, stack).isPresent();
        }
        return this.hasAnyMachineRecipe(stack);
    }

    public boolean hasAnyMachineRecipe(ItemStack stack) {
        if (this.level == null || stack.isEmpty()) {
            return false;
        }
        return CalcinationKilnBlockEntity.findRecipe(this.level, stack).isPresent()
                || DistillationChamberBlockEntity.findRecipe(this.level, stack).isPresent()
                || MacerationVesselBlockEntity.findRecipe(this.level, stack).isPresent()
                || FermenterBlockEntity.findRecipe(this.level, stack).isPresent()
                || ExcitationCoilBlockEntity.findRecipe(this.level, stack).isPresent()
                || CrucibleBlockEntity.findGroundRecipe(this.level, stack).isPresent();
    }

    public ItemStack getIncompatibleItem() {
        if (this.level == null) {
            return ItemStack.EMPTY;
        }
        ItemStack inputStack = ItemUtil.getStack(this.input, 0);
        if (!inputStack.isEmpty() && !this.hasMatchingRecipe(inputStack)) {
            return inputStack;
        }
        ItemStack groundStack = ItemUtil.getStack(this.ground, 0);
        if (!groundStack.isEmpty() && !this.hasMatchingRecipe(groundStack)) {
            return groundStack;
        }
        return ItemStack.EMPTY;
    }

    public boolean hasIncompatibleItem() {
        return !this.getIncompatibleItem().isEmpty();
    }

    public @Nullable Component describeRejection(ItemStack stack) {
        if (this.level == null || stack.isEmpty() || this.hasMatchingRecipe(stack)) {
            return null;
        }
        ApparatusControllerBlockEntity controller = this.getController();
        if (controller instanceof CrucibleBlockEntity) {
            return Component.translatable("theurgy.apparatus.grinder.rejected.crucible",
                    stack.getHoverName()).withStyle(ChatFormatting.RED);
        }
        if (controller != null && this.hasAnyMachineRecipe(stack)) {
            return Component.translatable("theurgy.apparatus.grinder.rejected.linked_machine",
                    controller.getMachineType().displayName(), stack.getHoverName()).withStyle(ChatFormatting.RED);
        }
        return Component.translatable("theurgy.apparatus.grinder.rejected.no_recipe",
                stack.getHoverName()).withStyle(ChatFormatting.RED);
    }

    /**
     * @return the ticks one item needs to be ground at speed 1
     */
    public int groundTicks() {
        if (this.level == null) {
            return 1;
        }
        ItemStack inputStack = ItemUtil.getStack(this.input, 0);
        ApparatusControllerBlockEntity controller = this.getController();
        double time;
        if (controller instanceof CrucibleBlockEntity) {
            time = CrucibleBlockEntity.findGroundRecipe(this.level, inputStack)
                    .map(holder -> holder.value().getTime())
                    .orElse(CrucibleRecipe.DEFAULT_TIME);
        } else if (controller instanceof DistillationChamberBlockEntity) {
            time = DistillationChamberBlockEntity.findRecipe(this.level, inputStack)
                    .map(holder -> holder.value().getTime())
                    .orElse(MercuryExtractionRecipe.DEFAULT_TIME);
        } else if (controller instanceof CalcinationKilnBlockEntity) {
            time = CalcinationKilnBlockEntity.findRecipe(this.level, inputStack)
                    .map(holder -> holder.value().getTime())
                    .orElse(SaltExtractionRecipe.DEFAULT_TIME);
        } else if (controller instanceof MacerationVesselBlockEntity) {
            time = MacerationVesselBlockEntity.findRecipe(this.level, inputStack)
                    .map(holder -> holder.value().getTime())
                    .orElse(SulfurExtractionRecipe.DEFAULT_TIME);
        } else if (controller instanceof FermenterBlockEntity) {
            time = FermenterBlockEntity.findRecipe(this.level, inputStack)
                    .map(holder -> holder.value().getTime())
                    .orElse(MatterFermentationRecipe.DEFAULT_TIME);
        } else if (controller instanceof ExcitationCoilBlockEntity) {
            return this.catalysationGroundTicks(inputStack, controller);
        } else {
            time = CalcinationKilnBlockEntity.findRecipe(this.level, inputStack)
                    .map(holder -> holder.value().getTime())
                    .or(() -> DistillationChamberBlockEntity.findRecipe(this.level, inputStack)
                            .map(holder -> holder.value().getTime()))
                    .or(() -> MacerationVesselBlockEntity.findRecipe(this.level, inputStack)
                            .map(holder -> holder.value().getTime()))
                    .or(() -> FermenterBlockEntity.findRecipe(this.level, inputStack)
                            .map(holder -> holder.value().getTime()))
                    .or(() -> ExcitationCoilBlockEntity.findRecipe(this.level, inputStack)
                            .map(holder -> this.catalysationTicks(holder.value())))
                    .or(() -> CrucibleBlockEntity.findGroundRecipe(this.level, inputStack)
                            .map(holder -> holder.value().getTime()))
                    .orElse(SaltExtractionRecipe.DEFAULT_TIME);
        }
        return Math.max(1, (int) Math.round(time * GRIND_SHARE));
    }

    private int catalysationTicks(CatalysationRecipe recipe) {
        return Math.max(1, recipe.totalMercuryFlux() / Math.max(1, recipe.mercuryFluxPerTick()));
    }

    /**
     * Paces grinding in a Mercury Catalyst apparatus to match the ground conversion cadence of its coils, divided by
     * the number of coils so the grinder stays busy without starving parallel coils.
     */
    private int catalysationGroundTicks(ItemStack inputStack, ApparatusControllerBlockEntity controller) {
        int coilTicks = ExcitationCoilBlockEntity.findRecipe(this.level, inputStack)
                .map(holder -> {
                    CatalysationRecipe recipe = holder.value();
                    int groundTotal = CatalysationConstants.groundTotalFlux(recipe.totalMercuryFlux());
                    double groundRate = CatalysationConstants.baseFluxPerTick(recipe) * CatalysationConstants.GROUND_RATE_MULTIPLIER;
                    return Math.max(1, (int) Math.ceil(groundTotal / Math.max(1.0, groundRate)));
                })
                .orElseGet(() -> Math.max(1, (int) Math.ceil(CatalysationConstants.DEFAULT_RECIPE_TICKS * 0.42)));
        ApparatusNetwork scan = controller.getLastScan();
        int coils = scan != null ? Math.max(1, scan.getPartsWithRole(ApparatusRole.EXCITATION_COIL).size()) : 1;
        return Math.max(1, coilTicks / coils);
    }

    private int recipeBatchSize(ItemStack inputStack) {
        if (this.level == null || inputStack.isEmpty()) {
            return 1;
        }
        ApparatusControllerBlockEntity controller = this.getController();
        if (controller instanceof CrucibleBlockEntity) {
            return CrucibleBlockEntity.findGroundRecipe(this.level, inputStack)
                    .map(holder -> holder.value().getSizedIngredients().getFirst().count())
                    .orElse(1);
        }
        if (controller instanceof ExcitationCoilBlockEntity) {
            return 1;
        }
        if (controller instanceof DistillationChamberBlockEntity) {
            return DistillationChamberBlockEntity.findRecipe(this.level, inputStack)
                    .map(holder -> holder.value().getIngredientCount())
                    .orElse(1);
        }
        if (controller instanceof CalcinationKilnBlockEntity) {
            return CalcinationKilnBlockEntity.findRecipe(this.level, inputStack)
                    .map(holder -> holder.value().getIngredientCount())
                    .orElse(1);
        }
        if (controller instanceof MacerationVesselBlockEntity) {
            return MacerationVesselBlockEntity.findRecipe(this.level, inputStack)
                    .map(holder -> holder.value().getIngredientCount())
                    .orElse(1);
        }
        if (controller instanceof FermenterBlockEntity) {
            return FermenterBlockEntity.findRecipe(this.level, inputStack)
                    .map(holder -> holder.value().getIngredientCount())
                    .orElse(1);
        }
        return CalcinationKilnBlockEntity.findRecipe(this.level, inputStack)
                .map(holder -> holder.value().getIngredientCount())
                .or(() -> DistillationChamberBlockEntity.findRecipe(this.level, inputStack)
                        .map(holder -> holder.value().getIngredientCount()))
                .or(() -> MacerationVesselBlockEntity.findRecipe(this.level, inputStack)
                        .map(holder -> holder.value().getIngredientCount()))
                .or(() -> FermenterBlockEntity.findRecipe(this.level, inputStack)
                        .map(holder -> holder.value().getIngredientCount()))
                .or(() -> ExcitationCoilBlockEntity.findRecipe(this.level, inputStack)
                        .map(holder -> 1))
                .or(() -> CrucibleBlockEntity.findGroundRecipe(this.level, inputStack)
                        .map(holder -> holder.value().getSizedIngredients().getFirst().count()))
                .orElse(1);
    }

    /**
     * Grinds the item at the given speed, moving one recipe batch to the ground slot once done.
     * Called by the machine master, only for the grinder that has work.
     *
     * @param speed progress per tick: the speed factor of the grinders times the motion ratio
     */
    public void grind(double speed) {
        if (!this.hasOwnWork()) {
            this.progress = 0;
            return;
        }
        this.progress += speed;
        if (this.progress >= this.groundTicks()) {
            ItemStack inputStack = ItemUtil.getStack(this.input, 0);
            ItemStack groundStack = ItemUtil.getStack(this.ground, 0);
            int batch = Math.min(inputStack.getCount(), Math.max(1, this.recipeBatchSize(inputStack)));
            if (groundStack.isEmpty()) {
                int move = Math.min(batch, inputStack.getMaxStackSize());
                this.ground.set(0, ItemResource.of(inputStack), move);
                int remaining = inputStack.getCount() - move;
                if (remaining <= 0) {
                    this.input.set(0, ItemResource.of(ItemStack.EMPTY), 0);
                } else {
                    this.input.set(0, ItemResource.of(inputStack), remaining);
                }
            } else if (ItemStack.isSameItemSameComponents(groundStack, inputStack)) {
                int move = Math.min(batch, groundStack.getMaxStackSize() - groundStack.getCount());
                this.ground.set(0, ItemResource.of(groundStack), groundStack.getCount() + move);
                int remaining = inputStack.getCount() - move;
                if (remaining <= 0) {
                    this.input.set(0, ItemResource.of(ItemStack.EMPTY), 0);
                } else {
                    this.input.set(0, ItemResource.of(inputStack), remaining);
                }
            }
            this.progress = 0;
            this.setChanged();
        }
        this.setChanged();
    }

    /**
     * @return true if both the input and ground slots are empty
     */
    public boolean isEmpty() {
        return ItemUtil.getStack(this.input, 0).isEmpty() && ItemUtil.getStack(this.ground, 0).isEmpty();
    }

    /**
     * Gives all items from both input and ground slots back to the player.
     */
    public void giveContentsTo(Player player) {
        boolean changed = false;
        ItemStack inputStack = ItemUtil.getStack(this.input, 0);
        if (!inputStack.isEmpty()) {
            player.getInventory().placeItemBackInInventory(inputStack.copy());
            this.input.set(0, ItemResource.of(ItemStack.EMPTY), 0);
            changed = true;
        }
        ItemStack groundStack = ItemUtil.getStack(this.ground, 0);
        if (!groundStack.isEmpty()) {
            player.getInventory().placeItemBackInInventory(groundStack.copy());
            this.ground.set(0, ItemResource.of(ItemStack.EMPTY), 0);
            changed = true;
        }
        if (changed) {
            this.progress = 0;
            this.setLoad(0);
            this.setChanged();
            this.sendBlockUpdated();
        }
    }

    private void sendBlockUpdated() {
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * @return the ground item waiting for a calcination tower, may be empty
     */
    public ItemStack getGround() {
        return ItemUtil.getStack(this.ground, 0);
    }

    /**
     * Takes ground items for a calcination job.
     */
    public void takeGround(int count) {
        ItemStack stack = this.getGround();
        ItemStack remaining = stack.copyWithCount(stack.getCount() - count);
        this.ground.set(0, ItemResource.of(remaining), remaining.getCount());
        this.setChanged();
    }

    /**
     * @return the first grinder of the network that has work, or null. Only that grinder grinds and demands motion.
     */
    public static @Nullable GrinderBlockEntity firstWithWork(ApparatusNetwork network, Level level) {
        return MotionWork.firstConnectedWithWork(level, MotionWork.partsOf(level, network, ApparatusRole.GRINDER, GrinderBlockEntity.class),
                GrinderBlockEntity::hasWork);
    }

    /**
     * Clears grinding progress and visual load for a grinder in a Crucible multiblock when it has nothing to grind.
     * Other machines reset their grinders from their controller.
     */
    public void tickServer() {
        if (this.level == null || this.level.isClientSide()) {
            return;
        }
        ApparatusControllerBlockEntity controller = this.getController();
        if (!(controller instanceof CrucibleBlockEntity)) {
            this.resetCrucibleGrinding(true);
            return;
        }
        if (!this.hasOwnWork()) {
            this.progress = 0;
        }
        ApparatusNetwork scan = controller.getLastScan();
        if (scan != null && scan.isComplete() && this.activeCrucibleGrindPos != null) {
            boolean activeStillPending = CrucibleBlockEntity.pendingGrindCrucibles(scan, this.level).stream()
                    .anyMatch(crucible -> crucible.getBlockPos().equals(this.activeCrucibleGrindPos));
            if (!activeStillPending) {
                this.resetCrucibleGrinding(false);
            }
        }
        if (!this.hasWork() && this.motionRatio <= 0) {
            this.setLoad(0);
        }
    }

    private void resetCrucibleGrinding(boolean includeRoundRobin) {
        boolean changed = false;
        if (this.activeCrucibleGrindPos != null) {
            this.activeCrucibleGrindPos = null;
            changed = true;
        }
        if (this.crucibleGrindProgress != 0) {
            this.crucibleGrindProgress = 0;
            changed = true;
        }
        if (includeRoundRobin && this.lastServedCruciblePos != null) {
            this.lastServedCruciblePos = null;
            changed = true;
        }
        if (changed) {
            this.setChanged();
        }
    }

    /**
     * Serves the Crucibles of the network that have direct input committed to grinding. The grinder serves them round
     * robin, one recipe batch at a time, and its progress scales with the number of pending Crucibles so throughput
     * grows with the work offered; the motion demand scales by the same count in {@link #getMotionDemand}.
     *
     * @param motionSpeed the base grinding speed this tick (speed factor of grinders times motion ratio)
     */
    public void serveCrucibles(ApparatusNetwork network, double motionSpeed) {
        if (this.level == null) {
            return;
        }
        List<CrucibleBlockEntity> pending = CrucibleBlockEntity.pendingGrindCrucibles(network, this.level);
        if (pending.isEmpty()) {
            this.activeCrucibleGrindPos = null;
            this.crucibleGrindProgress = 0;
            return;
        }
        CrucibleBlockEntity active = null;
        if (this.activeCrucibleGrindPos != null) {
            for (CrucibleBlockEntity crucible : pending) {
                if (crucible.getBlockPos().equals(this.activeCrucibleGrindPos)) {
                    active = crucible;
                    break;
                }
            }
        }
        if (active == null) {
            active = pending.getFirst();
            if (this.lastServedCruciblePos != null) {
                for (CrucibleBlockEntity crucible : pending) {
                    if (crucible.getBlockPos().compareTo(this.lastServedCruciblePos) > 0) {
                        active = crucible;
                        break;
                    }
                }
            }
            this.activeCrucibleGrindPos = active.getBlockPos();
            this.crucibleGrindProgress = 0;
        }
        Optional<RecipeHolder<CrucibleRecipe>> recipeOpt = active.pendingGrindRecipe();
        if (recipeOpt.isEmpty()) {
            this.activeCrucibleGrindPos = null;
            this.crucibleGrindProgress = 0;
            return;
        }
        if (motionSpeed <= 0) {
            return;
        }
        int grindTicks = Math.max(1, (int) Math.round(recipeOpt.get().value().getTime() * GRIND_SHARE));
        this.crucibleGrindProgress += motionSpeed * pending.size();
        if (this.crucibleGrindProgress >= grindTicks) {
            if (active.completeGrinding(recipeOpt.get())) {
                this.lastServedCruciblePos = active.getBlockPos();
                this.activeCrucibleGrindPos = null;
                this.crucibleGrindProgress = 0;
            } else {
                this.crucibleGrindProgress = grindTicks;
            }
        }
        this.setChanged();
    }

    @Override
    public double getMotionDemand(MotionContext context) {
        if (this.level != null && this.getController() instanceof CrucibleBlockEntity) {
            int clients = CrucibleBlockEntity.pendingGrindCrucibles(context.network(), this.level).size()
                    + (this.hasOwnWork() ? 1 : 0);
            if (clients <= 0) {
                return 0;
            }
            return context.firstGrinderWithWork() == this ? DEMAND * clients : 0;
        }
        return context.firstGrinderWithWork() == this ? DEMAND : 0;
    }

    @Override
    public boolean keepsBranchRunning(MotionContext context) {
        if (!this.isInMachine()) {
            return false;
        }
        ApparatusControllerBlockEntity controller = this.getController();
        return controller != null && controller.isApparatusOperating(context.network());
    }

    @Override
    public void setMotionRatio(double ratio) {
        this.motionRatio = ratio;
        this.setLoad(this.hasWork() ? ratio : 0);
    }

    public double getMotionRatio() {
        return this.motionRatio;
    }

    /**
     * @return the progress of the item being ground, in ticks at speed one
     */
    public double getProgress() {
        return this.progress;
    }

    private int load = 0;

    public int getLoad() {
        return this.load;
    }

    private void setLoad(double ratio) {
        int step = MotionConstants.LOAD_SYNC_STEP_PERCENT;
        int percent = (int) Math.round(ratio * 100 / step) * step;
        percent = Math.max(0, Math.min(100, percent));
        if (percent != this.load) {
            this.load = percent;
            this.setChanged();
            if (this.level != null) {
                this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level == null) {
            return;
        }
        Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), ItemUtil.getStack(this.input, 0));
        Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), ItemUtil.getStack(this.ground, 0));
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        output.putDouble("progress", this.progress);
        output.putInt("load", this.load);
        output.putDouble("crucibleGrindProgress", this.crucibleGrindProgress);
        if (this.activeCrucibleGrindPos != null) {
            output.putLong("activeCrucibleGrind", this.activeCrucibleGrindPos.asLong());
        }
        if (this.lastServedCruciblePos != null) {
            output.putLong("lastServedCrucible", this.lastServedCruciblePos.asLong());
        }

        ValueOutput inputOutput = output.child("input");
        this.input.serialize(inputOutput);
        if (inputOutput.isEmpty()) {
            output.discard("input");
        }
        ValueOutput groundOutput = output.child("ground");
        this.ground.serialize(groundOutput);
        if (groundOutput.isEmpty()) {
            output.discard("ground");
        }
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        this.progress = input.getDoubleOr("progress", 0);
        this.load = input.getIntOr("load", 0);
        this.crucibleGrindProgress = input.getDoubleOr("crucibleGrindProgress", 0);
        this.activeCrucibleGrindPos = input.getLong("activeCrucibleGrind").map(BlockPos::of).orElse(null);
        this.lastServedCruciblePos = input.getLong("lastServedCrucible").map(BlockPos::of).orElse(null);
        input.child("input").ifPresentOrElse(this.input::deserialize,
                () -> this.input.set(0, ItemResource.of(ItemStack.EMPTY), 0));
        input.child("ground").ifPresentOrElse(this.ground::deserialize,
                () -> this.ground.set(0, ItemResource.of(ItemStack.EMPTY), 0));
    }

    /**
     * The ground slot. Only the machine inserts and takes from it, it is not exposed as a capability.
     */
    public class GroundSlot extends MonitoredItemStackHandler {

        public GroundSlot() {
            super(1);
        }

        @Override
        public boolean isValid(int index, ItemResource resource) {
            return true;
        }

        @Override
        protected void onContentsChanged(int slot) {
            GrinderBlockEntity.this.setChanged();
        }
    }

    /**
     * The input slot. Accepts calcination ingredients only.
     */
    public class InputSlot extends MonitoredItemStackHandler {

        public InputSlot() {
            super(1);
        }

        @Override
        public boolean isValid(int index, ItemResource resource) {
            return GrinderBlockEntity.this.hasMatchingRecipe(resource.toStack(1));
        }

        @Override
        protected void onContentsChanged(int slot) {
            GrinderBlockEntity.this.setChanged();
        }
    }
}
