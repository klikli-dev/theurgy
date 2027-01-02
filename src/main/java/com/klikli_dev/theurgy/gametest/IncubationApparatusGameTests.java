// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.StageSpeed;
import com.klikli_dev.theurgy.content.apparatus.multiblock.bellows.BellowsBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.calcinationkiln.CalcinationKilnBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.collector.CollectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.HeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.MercurialHeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHud;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHudSnapshot;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusInfoRow;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.CoagulationMoldBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.FluxCoilBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.FluxCoilBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationChamberBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationPedestalBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationPedestalBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationJob;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.MercurySelectorBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.MercurySelectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.MercuryVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SaltSelectorBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SaltSelectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SaltVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SulfurRegulatorBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SulfurRegulatorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SulfurVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.ApparatusPipe;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanVisual;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanSiphonBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanVesselBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.salammoniacaccumulator.CondensationVisual;
import com.klikli_dev.theurgy.content.apparatus.multiblock.tank.TankBlockEntity;
import com.klikli_dev.theurgy.content.principle.IncubationSignature;
import com.klikli_dev.theurgy.content.principle.MercuryTier;
import com.klikli_dev.theurgy.content.principle.SaltDomain;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import com.klikli_dev.theurgy.recipe.TheurgyRecipeManager;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.CapabilityRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Game tests for the incubation multiblock apparatus.
 */
public final class IncubationApparatusGameTests {

    private static final Pattern STRAY_HARD_BREAK = Pattern.compile("\\\\\\n[ \\t]*(-|\\n|$)");

    private IncubationApparatusGameTests() {
    }

    private record Rig(
            BlockPos heater,
            BlockPos chamber,
            BlockPos salt,
            BlockPos mercury,
            BlockPos sulfur,
            BlockPos regulator,
            BlockPos collector,
            BlockPos pipe,
            BlockPos saltSelector,
            BlockPos mercurySelector
    ) {
    }

    private static Rig buildMinimalRig(GameTestHelper helper, boolean mercurialHeater) {
        // Spacious layout with zero overlaps (all blocks at y=2 except heater at y=1):
        //   Row z=2:  [salt] [chamber] [collector] ... [mreg]
        //   Row z=3:  [sreg] [pipe] [pipe] [pipe] [pipe]
        //   Row z=4:  [merc] [reg]     [sulfur]
        BlockPos heater = new BlockPos(3, 1, 2);
        BlockPos chamber = heater.above();
        BlockPos pipe = chamber.south();
        BlockPos salt = chamber.west();
        BlockPos mercury = pipe.west().south();
        BlockPos regulator = pipe.south();
        BlockPos sulfur = pipe.east().east().south();
        BlockPos collector = chamber.east();
        BlockPos saltSelector = pipe.west().west().south();
        BlockPos mercurySelector = pipe.east().east().north();

        helper.setBlock(heater, mercurialHeater ? BlockRegistry.MERCURIAL_HEATER.get() : BlockRegistry.HEATER.get());
        helper.setBlock(chamber, BlockRegistry.INCUBATION_PEDESTAL.get().defaultBlockState()
                .setValue(IncubationPedestalBlock.FACING, Direction.NORTH));
        helper.setBlock(chamber.above(), BlockRegistry.INCUBATION_CHAMBER.get().defaultBlockState()
                .setValue(IncubationChamberBlock.FACING, Direction.NORTH));
        helper.setBlock(pipe, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(pipe.west(), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(pipe.east(), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(pipe.east().east(), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(salt, BlockRegistry.SALT_VESSEL.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.NORTH));
        helper.setBlock(mercury, BlockRegistry.MERCURY_VESSEL.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.SOUTH));
        helper.setBlock(sulfur, BlockRegistry.SULFUR_VESSEL.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.SOUTH));
        helper.setBlock(regulator, BlockRegistry.SULFUR_REGULATOR.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.SOUTH));
        helper.setBlock(saltSelector, BlockRegistry.SALT_SELECTOR.get().defaultBlockState()
                .setValue(SaltSelectorBlock.FACING, Direction.NORTH));
        helper.setBlock(mercurySelector, BlockRegistry.MERCURY_SELECTOR.get().defaultBlockState()
                .setValue(MercurySelectorBlock.FACING, Direction.NORTH));
        helper.setBlock(collector, BlockRegistry.COLLECTOR.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.EAST));
        // Default rig selects the common metallic/crude combination used by most tests.
        setSaltDomain(helper, saltSelector, SaltDomain.METALLIC);
        setMercuryTier(helper, mercurySelector, MercuryTier.CRUDE);
        return new Rig(heater, chamber, salt, mercury, sulfur, regulator, collector, pipe,
                saltSelector, mercurySelector);
    }

    private static void fuelHeater(GameTestHelper helper, BlockPos heaterPos, int amount) {
        var be = helper.getLevel().getBlockEntity(helper.absolutePos(heaterPos));
        if (be instanceof HeaterBlockEntity heater) {
            try (var tx = Transaction.openRoot()) {
                ItemUtil.insertItemReturnRemaining(heater.fuel, 0, new ItemStack(Items.COAL, amount), false, tx);
                tx.commit();
            }
        } else if (be instanceof MercurialHeaterBlockEntity mHeater) {
            mHeater.mercuryFlux.set(amount);
        }
    }

    private static void insertInto(GameTestHelper helper, BlockPos pos, ItemStack stack) {
        var be = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        if (be instanceof SaltVesselBlockEntity sv) {
            sv.insertFromPlayer(stack);
        } else if (be instanceof MercuryVesselBlockEntity mv) {
            mv.insertFromPlayer(stack);
        } else if (be instanceof SulfurVesselBlockEntity suv) {
            suv.insertFromPlayer(stack);
        }
    }

    private static void setAspect(GameTestHelper helper, BlockPos pos, SulfurAspect aspect) {
        if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof SulfurRegulatorBlockEntity sr) {
            sr.setAspect(aspect);
        }
    }

    private static void setDial(GameTestHelper helper, BlockPos pos, int dial) {
        if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof SulfurRegulatorBlockEntity sr) {
            sr.setDial(dial);
        }
    }

    private static void setSaltDomain(GameTestHelper helper, BlockPos pos, SaltDomain domain) {
        if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof SaltSelectorBlockEntity sr) {
            sr.setType(domain);
        }
    }

    private static void setMercuryTier(GameTestHelper helper, BlockPos pos, MercuryTier tier) {
        if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof MercurySelectorBlockEntity mr) {
            mr.setType(tier);
        }
    }

    private static int countInCollector(GameTestHelper helper, BlockPos collectorPos, Item item) {
        int total = 0;
        if (helper.getLevel().getBlockEntity(helper.absolutePos(collectorPos)) instanceof CollectorBlockEntity collector) {
            for (int i = 0; i < collector.output.size(); i++) {
                ItemStack stack = ItemUtil.getStack(collector.output, i);
                if (stack.is(item)) {
                    total += stack.getCount();
                }
            }
        }
        return total;
    }

    private static void tickMachine(GameTestHelper helper, Rig rig, IncubationPedestalBlockEntity controller, int ticks) {
        for (int i = 0; i < ticks; i++) {
            controller.tickServer();
            if (helper.getLevel().getBlockEntity(helper.absolutePos(rig.heater)) instanceof HeaterBlockEntity h) {
                h.tickServer();
            }
        }
    }

    private static IncubationPedestalBlockEntity chamber(GameTestHelper helper, BlockPos rel) {
        return (IncubationPedestalBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(rel));
    }

    private static void rescan(GameTestHelper helper, BlockPos chamberPos) {
        chamber(helper, chamberPos).rescan();
    }

    // 1. Assembly and each missing required part
    public static void assemblyAndMissingParts(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        controller.rescan();
        ApparatusNetwork full = controller.getLastScan();
        helper.assertTrue(full != null && controller.evaluate(full).valid(),
                "Minimal rig should be valid, problems: " + (full == null ? "null scan" : controller.evaluate(full).problems()));

        // Remove each required part and verify invalid
        BlockPos[] required = {rig.heater, rig.salt, rig.mercury, rig.sulfur, rig.regulator,
                rig.saltSelector, rig.mercurySelector, rig.collector};
        for (BlockPos missing : required) {
            BlockState saved = helper.getBlockState(missing);
            helper.setBlock(missing, Blocks.AIR);
            controller.rescan();
            ApparatusNetwork scan = controller.getLastScan();
            helper.assertTrue(scan == null || !controller.evaluate(scan).valid(),
                    "Rig missing " + missing + " should be invalid");
            helper.setBlock(missing, saved);
        }
        helper.succeed();
    }

    // 2. Minimal machine makes iron at 50% (2 batches = 1 item, exact consumption)
    public static void minimalYield50Percent(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        fuelHeater(helper, rig.heater, 16);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 2));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 2));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 6));
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        rescan(helper, rig.chamber);

        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        for (int i = 0; i < 400; i++) {
            controller.tickServer();
            if (helper.getLevel().getBlockEntity(helper.absolutePos(rig.heater)) instanceof HeaterBlockEntity h) {
                h.tickServer();
            }
        }
        helper.assertTrue(countInCollector(helper, rig.collector, Items.IRON_INGOT) == 1,
                "Expected 1 iron ingot from 2 batches at 50%, got " + countInCollector(helper, rig.collector, Items.IRON_INGOT));
        var sv = (SaltVesselBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(rig.salt));
        var mv = (MercuryVesselBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(rig.mercury));
        var suv = (SulfurVesselBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(rig.sulfur));
        helper.assertTrue(sv.getStoredCount() == 0 && mv.getStoredCount() == 0 && suv.getStoredCount() == 0,
                "Expected exact consumption of 2 salt, 2 mercury, 6 sulfur");
        helper.assertTrue(controller.getYieldRemainder(Items.IRON_INGOT) == 0,
                "Expected 0 remainder after 2x50%");
        helper.succeed();
    }

    // 3. Full machine (pelican + mold on REFINED heat) yields 100% (1 batch = 1 item)
    public static void fullYield100Percent(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, true);
        // Pelican vessel at (4,2,5) and siphon at (3,2,5) facing SOUTH (local EAST = world WEST, local SOUTH = world NORTH into pipe at 4,2,4)
        BlockPos pelicanVessel = new BlockPos(4, 2, 5);
        BlockPos pelicanSiphon = new BlockPos(3, 2, 5);
        BlockPos mold = new BlockPos(6, 2, 3);
        helper.setBlock(pelicanVessel, BlockRegistry.PELICAN_VESSEL.get().defaultBlockState().setValue(PelicanVesselBlock.FACING, Direction.SOUTH));
        helper.setBlock(pelicanSiphon, BlockRegistry.PELICAN_SIPHON.get().defaultBlockState().setValue(PelicanSiphonBlock.FACING, Direction.SOUTH));
        helper.setBlock(new BlockPos(4, 2, 4), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(mold, BlockRegistry.COAGULATION_MOLD.get().defaultBlockState().setValue(CoagulationMoldBlock.FACING, Direction.NORTH));

        fuelHeater(helper, rig.heater, 5000);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 1));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 1));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 3));
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        rescan(helper, rig.chamber);

        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        var profile = controller.getCachedProfile(controller.getLastScan());
        helper.assertTrue(profile != null && profile.yieldUnits() == IncubationConstants.MAX_YIELD_UNITS,
                "Expected 100% yield with pelican + mold on REFINED heat, got " + (profile == null ? -1 : profile.yieldUnits()));

        for (int i = 0; i < 400; i++) {
            controller.tickServer();
            if (helper.getLevel().getBlockEntity(helper.absolutePos(rig.heater)) instanceof HeaterBlockEntity h) {
                h.tickServer();
            }
        }
        helper.assertTrue(countInCollector(helper, rig.collector, Items.IRON_INGOT) == 1,
                "Expected 1 iron ingot from 1 batch at 100%");
        helper.succeed();
    }

    // 4. Mold alone on REFINED heat yields 75% (2 batches = 1 item + 50% remainder)
    public static void moldAloneYield75Percent(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, true);
        BlockPos mold = new BlockPos(6, 2, 3);
        helper.setBlock(mold, BlockRegistry.COAGULATION_MOLD.get().defaultBlockState().setValue(CoagulationMoldBlock.FACING, Direction.NORTH));

        fuelHeater(helper, rig.heater, 5000);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 2));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 2));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 6));
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        rescan(helper, rig.chamber);

        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        var profile = controller.getCachedProfile(controller.getLastScan());
        helper.assertTrue(profile != null && profile.yieldUnits() == 600,
                "Expected 75% yield with mold alone on REFINED heat");

        for (int i = 0; i < 500; i++) {
            controller.tickServer();
            if (helper.getLevel().getBlockEntity(helper.absolutePos(rig.heater)) instanceof HeaterBlockEntity h) {
                h.tickServer();
            }
        }
        helper.assertTrue(countInCollector(helper, rig.collector, Items.IRON_INGOT) == 1,
                "Expected 1 iron ingot from 2 batches at 75%");
        helper.assertTrue(controller.getYieldRemainderUnits(Items.IRON_INGOT) == 400,
                "Expected 50% remainder after 2x75%");
        helper.succeed();
    }

    // 5. Duplicate sulfur aspect blocks machine
    public static void duplicateAspectBlocks(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        BlockPos reg2 = rig.pipe;
        helper.setBlock(reg2, BlockRegistry.SULFUR_REGULATOR.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.SOUTH));

        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 4));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 4));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 4));
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setAspect(helper, reg2, SulfurAspect.FIXATIVE);
        rescan(helper, rig.chamber);

        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        Component blocker = controller.getBlockerMessage(controller.getLastScan());
        helper.assertTrue(blocker != null && blocker.getString().toLowerCase().contains("duplicate"),
                "Expected duplicate aspect blocker, got: " + blocker);
        helper.succeed();
    }

    // 6. Center icon frame versus the rest of the block in all four facings + pointer wraparound
    public static void dialHitAreaAllRotationsAndWraparound(GameTestHelper helper) {
        BlockPos rel = new BlockPos(1, 1, 1);
        BlockPos abs = helper.absolutePos(rel);
        SulfurRegulatorBlock block = BlockRegistry.SULFUR_REGULATOR.get();
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockState state = block.defaultBlockState()
                    .setValue(SulfurRegulatorBlock.FACING, facing);
            Direction right = facing.getClockWise();
            Vec3 center = Vec3.atCenterOf(abs);
            Vec3 faceCenter = center.add(facing.getStepX() * 0.5, 0, facing.getStepZ() * 0.5);
            helper.assertTrue(block.isFrontHit(state, abs, new BlockHitResult(faceCenter, facing, abs, false)),
                    "Center of front face must count as front for facing " + facing);
            helper.assertTrue(block.isIconFrameHit(state, abs, new BlockHitResult(faceCenter, facing, abs, false)),
                    "Center hit must be inside the icon frame for facing " + facing);

            // Frame bounds are 5.5..10.5 px on both face axes: +/- 2.5 px = 0.15625 blocks around the center.
            Vec3 almostEdge = center.add(facing.getStepX() * 0.5 + right.getStepX() * 0.15, 0.15,
                    facing.getStepZ() * 0.5 + right.getStepZ() * 0.15);
            helper.assertTrue(block.isIconFrameHit(state, abs, new BlockHitResult(almostEdge, facing, abs, false)),
                    "Hit inside the 5.5..10.5 px frame must count as center frame for facing " + facing);

            Vec3 outsideSideways = center.add(facing.getStepX() * 0.5 + right.getStepX() * 0.2, 0,
                    facing.getStepZ() * 0.5 + right.getStepZ() * 0.2);
            helper.assertTrue(!block.isIconFrameHit(state, abs, new BlockHitResult(outsideSideways, facing, abs, false)),
                    "Hit beyond 2.5 px sideways must count as rest for facing " + facing);

            Vec3 outsideVertical = center.add(facing.getStepX() * 0.5, 0.2, facing.getStepZ() * 0.5);
            helper.assertTrue(!block.isIconFrameHit(state, abs, new BlockHitResult(outsideVertical, facing, abs, false)),
                    "Hit beyond 2.5 px vertically must count as rest for facing " + facing);

            Vec3 corner = center.add(facing.getStepX() * 0.375 + right.getStepX() * 0.49, 0.49,
                    facing.getStepZ() * 0.375 + right.getStepZ() * 0.49);
            helper.assertTrue(block.isFrontHit(state, abs, new BlockHitResult(corner, facing, abs, false)),
                    "Corner of front face must count as front for facing " + facing);
            helper.assertTrue(!block.isIconFrameHit(state, abs, new BlockHitResult(corner, facing, abs, false)),
                    "Corner of front face must count as rest for facing " + facing);

            Vec3 signTop = center.add(facing.getStepX() * 0.45, 0.15, facing.getStepZ() * 0.45);
            BlockHitResult signTopHit = new BlockHitResult(signTop, Direction.UP, abs, false);
            helper.assertTrue(block.isFrontHit(state, abs, signTopHit),
                    "Top edge of the sign must count as front for facing " + facing);
            helper.assertTrue(block.isIconFrameHit(state, abs, signTopHit),
                    "Top edge of the centre frame must count as center frame for facing " + facing);

            Vec3 back = center.add(facing.getStepX() * -0.5, 0, facing.getStepZ() * -0.5);
            BlockHitResult backHit = new BlockHitResult(back, facing.getOpposite(), abs, false);
            helper.assertTrue(!block.isFrontHit(state, abs, backHit),
                    "Back must NOT count as front for facing " + facing);
            helper.assertTrue(!block.isIconFrameHit(state, abs, backHit),
                    "Back must NOT count as centre frame for facing " + facing);

            Vec3 plateSide = center.add(facing.getStepX() * 0.3 + right.getStepX() * 0.5, 0,
                    facing.getStepZ() * 0.3 + right.getStepZ() * 0.5);
            BlockHitResult sideHit = new BlockHitResult(plateSide, right, abs, false);
            helper.assertTrue(!block.isFrontHit(state, abs, sideHit),
                    "Side of the plate must NOT count as front for facing " + facing);
            helper.assertTrue(!block.isIconFrameHit(state, abs, sideHit),
                    "Side of the plate must NOT count as centre frame for facing " + facing);
        }

        helper.setBlock(rel, block);
        var reg = (SulfurRegulatorBlockEntity) helper.getLevel().getBlockEntity(abs);
        helper.assertTrue(reg.selectableTypes().equals(List.of(SulfurAspect.values())),
                "Sulfur regulator must offer all principle sulfurs in aspect order from the tag, got " + reg.selectableTypes());
        helper.assertTrue(reg.getDial() == 1, "Initial dial should be 1");
        reg.cycleDial();
        helper.assertTrue(reg.getDial() == 2, "Dial should step to 2");
        reg.cycleDial();
        helper.assertTrue(reg.getDial() == 3, "Dial should step to 3");
        reg.cycleDial();
        helper.assertTrue(reg.getDial() == 4, "Dial should step to 4");
        reg.cycleDial();
        helper.assertTrue(reg.getDial() == 1, "Dial should wrap back to 1");
        helper.succeed();
    }

    // 7. Lock kept when empty, cleared by hand, and capability insert-only filtering
    public static void lockAndCapabilityFilter(GameTestHelper helper) {
        BlockPos rel = new BlockPos(1, 1, 1);
        BlockPos abs = helper.absolutePos(rel);
        helper.setBlock(rel, BlockRegistry.SALT_VESSEL.get());
        var sv = (SaltVesselBlockEntity) helper.getLevel().getBlockEntity(abs);
        var cap = helper.getLevel().getCapability(CapabilityRegistry.ITEM_HANDLER, abs, null);
        helper.assertTrue(cap != null, "Salt vessel should expose ITEM_HANDLER capability");

        // Reject non-principle
        try (var tx = Transaction.openRoot()) {
            int inserted = cap.insert(0, ItemResource.of(Items.DIRT), 1, tx);
            helper.assertTrue(inserted == 0, "Non-principle item must be rejected");
        }

        // Insert metallic salt -> locks
        try (var tx = Transaction.openRoot()) {
            int inserted = cap.insert(0, ItemResource.of(ItemRegistry.METALLIC_SALT.get()), 2, tx);
            helper.assertTrue(inserted == 2, "Should accept metallic salt");
            tx.commit();
        }
        helper.assertTrue(sv.getLocked() == SaltDomain.METALLIC, "Vessel should lock to METALLIC");

        // Insert-only: extract must return 0
        try (var tx = Transaction.openRoot()) {
            int extracted = cap.extract(0, ItemResource.of(ItemRegistry.METALLIC_SALT.get()), 1, tx);
            helper.assertTrue(extracted == 0, "Capability must be insert-only");
        }

        // Reject wrong salt domain while locked
        try (var tx = Transaction.openRoot()) {
            int inserted = cap.insert(0, ItemResource.of(ItemRegistry.VEGETAL_SALT.get()), 1, tx);
            helper.assertTrue(inserted == 0, "Wrong salt domain must be rejected");
        }

        // Player takes all out -> lock stays!
        ItemStack taken = sv.extractForPlayer();
        helper.assertTrue(taken.getCount() == 2 && sv.getStoredCount() == 0, "Should extract all 2 items");
        helper.assertTrue(sv.getLocked() == SaltDomain.METALLIC, "Lock must persist when empty");

        // Clearing lock on empty part works
        helper.assertTrue(sv.clearLockIfEmpty(), "Should clear lock when empty");
        helper.assertTrue(sv.getLocked() == null, "Lock should now be null");
        helper.succeed();
    }

    // 8. Tier gates: sublimated requires mercurial heater + flux coil with flux, pauses & resumes
    public static void sublimatedTierGateAndFluxPause(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, true);
        BlockPos coilPos = rig.chamber.north();
        helper.setBlock(coilPos, BlockRegistry.FLUX_COIL.get().defaultBlockState().setValue(FluxCoilBlock.FACING, Direction.SOUTH));
        fuelHeater(helper, rig.heater, 1000);

        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        var coil = (FluxCoilBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(coilPos));
        coil.mercuryFlux.set(0);

        // Verify flux consumption and pause when empty using a synthetic sublimated job
        IncubationSignature sig = IncubationSignature.of(SaltDomain.METALLIC, MercuryTier.SUBLIMATED, SulfurAspect.FIXATIVE, 3);
        IncubationJob job = new IncubationJob(sig, new ItemStack(Items.IRON_INGOT), 800, 0, 10, 0, List.of());

        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 1));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.SUBLIMATED_MERCURY.get(), 1));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 3));
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        setMercuryTier(helper, rig.mercurySelector, MercuryTier.SUBLIMATED);

        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        job.save(out.child("incubation"));
        controller.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), out.buildResult()));
        controller.rescan();

        // With 0 flux, job must NOT progress
        controller.tickServer();
        helper.assertTrue(controller.getIncubationJob().progress == 0.0, "Sublimated job must pause with 0 flux");

        // Refill flux -> consumes flux and progresses!
        coil.mercuryFlux.set(IncubationConstants.FLUX_COIL_CONSUMPTION_PER_TICK * 5);
        controller.tickServer();
        helper.assertTrue(controller.getIncubationJob().progress > 0.0, "Sublimated job must resume when flux refilled");
        helper.assertTrue(coil.mercuryFlux.getAmountAsInt() == IncubationConstants.FLUX_COIL_CONSUMPTION_PER_TICK * 4,
                "Expected flux coil to consume exact per-tick amount");
        helper.succeed();
    }

    // 9. Save/load mid-batch preserves progress and yield remainder
    public static void saveLoadMidBatchWithRemainder(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        IncubationSignature sig = IncubationSignature.of(SaltDomain.METALLIC, MercuryTier.CRUDE, SulfurAspect.FIXATIVE, 3);
        IncubationJob job = new IncubationJob(sig, new ItemStack(Items.IRON_INGOT), 600, 0, 20, 0,
                List.of(new ItemStack(ItemRegistry.METALLIC_SALT.get(), 1)));
        job.progress = 7.5;

        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        job.save(out.child("incubation"));
        CompoundTag saved = out.buildResult();

        IncubationPedestalBlockEntity loaded = new IncubationPedestalBlockEntity(helper.absolutePos(rig.chamber),
                helper.getBlockState(rig.chamber));
        loaded.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
        helper.assertTrue(loaded.getIncubationJob() != null, "Job should reload");
        helper.assertTrue(loaded.getIncubationJob().progress == 7.5, "Progress should persist across save/load");
        helper.assertTrue(loaded.getIncubationJob().yieldUnits == 600, "Yield units should persist");
        helper.assertTrue(loaded.getIncubationJob().consumed.size() == 1, "Consumed list should persist");
        helper.succeed();
    }

    private static void assertRegulatorHud(GameTestHelper helper, BlockPos regPos, boolean set, boolean expectDebugHint, String label) {
        BlockPos abs = helper.absolutePos(regPos);
        ApparatusHudSnapshot hud = ApparatusHudSnapshot.gather(helper.getLevel(), abs);
        String expectedStatusKey = set
                ? "theurgy.apparatus.incubation.hud.regulator"
                : "theurgy.apparatus.incubation.hud.regulator_unset";
        helper.assertTrue(hud.part().status().isPresent()
                        && expectedStatusKey.equals(translationKey(hud.part().status().get())),
                label + ": expected status key " + expectedStatusKey + ", got: " + hud.part().status());

        List<ApparatusInfoRow> rows = ApparatusHud.buildRows(hud, helper.getLevel(), abs, true);
        int statusIdx = -1;
        int firstHintIdx = -1;
        for (int i = 0; i < rows.size(); i++) {
            String key = translationKey(rows.get(i).text());
            if (expectedStatusKey.equals(key)) {
                statusIdx = i;
                helper.assertTrue(rows.get(i).color() == ApparatusInfoRow.TEXT_COLOR,
                        label + ": regulator status must use bright TEXT_COLOR");
            }
            if (firstHintIdx == -1 && rows.get(i).color() == ApparatusInfoRow.HINT_COLOR) {
                firstHintIdx = i;
            }
            helper.assertTrue(!"theurgy.apparatus.hud.debug_hint".equals(key),
                    label + ": regulator must not show generic debug_hint");
        }
        helper.assertTrue(statusIdx >= 0 && firstHintIdx == statusIdx + 1,
                label + ": regulator control hints must appear directly below status line");

        List<String> expectedHints = expectDebugHint
                ? List.of(
                        "theurgy.apparatus.incubation.hud.regulator_hint.set",
                        "theurgy.apparatus.incubation.hud.regulator_hint.dial",
                        "theurgy.apparatus.incubation.hud.regulator_hint.clear",
                        "theurgy.apparatus.incubation.hud.regulator_hint.debug"
                )
                : List.of(
                        "theurgy.apparatus.incubation.hud.regulator_hint.set",
                        "theurgy.apparatus.incubation.hud.regulator_hint.dial",
                        "theurgy.apparatus.incubation.hud.regulator_hint.clear"
                );
        List<String> actualHints = rows.stream()
                .filter(row -> row.color() == ApparatusInfoRow.HINT_COLOR)
                .map(row -> translationKey(row.text()))
                .toList();
        helper.assertTrue(actualHints.equals(expectedHints),
                label + ": expected hint keys " + expectedHints + ", got: " + actualHints);
    }

    // 10. HUD & diagnostics keys resolve properly
    public static void hudAndDiagnostics(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 12));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 8));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 37));
        rescan(helper, rig.chamber);

        // Valid: unset and set
        assertRegulatorHud(helper, rig.regulator, false, false, "valid unset");
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 2);
        rescan(helper, rig.chamber);
        assertRegulatorHud(helper, rig.regulator, true, false, "valid set");

        ApparatusHudSnapshot regHud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(rig.regulator));
        String regText = regHud.part().status().get().getString();
        helper.assertTrue(regText.contains("2") && !regText.contains("37"),
                "Regulator HUD should show dial without stored count, got: " + regText);

        // Salt and mercury regulators use their own HUD labels and hint keys
        BlockPos saltRegAbs = helper.absolutePos(rig.saltSelector);
        ApparatusHudSnapshot saltRegHud = ApparatusHudSnapshot.gather(helper.getLevel(), saltRegAbs);
        helper.assertTrue(saltRegHud.part().status().isPresent()
                        && "theurgy.apparatus.incubation.hud.salt_selector".equals(translationKey(saltRegHud.part().status().get())),
                "Salt regulator HUD must use the salt regulator status key");
        List<String> saltHintKeys = ApparatusHud.buildRows(saltRegHud, helper.getLevel(), saltRegAbs, true).stream()
                .filter(row -> row.color() == ApparatusInfoRow.HINT_COLOR)
                .map(row -> translationKey(row.text()))
                .toList();
        helper.assertTrue(saltHintKeys.equals(List.of(
                        "theurgy.apparatus.incubation.hud.salt_selector_hint.cycle",
                        "theurgy.apparatus.incubation.hud.salt_selector_hint.clear")),
                "Salt selector HUD hints mismatch: " + saltHintKeys);
        setSaltDomain(helper, rig.saltSelector, null);
        ApparatusHudSnapshot saltUnsetHud = ApparatusHudSnapshot.gather(helper.getLevel(), saltRegAbs);
        helper.assertTrue(saltUnsetHud.part().status().isPresent()
                        && "theurgy.apparatus.incubation.hud.salt_selector_unset".equals(translationKey(saltUnsetHud.part().status().get())),
                "Unset salt regulator HUD must use the unset salt key");
        setSaltDomain(helper, rig.saltSelector, SaltDomain.METALLIC);
        BlockPos mercuryRegAbs = helper.absolutePos(rig.mercurySelector);
        ApparatusHudSnapshot mercuryRegHud = ApparatusHudSnapshot.gather(helper.getLevel(), mercuryRegAbs);
        helper.assertTrue(mercuryRegHud.part().status().isPresent()
                        && "theurgy.apparatus.incubation.hud.mercury_selector".equals(translationKey(mercuryRegHud.part().status().get())),
                "Mercury selector HUD must use the mercury selector status key");
        List<String> mercuryHintKeys = ApparatusHud.buildRows(mercuryRegHud, helper.getLevel(), mercuryRegAbs, true).stream()
                .filter(row -> row.color() == ApparatusInfoRow.HINT_COLOR)
                .map(row -> translationKey(row.text()))
                .toList();
        helper.assertTrue(mercuryHintKeys.equals(List.of(
                        "theurgy.apparatus.incubation.hud.mercury_selector_hint.cycle",
                        "theurgy.apparatus.incubation.hud.mercury_selector_hint.clear")),
                "Mercury selector HUD hints mismatch: " + mercuryHintKeys);

        // Sulfur vessel (non-regulator) keeps stored count and neutral status color
        ApparatusHudSnapshot sulfurHud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(rig.sulfur));
        helper.assertTrue(sulfurHud.part().status().isPresent() && sulfurHud.part().status().get().getString().contains("37"),
                "Sulfur vessel HUD should show stored count 37, got: " + sulfurHud.part().status());
        List<ApparatusInfoRow> sulfurRows = ApparatusHud.buildRows(sulfurHud, helper.getLevel(), helper.absolutePos(rig.sulfur), true);
        helper.assertTrue(sulfurRows.stream().anyMatch(row -> row.color() == ApparatusInfoRow.NEUTRAL_COLOR
                        && "theurgy.apparatus.incubation.hud.vessel".equals(translationKey(row.text()))),
                "Non-regulator vessel status must stay in NEUTRAL_COLOR");

        // Invalid machine: remove collector -> set and unset regulators still show setting + debug hint
        BlockState savedCollector = helper.getBlockState(rig.collector);
        helper.setBlock(rig.collector, Blocks.AIR);
        rescan(helper, rig.chamber);
        assertRegulatorHud(helper, rig.regulator, true, true, "invalid set");
        setAspect(helper, rig.regulator, null);
        assertRegulatorHud(helper, rig.regulator, false, true, "invalid unset");
        // Non-regulator in invalid machine still keeps generic debug_hint
        ApparatusHudSnapshot invalidSulfurHud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(rig.sulfur));
        List<ApparatusInfoRow> invalidSulfurRows = ApparatusHud.buildRows(invalidSulfurHud, helper.getLevel(), helper.absolutePos(rig.sulfur), true);
        helper.assertTrue(invalidSulfurRows.stream().anyMatch(row -> "theurgy.apparatus.hud.debug_hint".equals(translationKey(row.text()))),
                "Non-regulator in invalid machine must keep generic debug_hint");
        helper.setBlock(rig.collector, savedCollector);
        rescan(helper, rig.chamber);

        // Unconnected standalone regulator: unset and set
        BlockPos loneReg = new BlockPos(1, 2, 1);
        helper.setBlock(loneReg, BlockRegistry.SULFUR_REGULATOR.get());
        assertRegulatorHud(helper, loneReg, false, true, "unconnected unset");
        setAspect(helper, loneReg, SulfurAspect.FIXATIVE);
        setDial(helper, loneReg, 3);
        assertRegulatorHud(helper, loneReg, true, true, "unconnected set");

        List<Component> diag = ApparatusDiagnostics.describe(helper.getLevel(), helper.absolutePos(rig.chamber));
        helper.assertTrue(!diag.isEmpty(), "Diagnostics should produce output lines");
        helper.succeed();
    }

    private static String translationKey(Component component) {
        return component != null && component.getContents() instanceof TranslatableContents tc ? tc.getKey() : "";
    }

    private static String translationArgKey(Component component, int index) {
        if (component != null && component.getContents() instanceof TranslatableContents tc
                && tc.getArgs().length > index && tc.getArgs()[index] instanceof Component arg) {
            return translationKey(arg);
        }
        return "";
    }

    private static void addPelicanPair(GameTestHelper helper, BlockPos vesselPos, BlockPos pipePos) {
        // Facing SOUTH: local EAST = world WEST (siphon), local SOUTH = world NORTH (pipe)
        BlockPos siphonPos = vesselPos.west();
        helper.setBlock(vesselPos, BlockRegistry.PELICAN_VESSEL.get().defaultBlockState().setValue(PelicanVesselBlock.FACING, Direction.SOUTH));
        helper.setBlock(siphonPos, BlockRegistry.PELICAN_SIPHON.get().defaultBlockState().setValue(PelicanSiphonBlock.FACING, Direction.SOUTH));
        helper.setBlock(pipePos, BlockRegistry.BRASS_PIPE.get());
    }

    private static void tickRig(GameTestHelper helper, Rig rig, int ticks) {
        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        for (int i = 0; i < ticks; i++) {
            controller.tickServer();
            var hbe = helper.getLevel().getBlockEntity(helper.absolutePos(rig.heater));
            if (hbe instanceof HeaterBlockEntity h) {
                h.tickServer();
            } else if (hbe instanceof MercurialHeaterBlockEntity mh) {
                mh.tickServer();
            }
        }
    }

    // 11. Refined tier gate: plain heater blocked, mercurial heater OK (real gold_ingot recipe)
    public static void refinedTierGate(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        BlockPos reg2 = rig.regulator.east();
        helper.setBlock(reg2, BlockRegistry.SULFUR_REGULATOR.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.SOUTH));
        fuelHeater(helper, rig.heater, 16);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 1));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.REFINED_MERCURY.get(), 1));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 1));
        BlockPos s2 = rig.sulfur.east();
        helper.setBlock(s2, BlockRegistry.SULFUR_VESSEL.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.SOUTH));
        helper.setBlock(rig.pipe.east().east().east(), BlockRegistry.BRASS_PIPE.get());
        insertInto(helper, s2, new ItemStack(ItemRegistry.SOLAR_SULFUR.get(), 2));
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 1);
        setAspect(helper, reg2, SulfurAspect.SOLAR);
        setDial(helper, reg2, 2);
        setMercuryTier(helper, rig.mercurySelector, MercuryTier.REFINED);
        rescan(helper, rig.chamber);

        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        Component blocker = controller.getBlockerMessage(controller.getLastScan());
        helper.assertTrue("theurgy.apparatus.incubation.blocked.needs_heat_tier".equals(translationKey(blocker)),
                "Expected needs_heat_tier on plain heater, got: " + translationKey(blocker));

        // Swap to mercurial heater with flux -> clears refined gate
        helper.setBlock(rig.heater, BlockRegistry.MERCURIAL_HEATER.get());
        fuelHeater(helper, rig.heater, 500);
        rescan(helper, rig.chamber);
        Component blocker2 = controller.getBlockerMessage(controller.getLastScan());
        helper.assertTrue(!"theurgy.apparatus.incubation.blocked.needs_heat_tier".equals(translationKey(blocker2)),
                "Mercurial heater should satisfy refined tier gate, got: " + translationKey(blocker2));
        helper.succeed();
    }

    // 12. Sublimated gate requirements: no mercurial heater, no coil, wrong-facing coil, and resume/finish (real diamond recipe)
    public static void sublimatedGateRequirements(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        BlockPos reg2 = rig.regulator.east();
        helper.setBlock(reg2, BlockRegistry.SULFUR_REGULATOR.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.SOUTH));
        fuelHeater(helper, rig.heater, 16);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.CRYSTALLINE_SALT.get(), 1));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.SUBLIMATED_MERCURY.get(), 1));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 2));
        BlockPos s2 = rig.sulfur.east();
        helper.setBlock(s2, BlockRegistry.SULFUR_VESSEL.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.SOUTH));
        helper.setBlock(rig.pipe.east().east().east(), BlockRegistry.BRASS_PIPE.get());
        insertInto(helper, s2, new ItemStack(ItemRegistry.VITREOUS_SULFUR.get(), 3));
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 2);
        setAspect(helper, reg2, SulfurAspect.VITREOUS);
        setDial(helper, reg2, 3);
        setSaltDomain(helper, rig.saltSelector, SaltDomain.CRYSTALLINE);
        setMercuryTier(helper, rig.mercurySelector, MercuryTier.SUBLIMATED);
        rescan(helper, rig.chamber);

        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        helper.assertTrue("theurgy.apparatus.incubation.blocked.needs_heat_tier".equals(
                translationKey(controller.getBlockerMessage(controller.getLastScan()))),
                "Sublimated on plain heater must report needs_heat_tier");

        helper.setBlock(rig.heater, BlockRegistry.MERCURIAL_HEATER.get());
        fuelHeater(helper, rig.heater, 500);
        rescan(helper, rig.chamber);
        helper.assertTrue("theurgy.apparatus.incubation.blocked.needs_flux_coil".equals(
                translationKey(controller.getBlockerMessage(controller.getLastScan()))),
                "Sublimated without coil must report needs_flux_coil");

        // Wrong facing coil (facing NORTH away from chamber)
        BlockPos coilPos = rig.chamber.north();
        helper.setBlock(coilPos, BlockRegistry.FLUX_COIL.get().defaultBlockState().setValue(FluxCoilBlock.FACING, Direction.NORTH));
        var coil = (FluxCoilBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(coilPos));
        coil.mercuryFlux.set(1000);
        rescan(helper, rig.chamber);
        helper.assertTrue("theurgy.apparatus.incubation.blocked.needs_flux_coil".equals(
                translationKey(controller.getBlockerMessage(controller.getLastScan()))),
                "Misaligned coil must report needs_flux_coil");

        // Rotate coil to face SOUTH (toward chamber) with 0 flux -> needs_flux
        helper.setBlock(coilPos, BlockRegistry.FLUX_COIL.get().defaultBlockState().setValue(FluxCoilBlock.FACING, Direction.SOUTH));
        coil = (FluxCoilBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(coilPos));
        coil.mercuryFlux.set(0);
        rescan(helper, rig.chamber);
        helper.assertTrue("theurgy.apparatus.incubation.blocked.needs_flux".equals(
                translationKey(controller.getBlockerMessage(controller.getLastScan()))),
                "Empty coil must report needs_flux");

        // Start a synthetic sublimated job, pause at 0 flux, refill and finish
        IncubationSignature sig = IncubationSignature.of(SaltDomain.METALLIC, MercuryTier.SUBLIMATED, SulfurAspect.FIXATIVE, 3);
        IncubationJob job = new IncubationJob(sig, new ItemStack(Items.IRON_INGOT), 800, 0, 5, 0, List.of());
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        job.save(out.child("incubation"));
        controller.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), out.buildResult()));
        controller.rescan();

        tickRig(helper, rig, 5);
        helper.assertTrue(controller.getIncubationJob() != null && controller.getIncubationJob().progress == 0.0,
                "Paused sublimated job must not advance with 0 flux");

        coil.mercuryFlux.set(500);
        tickRig(helper, rig, 10);
        helper.assertTrue(countInCollector(helper, rig.collector, Items.IRON_INGOT) == 1,
                "Refilled flux coil must let paused sublimated job finish");
        helper.succeed();
    }

    // 13. Pelican alone yields 75% (2 batches = 1 item + 50% remainder)
    public static void pelicanAloneYield75Percent(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        addPelicanPair(helper, new BlockPos(4, 2, 5), new BlockPos(4, 2, 4));
        fuelHeater(helper, rig.heater, 16);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 2));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 2));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 6));
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        rescan(helper, rig.chamber);

        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        var profile = controller.getCachedProfile(controller.getLastScan());
        helper.assertTrue(profile != null && profile.yieldUnits() == 600, "Expected 75% yield with pelican alone");

        tickRig(helper, rig, 500);
        helper.assertTrue(countInCollector(helper, rig.collector, Items.IRON_INGOT) == 1,
                "Expected 1 iron ingot from 2 batches at 75%");
        helper.assertTrue(controller.getYieldRemainderUnits(Items.IRON_INGOT) == 400,
                "Expected 50% remainder after 2x75%");
        helper.succeed();
    }

    // 14. Ratios are NOT reduced and order of aspects does not matter
    public static void ratiosNotReducedAndOrderIndependent(GameTestHelper helper) {
        IncubationSignature a = IncubationSignature.of(SaltDomain.METALLIC, MercuryTier.CRUDE,
                SulfurAspect.FERMENTATIVE, 2, SulfurAspect.FIXATIVE, 1);
        IncubationSignature b = IncubationSignature.of(SaltDomain.METALLIC, MercuryTier.CRUDE,
                SulfurAspect.FIXATIVE, 1, SulfurAspect.FERMENTATIVE, 2);
        IncubationSignature c = IncubationSignature.of(SaltDomain.METALLIC, MercuryTier.CRUDE,
                SulfurAspect.FERMENTATIVE, 4, SulfurAspect.FIXATIVE, 2);
        helper.assertTrue(a.equals(b) && a.hashCode() == b.hashCode(), "Aspect order must not matter");
        helper.assertTrue(!a.equals(c), "Ratios must NOT be reduced (2:1 != 4:2)");
        helper.succeed();
    }

    // 15. Changing dial and regulator types mid-batch does not affect the running batch
    public static void settingChangeMidBatch(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        fuelHeater(helper, rig.heater, 16);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 1));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 1));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 3));
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        rescan(helper, rig.chamber);

        tickRig(helper, rig, 5);
        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        helper.assertTrue(controller.getIncubationJob() != null, "Batch should be running");
        ItemStack originalResult = controller.getIncubationJob().result.copy();
        double progressBefore = controller.getIncubationJob().progress;

        // Change the sulfur dial, sulfur type, salt regulator and mercury regulator mid-batch
        setDial(helper, rig.regulator, 1);
        setAspect(helper, rig.regulator, SulfurAspect.SOLAR);
        setSaltDomain(helper, rig.saltSelector, SaltDomain.VEGETAL);
        setMercuryTier(helper, rig.mercurySelector, MercuryTier.REFINED);
        tickRig(helper, rig, 5);
        helper.assertTrue(controller.getIncubationJob() != null
                        && ItemStack.isSameItemSameComponents(controller.getIncubationJob().result, originalResult),
                "Turning any regulator mid-batch must keep the running batch result");
        helper.assertTrue(controller.getIncubationJob().progress > progressBefore,
                "Running batch must continue progressing after regulators turn");
        helper.succeed();
    }

    // 16. Two parallel towers with scarce ingredients: exact consumption, no duplication
    public static void parallelTowersNoDuplication(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        BlockPos h2 = new BlockPos(3, 1, 0);
        BlockPos c2 = h2.above();
        helper.setBlock(h2, BlockRegistry.HEATER.get());
        helper.setBlock(c2, BlockRegistry.INCUBATION_PEDESTAL.get().defaultBlockState()
                .setValue(IncubationPedestalBlock.FACING, Direction.NORTH));
        helper.setBlock(c2.above(), BlockRegistry.INCUBATION_CHAMBER.get().defaultBlockState()
                .setValue(IncubationChamberBlock.FACING, Direction.NORTH));
        helper.setBlock(new BlockPos(3, 2, 1), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(4, 2, 1), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(4, 2, 2), BlockRegistry.COLLECTOR.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.EAST));
        helper.setBlock(new BlockPos(2, 2, 1), BlockRegistry.BRASS_PIPE.get());

        fuelHeater(helper, rig.heater, 16);
        fuelHeater(helper, h2, 16);
        // Exactly enough for 1 batch!
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 1));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 1));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 3));
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        rescan(helper, rig.chamber);
        rescan(helper, c2);

        IncubationPedestalBlockEntity master = chamber(helper, rig.chamber).getMasterChamber();
        for (int i = 0; i < 10; i++) {
            master.tickServer();
            ((HeaterBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(rig.heater))).tickServer();
            ((HeaterBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(h2))).tickServer();
        }
        int running = (chamber(helper, rig.chamber).getIncubationJob() != null ? 1 : 0)
                + (chamber(helper, c2).getIncubationJob() != null ? 1 : 0);
        helper.assertTrue(running == 1, "Scarce ingredients must start exactly 1 batch across 2 towers, got " + running);
        helper.succeed();
    }

    // 17. Total stage throughput with 2 pelicans == StageSpeed.speedFactor(2) (not 2 * speedFactor(2))
    public static void stageThroughputTwoPelicans(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        addPelicanPair(helper, new BlockPos(4, 2, 5), new BlockPos(4, 2, 4));
        addPelicanPair(helper, new BlockPos(4, 2, 6), new BlockPos(5, 2, 6));
        helper.setBlock(new BlockPos(5, 2, 5), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(6, 2, 5), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(6, 2, 4), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(6, 2, 3), BlockRegistry.BRASS_PIPE.get());

        // Add second tower so both pelicans can start
        BlockPos h2 = new BlockPos(2, 1, 1);
        BlockPos c2 = h2.above();
        helper.setBlock(h2, BlockRegistry.HEATER.get());
        helper.setBlock(c2, BlockRegistry.INCUBATION_PEDESTAL.get().defaultBlockState()
                .setValue(IncubationPedestalBlock.FACING, Direction.NORTH));
        helper.setBlock(c2.above(), BlockRegistry.INCUBATION_CHAMBER.get().defaultBlockState()
                .setValue(IncubationChamberBlock.FACING, Direction.NORTH));
        helper.setBlock(new BlockPos(1, 2, 1), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(1, 2, 2), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(1, 2, 3), BlockRegistry.BRASS_PIPE.get());

        fuelHeater(helper, rig.heater, 16);
        fuelHeater(helper, h2, 16);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 2));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 2));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 6));
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        rescan(helper, rig.chamber);
        rescan(helper, c2);

        IncubationPedestalBlockEntity master = chamber(helper, rig.chamber).getMasterChamber();
        master.tickServer();
        helper.assertTrue(master.getConjunctionJobs().size() == 2,
                "Expected 2 active conjunction jobs, got " + master.getConjunctionJobs().size());
        double totalProgress = master.getConjunctionJobs().values().stream().mapToDouble(j -> j.progress).sum();
        double expected = StageSpeed.speedFactor(2);
        helper.assertTrue(Math.abs(totalProgress - expected) < 1e-6,
                "Expected total conjunction progress " + expected + " per tick with 2 pelicans, got " + totalProgress);
        helper.succeed();
    }

    // 18. Full collector stalls without losing items or remainder; resumes when cleared
    public static void fullCollectorStallAndResume(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        var collector = (CollectorBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(rig.collector));
        for (int i = 0; i < collector.output.size(); i++) {
            collector.output.set(i, ItemResource.of(Items.COBBLESTONE), 64);
        }

        fuelHeater(helper, rig.heater, 16);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 2));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 2));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 6));
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        rescan(helper, rig.chamber);

        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        // Put a done job that produces 1 whole iron ingot at 100%
        IncubationSignature sig = IncubationSignature.of(SaltDomain.METALLIC, MercuryTier.CRUDE, SulfurAspect.FIXATIVE, 3);
        IncubationJob job = new IncubationJob(sig, new ItemStack(Items.IRON_INGOT), 800, 0, 1, 0, List.of());
        job.done = true;
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        job.save(out.child("incubation"));
        controller.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), out.buildResult()));
        controller.rescan();

        tickRig(helper, rig, 5);
        helper.assertTrue(controller.getIncubationJob() != null && controller.getIncubationJob().done,
                "Full collector must stall and retain finished job");
        helper.assertTrue("theurgy.apparatus.incubation.blocked.collector_full".equals(
                translationKey(controller.getBlockerMessage(controller.getLastScan()))),
                "Expected collector_full blocker key");

        // Clear collector slot -> resumes and delivers
        collector.output.set(0, ItemResource.EMPTY, 0);
        // Clear vessel ingredients so a new batch doesn't immediately replace the delivered job
        ((SaltVesselBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(rig.salt))).inventory.set(0, ItemResource.EMPTY, 0);
        tickRig(helper, rig, 2);
        helper.assertTrue(countInCollector(helper, rig.collector, Items.IRON_INGOT) == 1,
                "Clearing collector must deliver stalled item");
        helper.assertTrue(controller.getIncubationJob() == null, "Job should clear after delivery");
        helper.succeed();
    }

    // 19. Real saveAdditional / loadAdditional round-trip incl. conjunctionJobs, coagulationJobs, yieldRemainders
    public static void saveLoadRealSerialization(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        IncubationSignature sig = IncubationSignature.of(SaltDomain.METALLIC, MercuryTier.CRUDE, SulfurAspect.FIXATIVE, 3);
        BlockPos conjPos = helper.absolutePos(new BlockPos(1, 2, 3));
        BlockPos coagPos = helper.absolutePos(new BlockPos(4, 5, 6));

        IncubationJob conjJob = new IncubationJob(sig, new ItemStack(Items.IRON_INGOT), 600, 10, 10, 10,
                List.of(new ItemStack(ItemRegistry.METALLIC_SALT.get(), 1)));
        conjJob.progress = 3.5;
        IncubationJob coagJob = new IncubationJob(sig, new ItemStack(Items.GOLD_INGOT), 800, 10, 10, 10,
                List.of(new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 1)));
        coagJob.progress = 4.25;
        IncubationJob towerJob = new IncubationJob(sig, new ItemStack(Items.NETHERITE_INGOT), 400, 4, 5, 6,
                List.of(new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 3)));
        towerJob.progress = 2.75;

        // Populate a detached block entity so the live controller in the world is not modified by the test.
        IncubationPedestalBlockEntity source = new IncubationPedestalBlockEntity(helper.absolutePos(rig.chamber),
                helper.getBlockState(rig.chamber));
        TagValueOutput towerOut = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        towerJob.save(towerOut.child("incubation"));
        source.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), towerOut.buildResult()));
        source.getConjunctionJobs().put(conjPos, conjJob);
        source.getCoagulationJobs().put(coagPos, coagJob);

        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        source.saveAdditional(out);
        CompoundTag tag = out.buildResult();

        IncubationPedestalBlockEntity loaded = new IncubationPedestalBlockEntity(helper.absolutePos(rig.chamber),
                helper.getBlockState(rig.chamber));
        loaded.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
        helper.assertTrue(loaded.getIncubationJob() != null, "Tower incubation job must round-trip");
        helper.assertTrue(loaded.getIncubationJob().progress == 2.75, "Tower job progress must round-trip");
        helper.assertTrue(loaded.getIncubationJob().result.is(Items.NETHERITE_INGOT)
                        && loaded.getIncubationJob().consumed.size() == 1,
                "Tower job result and consumed ingredients must round-trip");
        helper.assertTrue(loaded.getConjunctionJobs().size() == 1, "Conjunction job must round-trip");
        helper.assertTrue(loaded.getCoagulationJobs().size() == 1, "Coagulation job must round-trip");
        helper.assertTrue(loaded.getConjunctionJobs().get(conjPos).progress == 3.5, "Conjunction progress preserved");
        helper.assertTrue(loaded.getCoagulationJobs().get(coagPos).progress == 4.25, "Coagulation progress preserved");
        helper.succeed();
    }

    // 20. Invalid configurations: unset regulator, no matching recipe; multiple salt vessels are allowed now
    public static void invalidConfigurations(GameTestHelper helper) {
        // Multiple salt vessels are allowed (the salt regulator chooses the type)
        Rig rig = buildMinimalRig(helper, false);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 1));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 1));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 4));
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        BlockPos salt2 = new BlockPos(6, 2, 4);
        helper.setBlock(new BlockPos(6, 2, 3), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(salt2, BlockRegistry.SALT_VESSEL.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.SOUTH));
        rescan(helper, rig.chamber);
        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        helper.assertTrue(controller.getCachedProfile(controller.getLastScan()).configError() == null,
                "Multiple salt vessels must be allowed, got: "
                        + translationKey(controller.getCachedProfile(controller.getLastScan()).configError()));
        helper.setBlock(salt2, Blocks.AIR);

        // Unset sulfur regulator
        setAspect(helper, rig.regulator, null);
        rescan(helper, rig.chamber);
        helper.assertTrue("theurgy.apparatus.incubation.blocked.regulator_unset".equals(
                translationKey(controller.getBlockerMessage(controller.getLastScan()))),
                "Expected regulator_unset");

        // No matching recipe
        setAspect(helper, rig.regulator, SulfurAspect.UMBRAL);
        setDial(helper, rig.regulator, 4);
        rescan(helper, rig.chamber);
        helper.assertTrue("theurgy.apparatus.incubation.blocked.no_recipe".equals(
                translationKey(controller.getBlockerMessage(controller.getLastScan()))),
                "Expected no_recipe");

        helper.succeed();
    }

    // 21. Real player interactions: centre frame cycles aspect, elsewhere moves pointer, held items ignored, sneak clears
    public static void realPlayerInteractions(GameTestHelper helper) {
        BlockPos rel = new BlockPos(2, 2, 2);
        BlockPos abs = helper.absolutePos(rel);
        BlockState state = BlockRegistry.SULFUR_REGULATOR.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.NORTH);
        helper.setBlock(rel, state);
        var reg = (SulfurRegulatorBlockEntity) helper.getLevel().getBlockEntity(abs);

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack sulfur = new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 4);
        player.setItemInHand(InteractionHand.MAIN_HAND, sulfur);

        // Centre frame click cycles the sulfur aspects in tag order; held item is ignored and not consumed.
        Vec3 dialHitPos = Vec3.atCenterOf(abs).add(0, 0, -0.5);
        BlockHitResult dialHit = new BlockHitResult(dialHitPos, Direction.NORTH, abs, false);
        Vec3 offDialPos = Vec3.atCenterOf(abs).add(0.42, 0.42, -0.5);
        BlockHitResult offDialHit = new BlockHitResult(offDialPos, Direction.NORTH, abs, false);
        for (SulfurAspect expected : SulfurAspect.values()) {
            var result = state.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, dialHit);
            helper.assertTrue(result.consumesAction(), "Centre frame click must be consumed");
            helper.assertTrue(reg.getAspect() == expected,
                    "Centre frame click must cycle to " + expected + ", got " + reg.getAspect());
            helper.assertTrue(reg.getDial() == 1, "Cycling the aspect must keep the dial at 1");
            helper.assertTrue(player.getMainHandItem().getCount() == 4, "Cycling must NOT consume the held item");
        }
        state.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, dialHit);
        helper.assertTrue(reg.getAspect() == SulfurAspect.FERMENTATIVE, "Aspect cycle must wrap around to the first entry");
        helper.assertTrue(reg.getDial() == 1 && player.getMainHandItem().getCount() == 4,
                "Wrap-around click must keep the dial at 1 and not consume the held item");

        // Off-frame click moves the pointer (1..4) and does not change the aspect, also with an item held.
        for (int expectedDial : new int[]{2, 3, 4, 1}) {
            state.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, offDialHit);
            helper.assertTrue(reg.getDial() == expectedDial,
                    "Off-frame click must step dial to " + expectedDial + ", got " + reg.getDial());
            helper.assertTrue(reg.getAspect() == SulfurAspect.FERMENTATIVE,
                    "Off-frame click must not change the aspect");
        }

        // Held item is ignored even with a matching sulfur on the centre frame.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemRegistry.CALORIC_SULFUR.get(), 1));
        state.useWithoutItem(helper.getLevel(), player, dialHit);
        helper.assertTrue(reg.getAspect() == SulfurAspect.CALORIC,
                "Centre frame click must advance the aspect to CALORIC, got " + reg.getAspect());
        helper.assertTrue(reg.getDial() == 1, "Centre frame click must keep the dial");

        // Pointer still moves when no sulfur is set.
        player.setShiftKeyDown(true);
        state.useWithoutItem(helper.getLevel(), player, offDialHit);
        helper.assertTrue(reg.getAspect() == null, "Shift + click must clear the sulfur");
        player.setShiftKeyDown(false);
        state.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, offDialHit);
        helper.assertTrue(reg.getDial() == 2 && reg.getAspect() == null,
                "Off-frame click must move the pointer even when no sulfur is set");

        // Sneak + held item clears too (the click is forced to reach the block), without consuming the item.
        state.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, dialHit);
        helper.assertTrue(reg.getAspect() != null, "Setup click must set an aspect");
        int before = player.getMainHandItem().getCount();
        player.setShiftKeyDown(true);
        state.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, offDialHit);
        helper.assertTrue(reg.getAspect() == null, "Shift + held item must clear the sulfur");
        helper.assertTrue(player.getMainHandItem().getCount() == before, "Clearing must not consume the held item");

        // Shift + click again when unset -> succeeds (shows diagnostics) without crashing
        state.useItemOn(ItemStack.EMPTY, helper.getLevel(), player, InteractionHand.MAIN_HAND, offDialHit);
        helper.assertTrue(reg.getAspect() == null, "Unset regulator remains unset");
        helper.succeed();
    }

    // 22. Breaking chamber drops consumed ingredients once
    public static void breakingChamberDropsIngredients(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        IncubationSignature sig = IncubationSignature.of(SaltDomain.METALLIC, MercuryTier.CRUDE, SulfurAspect.FIXATIVE, 3);
        IncubationJob job = new IncubationJob(sig, new ItemStack(Items.IRON_INGOT), 800, 0, 20, 0,
                List.of(new ItemStack(ItemRegistry.METALLIC_SALT.get(), 1),
                        new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 3)));
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        job.save(out.child("incubation"));
        controller.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), out.buildResult()));

        controller.preRemoveSideEffects(helper.absolutePos(rig.chamber), helper.getBlockState(rig.chamber));
        helper.assertEntityPresent(EntityType.ITEM, rig.chamber);
        var items = helper.getEntities(EntityType.ITEM, rig.chamber, 2.0);
        int salts = 0;
        int sulfurs = 0;
        for (ItemEntity entity : items) {
            if (entity.getItem().is(ItemRegistry.METALLIC_SALT.get())) {
                salts += entity.getItem().getCount();
            } else if (entity.getItem().is(ItemRegistry.FIXATIVE_SULFUR.get())) {
                sulfurs += entity.getItem().getCount();
            }
        }
        helper.assertTrue(salts == 1 && sulfurs == 3,
                "Expected dropped 1 salt & 3 sulfur, got salt=" + salts + " sulfur=" + sulfurs);
        helper.succeed();
    }

    // 22a. The glass chamber only survives on top of a pedestal, never on a heater or a loose block
    public static void glassOnlyOnPedestal(GameTestHelper helper) {
        BlockPos pedestalPos = new BlockPos(3, 2, 2);
        helper.setBlock(pedestalPos, BlockRegistry.INCUBATION_PEDESTAL.get().defaultBlockState()
                .setValue(IncubationPedestalBlock.FACING, Direction.NORTH));
        BlockPos glassPos = pedestalPos.above();
        helper.setBlock(glassPos, BlockRegistry.INCUBATION_CHAMBER.get().defaultBlockState()
                .setValue(IncubationChamberBlock.FACING, Direction.NORTH));
        helper.assertTrue(helper.getBlockState(glassPos).canSurvive(helper.getLevel(), helper.absolutePos(glassPos)),
                "Glass chamber should survive on top of a pedestal");

        BlockPos loosePos = new BlockPos(6, 3, 6);
        helper.setBlock(loosePos.below(), Blocks.STONE);
        helper.setBlock(loosePos, BlockRegistry.INCUBATION_CHAMBER.get().defaultBlockState()
                .setValue(IncubationChamberBlock.FACING, Direction.NORTH));
        helper.assertTrue(!helper.getBlockState(loosePos).canSurvive(helper.getLevel(), helper.absolutePos(loosePos)),
                "Glass chamber must not survive on a plain block");

        BlockPos heaterTopPos = new BlockPos(9, 2, 6);
        helper.setBlock(heaterTopPos.below(), BlockRegistry.HEATER.get());
        helper.setBlock(heaterTopPos, BlockRegistry.INCUBATION_CHAMBER.get().defaultBlockState()
                .setValue(IncubationChamberBlock.FACING, Direction.NORTH));
        helper.assertTrue(!helper.getBlockState(heaterTopPos).canSurvive(helper.getLevel(), helper.absolutePos(heaterTopPos)),
                "Glass chamber must not survive directly on a heater");
        helper.succeed();
    }

    // 22b. Breaking the pedestal drops the glass chamber, which is removed with it
    public static void pedestalBreakDropsGlass(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        BlockPos glassPos = rig.chamber.above();
        helper.destroyBlock(rig.chamber);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(helper.getBlockState(glassPos).isAir(), "Glass chamber should be removed with its pedestal");
            int glass = 0;
            for (ItemEntity entity : helper.getEntities(EntityType.ITEM, glassPos, 2.0)) {
                if (entity.getItem().is(ItemRegistry.INCUBATION_CHAMBER.get())) {
                    glass += entity.getItem().getCount();
                }
            }
            helper.assertTrue(glass == 1, "Expected exactly 1 dropped incubation chamber glass, got " + glass);
            helper.succeed();
        });
    }

    // 22c. Without the glass on top, the pedestal does not run and keeps its ingredients
    public static void noProcessingWithoutGlass(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        helper.setBlock(rig.chamber.above(), Blocks.AIR);
        fuelHeater(helper, rig.heater, 16);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 2));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 2));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 6));
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        rescan(helper, rig.chamber);

        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        tickMachine(helper, rig, controller, 400);
        helper.assertTrue(controller.getIncubationJob() == null, "No job should start without the glass chamber");
        helper.assertTrue(countInCollector(helper, rig.collector, Items.IRON_INGOT) == 0,
                "Nothing should be produced without the glass chamber");
        var sv = (SaltVesselBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(rig.salt));
        helper.assertTrue(sv.getStoredCount() == 2, "Salt must stay in the vessel without the glass chamber");
        ApparatusNetwork scan = controller.getLastScan();
        helper.assertTrue(scan != null && controller.getBlockerMessage(scan) != null,
                "Expected a blocker hint for the missing glass chamber");
        helper.succeed();
    }

    // 22d. Taking the glass off pauses the running job, putting it back resumes it without loss or duplication
    public static void jobSurvivesGlassRemoval(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        BlockPos glassPos = rig.chamber.above();
        fuelHeater(helper, rig.heater, 16);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 2));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 2));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 6));
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        rescan(helper, rig.chamber);

        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        tickMachine(helper, rig, controller, 100);
        IncubationJob running = controller.getIncubationJob();
        helper.assertTrue(running != null && running.progress > 0, "Expected a running job before the glass is removed");
        double pausedAt = running.progress;

        helper.setBlock(glassPos, Blocks.AIR);
        rescan(helper, rig.chamber);
        tickMachine(helper, rig, controller, 200);
        helper.assertTrue(controller.getIncubationJob() == running, "The job should stay on the pedestal while the glass is off");
        helper.assertTrue(running.progress == pausedAt,
                "The job should pause while the glass is off, progress " + running.progress + " vs " + pausedAt);

        helper.setBlock(glassPos, BlockRegistry.INCUBATION_CHAMBER.get().defaultBlockState()
                .setValue(IncubationChamberBlock.FACING, Direction.NORTH));
        rescan(helper, rig.chamber);
        tickMachine(helper, rig, controller, 400);
        helper.assertTrue(countInCollector(helper, rig.collector, Items.IRON_INGOT) == 1,
                "Expected 1 iron ingot from 2 batches after the glass was put back, got "
                        + countInCollector(helper, rig.collector, Items.IRON_INGOT));
        var sv = (SaltVesselBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(rig.salt));
        var mv = (MercuryVesselBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(rig.mercury));
        var suv = (SulfurVesselBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(rig.sulfur));
        helper.assertTrue(sv.getStoredCount() == 0 && mv.getStoredCount() == 0 && suv.getStoredCount() == 0,
                "Expected exact consumption of 2 salt, 2 mercury, 6 sulfur across the pause");
        helper.succeed();
    }

    // 22f. A running job survives a save/reload and a glass removal/restore cycle without loss or duplication
    public static void jobSurvivesReloadAndGlassCycle(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        BlockPos glassPos = rig.chamber.above();
        fuelHeater(helper, rig.heater, 16);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 2));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 2));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 6));
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        rescan(helper, rig.chamber);

        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        tickMachine(helper, rig, controller, 40);
        IncubationJob running = controller.getIncubationJob();
        helper.assertTrue(running != null && running.progress > 0 && running.progress < running.incubationTicks,
                "Expected a running job before saving");
        double savedProgress = running.progress;

        // Save the block entity as the world save / chunk unload would.
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        controller.saveAdditional(out);
        CompoundTag saved = out.buildResult();

        // Take the glass off: the job must pause and stay on the pedestal.
        helper.setBlock(glassPos, Blocks.AIR);
        rescan(helper, rig.chamber);
        tickMachine(helper, rig, controller, 30);
        helper.assertTrue(controller.getIncubationJob() == running, "Job must stay on the pedestal while glass is off");
        helper.assertTrue(running.progress == savedProgress,
                "Job progress must pause while glass is off, got " + running.progress + " vs " + savedProgress);

        // Simulate chunk unload/reload by loading the saved tag back into the block entity.
        controller.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
        controller.rescan();
        IncubationJob reloaded = controller.getIncubationJob();
        helper.assertTrue(reloaded != null, "Job must reload from the saved block entity tag");
        helper.assertTrue(reloaded.progress == savedProgress,
                "Reloaded job must keep exact progress, got " + reloaded.progress + " vs " + savedProgress);
        helper.assertTrue(reloaded.consumed.size() == running.consumed.size(),
                "Reloaded job must keep its consumed ingredient list");
        helper.assertTrue(reloaded.result.is(Items.IRON_INGOT) && reloaded.yieldUnits == 400,
                "Reloaded job must keep result and yield units");

        // Glass is still off after the reload: the job stays paused.
        tickMachine(helper, rig, controller, 20);
        helper.assertTrue(controller.getIncubationJob() == reloaded && reloaded.progress == savedProgress,
                "Reloaded job must stay paused while glass is off");

        // Put the glass back: the job resumes and both batches finish exactly once.
        helper.setBlock(glassPos, BlockRegistry.INCUBATION_CHAMBER.get().defaultBlockState()
                .setValue(IncubationChamberBlock.FACING, Direction.NORTH));
        rescan(helper, rig.chamber);
        tickMachine(helper, rig, controller, 400);
        helper.assertTrue(countInCollector(helper, rig.collector, Items.IRON_INGOT) == 1,
                "Expected exactly 1 iron ingot from 2 batches at 50% yield, got "
                        + countInCollector(helper, rig.collector, Items.IRON_INGOT));
        helper.assertTrue(controller.getIncubationJob() == null, "Job must be cleared after finishing");
        var sv = (SaltVesselBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(rig.salt));
        var mv = (MercuryVesselBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(rig.mercury));
        var suv = (SulfurVesselBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(rig.sulfur));
        helper.assertTrue(sv.getStoredCount() == 0 && mv.getStoredCount() == 0 && suv.getStoredCount() == 0,
                "Expected exact consumption of 2 salt, 2 mercury, 6 sulfur across save/reload");
        helper.assertTrue(controller.getYieldRemainder(Items.IRON_INGOT) == 0,
                "Expected no leftover yield remainder after two 50% batches, got "
                        + controller.getYieldRemainder(Items.IRON_INGOT));
        int droppedGlass = 0;
        int droppedIngredients = 0;
        for (ItemEntity entity : helper.getEntities(EntityType.ITEM, glassPos, 4.0)) {
            if (entity.getItem().is(ItemRegistry.INCUBATION_CHAMBER.get())) {
                droppedGlass += entity.getItem().getCount();
            } else if (entity.getItem().is(ItemRegistry.METALLIC_SALT.get())
                    || entity.getItem().is(ItemRegistry.CRUDE_MERCURY.get())
                    || entity.getItem().is(ItemRegistry.FIXATIVE_SULFUR.get())) {
                droppedIngredients += entity.getItem().getCount();
            }
        }
        helper.assertTrue(droppedGlass == 0 && droppedIngredients == 0,
                "No glass or ingredient may be duplicated on the ground, got glass=" + droppedGlass
                        + " ingredients=" + droppedIngredients);
        helper.succeed();
    }

    // 22e. Pedestal and glass collision shapes meet seamlessly, and ray tracing has no hole at the seam
    public static void pedestalAndChamberShapes(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        BlockPos pedestalPos = rig.chamber;
        BlockPos chamberPos = pedestalPos.above();
        ServerLevel level = helper.getLevel();
        BlockPos pedestalAbs = helper.absolutePos(pedestalPos);
        BlockPos chamberAbs = helper.absolutePos(chamberPos);

        BlockState pedestalState = helper.getBlockState(pedestalPos);
        BlockState chamberState = helper.getBlockState(chamberPos);

        VoxelShape pedestalCollision = pedestalState.getCollisionShape(level, pedestalAbs);
        VoxelShape pedestalSelection = pedestalState.getShape(level, pedestalAbs);
        VoxelShape chamberCollision = chamberState.getCollisionShape(level, chamberAbs);

        helper.assertTrue(Math.abs(pedestalCollision.min(Direction.Axis.Y)) < 1.0e-6
                        && Math.abs(pedestalCollision.max(Direction.Axis.Y) - 11.0 / 16.0) < 1.0e-6,
                "Pedestal collision shape must fit its model from 0 to 11/16, got " + pedestalCollision.bounds());
        helper.assertTrue(Math.abs(pedestalSelection.max(Direction.Axis.Y) - 1.0) < 1.0e-6,
                "Pedestal selection shape with glass must cover the glass base down to the seam, got " + pedestalSelection.bounds());
        helper.assertTrue(Math.abs(chamberCollision.min(Direction.Axis.Y) + 5.0 / 16.0) < 1.0e-6
                        && Math.abs(chamberCollision.max(Direction.Axis.Y) - 15.8 / 16.0) < 1.0e-6,
                "Glass collision shape must span its model from -5/16 to 15.8/16, got " + chamberCollision.bounds());
        helper.assertTrue(pedestalAbs.getY() + pedestalCollision.max(Direction.Axis.Y)
                        == chamberAbs.getY() + chamberCollision.min(Direction.Axis.Y),
                "Pedestal and glass collision shapes must meet without a gap");

        // A small entity entirely inside the pedestal block space must still collide with the glass shape reaching down.
        AABB seamBox = new AABB(pedestalAbs.getX() + 0.3, pedestalAbs.getY() + 0.70, pedestalAbs.getZ() + 0.3,
                pedestalAbs.getX() + 0.7, pedestalAbs.getY() + 0.75, pedestalAbs.getZ() + 0.7);
        boolean foundGlass = false;
        for (VoxelShape shape : level.getBlockCollisions(null, seamBox)) {
            if (shape.min(Direction.Axis.Y) < pedestalAbs.getY() + 0.75 && shape.max(Direction.Axis.Y) > pedestalAbs.getY() + 1.0) {
                foundGlass = true;
            }
        }
        helper.assertTrue(foundGlass, "Entity collision below the glass block must pick up the glass shape reaching into the pedestal space");

        // Ray tracing only visits blocks the ray passes through: at pedestal height the glass model lives in the
        // pedestal's block space, so the pedestal's selection shape must catch the ray when glass is on top.
        Vec3 from = new Vec3(pedestalAbs.getX() + 0.5, pedestalAbs.getY() + 0.8, pedestalAbs.getZ() - 1.0);
        Vec3 to = new Vec3(pedestalAbs.getX() + 0.5, pedestalAbs.getY() + 0.8, pedestalAbs.getZ() + 0.5);
        BlockHitResult hitWithGlass = level.clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, CollisionContext.empty()));
        helper.assertTrue(hitWithGlass.getType() == HitResult.Type.BLOCK && hitWithGlass.getBlockPos().equals(pedestalAbs),
                "Ray at the glass base must hit the pedestal instead of passing through, got " + hitWithGlass);

        Vec3 sideFrom = new Vec3(chamberAbs.getX() + 0.5, chamberAbs.getY() + 0.5, chamberAbs.getZ() - 1.0);
        Vec3 sideTo = new Vec3(chamberAbs.getX() + 0.5, chamberAbs.getY() + 0.5, chamberAbs.getZ() + 0.5);
        BlockHitResult hitGlassSide = level.clip(new ClipContext(sideFrom, sideTo, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, CollisionContext.empty()));
        helper.assertTrue(hitGlassSide.getType() == HitResult.Type.BLOCK && hitGlassSide.getBlockPos().equals(chamberAbs),
                "Ray at glass height must hit the glass block, got " + hitGlassSide.getType() + " at " + hitGlassSide.getBlockPos());

        // Without glass the pedestal keeps its own model shape for collision and selection, and nothing blocks the ray above it.
        helper.setBlock(chamberPos, Blocks.AIR);
        BlockState barePedestalState = helper.getBlockState(pedestalPos);
        VoxelShape bareCollision = barePedestalState.getCollisionShape(level, pedestalAbs);
        VoxelShape bareSelection = barePedestalState.getShape(level, pedestalAbs);
        helper.assertTrue(Math.abs(bareCollision.max(Direction.Axis.Y) - 11.0 / 16.0) < 1.0e-6
                        && Math.abs(bareSelection.max(Direction.Axis.Y) - 11.0 / 16.0) < 1.0e-6,
                "Pedestal without glass must keep a shape fitting its own model, got collision " + bareCollision.bounds()
                        + " selection " + bareSelection.bounds());
        BlockHitResult hitWithoutGlass = level.clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, CollisionContext.empty()));
        helper.assertTrue(hitWithoutGlass.getType() == HitResult.Type.MISS,
                "Without glass the space above the pedestal model must not be solid, got " + hitWithoutGlass);
        helper.succeed();
    }

    // 23. Active bellows speed up their tower
    public static void bellowsSpeedsUpTower(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        BlockPos bellowsPos = rig.heater.east();
        helper.setBlock(bellowsPos, BlockRegistry.BELLOWS.get().defaultBlockState()
                .setValue(BellowsBlock.FACING, Direction.WEST));
        BlockPos bellowsPulley = MotionTestSupport.pulley(helper, bellowsPos, Direction.NORTH);

        // Separate mercurial engine driving the bellows along z=1 (parallel N-facing pulleys)
        BlockPos pedestalPos = new BlockPos(7, 1, 2);
        BlockPos enginePos = pedestalPos.above();
        helper.setBlock(pedestalPos, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get().defaultBlockState()
                .setValue(MercurialEnginePedestalBlock.FACING, Direction.EAST));
        helper.setBlock(enginePos, BlockRegistry.MERCURIAL_ENGINE.get());
        ((MercurialEnginePedestalBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pedestalPos)))
                .mercuryFlux.set(20000);
        BlockPos enginePulley = MotionTestSupport.pulley(helper, enginePos, Direction.NORTH);

        fuelHeater(helper, rig.heater, 16);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 1));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 1));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 3));
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        rescan(helper, rig.chamber);

        helper.runAfterDelay(2, () -> {
            MotionTestSupport.ensureBelt(helper, enginePulley, bellowsPulley);
        });
        helper.runAfterDelay(25, () -> {
            IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
            var heater = (HeaterBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(rig.heater));
            double power = heater.getBellowsPower();
            helper.assertTrue(power > 0.0, "Active bellows should provide positive bellows power to heater, got " + power);
            IncubationJob job = controller.getIncubationJob();
            helper.assertTrue(job != null, "Job should be incubating");
            double expectedMin = StageSpeed.speedFactor(1 + power);
            double prevProgress = job.progress;
            controller.tickServer();
            double delta = job.progress - prevProgress;
            helper.assertTrue(delta > 1.0 && Math.abs(delta - expectedMin) < 1e-4,
                    "Bellows-boosted tower should progress at " + expectedMin + "/tick, got " + delta);
            helper.succeed();
        });
    }

    // 24. Breaking a mold mid-batch drops consumed items exactly once
    public static void breakingMoldMidBatchDropsOnce(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        BlockPos moldPos = new BlockPos(5, 2, 3);
        helper.setBlock(moldPos, BlockRegistry.COAGULATION_MOLD.get().defaultBlockState()
                .setValue(CoagulationMoldBlock.FACING, Direction.NORTH));
        rescan(helper, rig.chamber);

        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        IncubationSignature sig = IncubationSignature.of(SaltDomain.METALLIC, MercuryTier.CRUDE, SulfurAspect.FIXATIVE, 3);
        IncubationJob job = new IncubationJob(sig, new ItemStack(Items.IRON_INGOT), 600, 0, 20, 40,
                List.of(new ItemStack(ItemRegistry.METALLIC_SALT.get(), 1),
                        new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 1),
                        new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 3)));
        controller.getCoagulationJobs().put(helper.absolutePos(moldPos), job);

        helper.destroyBlock(moldPos);
        controller.rescan();
        controller.tickServer();
        // Ticking again must NOT double-drop
        controller.tickServer();

        var items = helper.getEntities(EntityType.ITEM, moldPos, 2.5);
        int salts = 0, mercuries = 0, sulfurs = 0;
        for (ItemEntity entity : items) {
            if (entity.getItem().is(ItemRegistry.METALLIC_SALT.get())) {
                salts += entity.getItem().getCount();
            } else if (entity.getItem().is(ItemRegistry.CRUDE_MERCURY.get())) {
                mercuries += entity.getItem().getCount();
            } else if (entity.getItem().is(ItemRegistry.FIXATIVE_SULFUR.get())) {
                sulfurs += entity.getItem().getCount();
            }
        }
        helper.assertTrue(controller.getCoagulationJobs().isEmpty(), "Orphaned coagulation job must be removed");
        helper.assertTrue(salts == 1 && mercuries == 1 && sulfurs == 3,
                "Expected exact single drop (1 salt, 1 mercury, 3 sulfur), got salt=" + salts
                        + " mercury=" + mercuries + " sulfur=" + sulfurs);
        helper.succeed();
    }

    // 25. Breaking a pelican mid-batch drops consumed items exactly once
    public static void breakingPelicanMidBatchDropsOnce(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        BlockPos pelicanVessel = new BlockPos(4, 2, 5);
        addPelicanPair(helper, pelicanVessel, new BlockPos(4, 2, 4));
        rescan(helper, rig.chamber);

        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        IncubationSignature sig = IncubationSignature.of(SaltDomain.METALLIC, MercuryTier.CRUDE, SulfurAspect.FIXATIVE, 3);
        IncubationJob job = new IncubationJob(sig, new ItemStack(Items.IRON_INGOT), 600, 40, 20, 0,
                List.of(new ItemStack(ItemRegistry.METALLIC_SALT.get(), 1),
                        new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 1),
                        new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 3)));
        controller.getConjunctionJobs().put(helper.absolutePos(pelicanVessel), job);

        helper.destroyBlock(pelicanVessel);
        controller.rescan();
        controller.tickServer();
        // Ticking again must NOT double-drop
        controller.tickServer();

        var items = helper.getEntities(EntityType.ITEM, pelicanVessel, 2.5);
        int salts = 0, mercuries = 0, sulfurs = 0;
        for (ItemEntity entity : items) {
            if (entity.getItem().is(ItemRegistry.METALLIC_SALT.get())) {
                salts += entity.getItem().getCount();
            } else if (entity.getItem().is(ItemRegistry.CRUDE_MERCURY.get())) {
                mercuries += entity.getItem().getCount();
            } else if (entity.getItem().is(ItemRegistry.FIXATIVE_SULFUR.get())) {
                sulfurs += entity.getItem().getCount();
            }
        }
        helper.assertTrue(controller.getConjunctionJobs().isEmpty(), "Orphaned conjunction job must be removed");
        helper.assertTrue(salts == 1 && mercuries == 1 && sulfurs == 3,
                "Expected exact single drop (1 salt, 1 mercury, 3 sulfur), got salt=" + salts
                        + " mercury=" + mercuries + " sulfur=" + sulfurs);
        helper.succeed();
    }

    // 26. Breaking a vessel mid-batch drops its stored contents exactly once
    public static void breakingVesselMidBatchDropsOnce(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 7));
        rescan(helper, rig.chamber);

        helper.destroyBlock(rig.salt);
        var items = helper.getEntities(EntityType.ITEM, rig.salt, 2.0);
        int salts = 0;
        for (ItemEntity entity : items) {
            if (entity.getItem().is(ItemRegistry.METALLIC_SALT.get())) {
                salts += entity.getItem().getCount();
            }
        }
        helper.assertTrue(salts == 7, "Breaking salt vessel must drop all 7 stored salts exactly once, got " + salts);
        helper.succeed();
    }

    // 27. Breaking master chamber with a second tower hands over without loss or duplication beyond documented drop
    public static void breakingMasterHandsOverToSecondTower(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        // Second tower at (3,2,0) with heater below at (3,1,0) and pipe connecting to (3,2,1) -> collector/vessels
        BlockPos h2 = new BlockPos(3, 1, 0);
        BlockPos c2 = h2.above();
        helper.setBlock(h2, BlockRegistry.HEATER.get());
        helper.setBlock(c2, BlockRegistry.INCUBATION_PEDESTAL.get().defaultBlockState()
                .setValue(IncubationPedestalBlock.FACING, Direction.NORTH));
        helper.setBlock(c2.above(), BlockRegistry.INCUBATION_CHAMBER.get().defaultBlockState()
                .setValue(IncubationChamberBlock.FACING, Direction.NORTH));
        helper.setBlock(new BlockPos(3, 2, 1), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(4, 2, 1), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(4, 2, 2), BlockRegistry.COLLECTOR.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.EAST));
        helper.setBlock(new BlockPos(2, 2, 1), BlockRegistry.BRASS_PIPE.get());

        fuelHeater(helper, rig.heater, 16);
        fuelHeater(helper, h2, 16);
        // Exactly enough for 2 batches across the 2 towers
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 2));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 2));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 6));
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        rescan(helper, rig.chamber);
        rescan(helper, c2);

        IncubationPedestalBlockEntity first = chamber(helper, rig.chamber);
        IncubationPedestalBlockEntity second = chamber(helper, c2);
        IncubationPedestalBlockEntity master = first.getMasterChamber();
        helper.assertTrue(master != null, "Machine must elect a master");
        IncubationPedestalBlockEntity survivor = master == first ? second : first;
        BlockPos masterPos = master == first ? rig.chamber : c2;
        BlockPos survivorPos = master == first ? c2 : rig.chamber;
        BlockPos survivorHeaterPos = master == first ? h2 : rig.heater;

        // Tick a few times so both towers start incubating
        for (int i = 0; i < 5; i++) {
            master.tickServer();
            ((HeaterBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(rig.heater))).tickServer();
            ((HeaterBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(h2))).tickServer();
        }
        helper.assertTrue(master.getIncubationJob() != null && survivor.getIncubationJob() != null,
                "Both towers should have started incubating");

        // Break the master chamber -> drops master's in-flight batch (1 salt, 1 mercury, 3 sulfur)
        helper.destroyBlock(masterPos);
        var dropped = helper.getEntities(EntityType.ITEM, masterPos, 2.5);
        int droppedSalts = 0, droppedMercuries = 0, droppedSulfurs = 0;
        for (ItemEntity entity : dropped) {
            if (entity.getItem().is(ItemRegistry.METALLIC_SALT.get())) {
                droppedSalts += entity.getItem().getCount();
            } else if (entity.getItem().is(ItemRegistry.CRUDE_MERCURY.get())) {
                droppedMercuries += entity.getItem().getCount();
            } else if (entity.getItem().is(ItemRegistry.FIXATIVE_SULFUR.get())) {
                droppedSulfurs += entity.getItem().getCount();
            }
        }
        helper.assertTrue(droppedSalts == 1 && droppedMercuries == 1 && droppedSulfurs == 3,
                "Broken master must drop its 1 batch (1 salt, 1 mercury, 3 sulfur), got salt=" + droppedSalts
                        + " mercury=" + droppedMercuries + " sulfur=" + droppedSulfurs);

        // Survivor rescans, becomes master, and finishes its batch at 50% yield (remainder = 50, no extra item/loss)
        survivor.rescan();
        helper.assertTrue(survivor.isMaster(), "Surviving chamber should become the new master");
        helper.assertTrue(survivor.getIncubationJob() != null, "Surviving chamber must retain its own job");
        for (int i = 0; i < 200; i++) {
            survivor.tickServer();
            ((HeaterBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(survivorHeaterPos))).tickServer();
        }
        helper.assertTrue(survivor.getIncubationJob() == null, "Surviving batch should complete");
        helper.assertTrue(survivor.getYieldRemainderUnits(Items.IRON_INGOT) == 400,
                "Surviving batch at 50% yield should leave exactly 50% remainder, got "
                        + survivor.getYieldRemainderUnits(Items.IRON_INGOT));
        helper.assertTrue(countInCollector(helper, rig.collector, Items.IRON_INGOT) == 0
                        && countInCollector(helper, new BlockPos(4, 2, 2), Items.IRON_INGOT) == 0,
                "Single surviving 50% batch must not duplicate an iron ingot");
        helper.succeed();
    }

    // 28. Up to 3 sulfur regulators are allowed; salt and mercury regulators do not count; a 4th sulfur is rejected
    public static void moreThanThreeRegulatorsRejected(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 1));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 1));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 3));
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        helper.setBlock(new BlockPos(4, 2, 4), BlockRegistry.SULFUR_REGULATOR.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.EAST));
        helper.setBlock(new BlockPos(6, 2, 3), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(6, 2, 4), BlockRegistry.SULFUR_REGULATOR.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.EAST));
        rescan(helper, rig.chamber);
        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        helper.assertTrue(controller.evaluate(controller.getLastScan()).valid(),
                "Three sulfur regulators plus salt and mercury regulators must be a valid network");

        helper.setBlock(new BlockPos(6, 2, 2), BlockRegistry.SULFUR_REGULATOR.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.EAST));
        rescan(helper, rig.chamber);

        Component blocker = controller.getBlockerMessage(controller.getLastScan());
        helper.assertTrue("theurgy.apparatus.incubation.blocked.too_many_regulators".equals(translationKey(blocker)),
                "Expected too_many_regulators blocker with 4 sulfur regulators, got: " + translationKey(blocker));
        helper.succeed();
    }

    // 29. Regulator connects as a pipe on 5 sides and NOT on its front, in all 4 facings
    public static void regulatorConnectsFiveSidesNotFront(GameTestHelper helper) {
        BlockPos center = new BlockPos(2, 2, 2);
        for (Direction dir : Direction.values()) {
            helper.setBlock(center.relative(dir), BlockRegistry.BRASS_PIPE.get());
        }
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            helper.setBlock(center, BlockRegistry.SULFUR_REGULATOR.get().defaultBlockState()
                    .setValue(SulfurRegulatorBlock.FACING, facing));
            BlockState regState = helper.getBlockState(center);
            for (Direction dir : Direction.values()) {
                boolean expected = dir != facing;
                helper.assertTrue(ApparatusPipe.isConnected(regState, dir) == expected,
                        "Facing " + facing + " dir " + dir + " expected connected=" + expected);
                BlockState neighborState = helper.getBlockState(center.relative(dir));
                helper.assertTrue(ApparatusPipe.isConnected(neighborState, dir.getOpposite()) == expected,
                        "Neighbor of facing " + facing + " dir " + dir + " expected connected=" + expected);
            }
        }
        helper.succeed();
    }

    // 30. Regulator as the only link between two parts of the network + replacing a pipe reconnects
    public static void regulatorAsSoleLinkAndPipeReplace(GameTestHelper helper) {
        BlockPos west = new BlockPos(1, 2, 2);
        BlockPos mid = new BlockPos(2, 2, 2);
        BlockPos east = new BlockPos(3, 2, 2);
        helper.setBlock(west, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(mid, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(east, BlockRegistry.BRASS_PIPE.get());

        // Replace middle pipe with regulator facing north (east & west remain connected through it)
        helper.setBlock(mid, BlockRegistry.SULFUR_REGULATOR.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.NORTH));
        ApparatusNetwork net = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(west));
        helper.assertTrue(net.getPipes().contains(helper.absolutePos(east)),
                "East pipe must be reachable through regulator as sole link");
        helper.assertTrue(ApparatusPipe.isConnected(helper.getBlockState(west), Direction.EAST),
                "West pipe must stay connected after replacing middle pipe");
        helper.assertTrue(ApparatusPipe.isConnected(helper.getBlockState(east), Direction.WEST),
                "East pipe must stay connected after replacing middle pipe");
        helper.assertTrue(!ApparatusPipe.isConnected(helper.getBlockState(mid), Direction.NORTH),
                "Regulator must not connect on its front face");
        helper.succeed();
    }

    // 31. Two regulators placed side by side and back to back connect cleanly
    public static void adjacentRegulatorsConnect(GameTestHelper helper) {
        BlockPos a = new BlockPos(2, 2, 2);
        BlockPos b = new BlockPos(3, 2, 2);
        helper.setBlock(a, BlockRegistry.SULFUR_REGULATOR.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.NORTH));
        helper.setBlock(b, BlockRegistry.SULFUR_REGULATOR.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.NORTH));
        helper.assertTrue(ApparatusPipe.isConnected(helper.getBlockState(a), Direction.EAST)
                        && ApparatusPipe.isConnected(helper.getBlockState(b), Direction.WEST),
                "Side-by-side regulators must connect");

        BlockPos c = new BlockPos(2, 2, 3);
        helper.setBlock(c, BlockRegistry.SULFUR_REGULATOR.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.SOUTH));
        helper.assertTrue(ApparatusPipe.isConnected(helper.getBlockState(a), Direction.SOUTH)
                        && ApparatusPipe.isConnected(helper.getBlockState(c), Direction.NORTH),
                "Back-to-back regulators must connect");
        helper.succeed();
    }

    // 32. Parts taken across two sulfur vessels of the same aspect, exact consumption
    public static void sulfurSplitAcrossTwoVessels(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        BlockPos s2 = rig.sulfur.east();
        helper.setBlock(rig.pipe.east().east().east(), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(s2, BlockRegistry.SULFUR_VESSEL.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.SOUTH));

        fuelHeater(helper, rig.heater, 16);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 1));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 1));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 1));
        insertInto(helper, s2, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 2));
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        rescan(helper, rig.chamber);

        tickRig(helper, rig, 5);
        var v1 = (SulfurVesselBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(rig.sulfur));
        var v2 = (SulfurVesselBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(s2));
        helper.assertTrue(v1.getStoredCount() == 0 && v2.getStoredCount() == 0,
                "Expected exact consumption of 3 sulfur split across 2 vessels (1+2), got " + v1.getStoredCount() + "+" + v2.getStoredCount());
        helper.succeed();
    }

    // 33. Six stocked vessels (all aspects); idle vessels ignored; product switched by regulator alone
    public static void sixVesselsSwitchByRegulator(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        SulfurAspect[] aspects = SulfurAspect.values();
        // rig.sulfur holds FIXATIVE at pipe.east().east().south(); add 5 more sulfur vessels starting at basePipe.east(2)
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 8));
        BlockPos basePipe = rig.pipe.east().east();
        int col = 1;
        for (SulfurAspect aspect : aspects) {
            if (aspect == SulfurAspect.FIXATIVE) {
                continue;
            }
            BlockPos p = basePipe.east(col);
            BlockPos v = p.south();
            helper.setBlock(p, BlockRegistry.BRASS_PIPE.get());
            helper.setBlock(v, BlockRegistry.SULFUR_VESSEL.get().defaultBlockState()
                    .setValue(SulfurRegulatorBlock.FACING, Direction.SOUTH));
            Item sulfurItem = switch (aspect) {
                case FERMENTATIVE -> ItemRegistry.FERMENTATIVE_SULFUR.get();
                case CALORIC -> ItemRegistry.CALORIC_SULFUR.get();
                case SOLAR -> ItemRegistry.SOLAR_SULFUR.get();
                case VITREOUS -> ItemRegistry.VITREOUS_SULFUR.get();
                case UMBRAL -> ItemRegistry.UMBRAL_SULFUR.get();
                default -> ItemRegistry.FIXATIVE_SULFUR.get();
            };
            insertInto(helper, v, new ItemStack(sulfurItem, 8));
            col++;
        }

        fuelHeater(helper, rig.heater, 16);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 2));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 2));
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        rescan(helper, rig.chamber);

        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        Component blocker = controller.getBlockerMessage(controller.getLastScan());
        helper.assertTrue(blocker == null, "Idle sulfur vessels must not cause any error, got: " + blocker);
        tickRig(helper, rig, 5);
        helper.assertTrue(controller.getIncubationJob() != null, "Batch should start with 5 idle sulfur vessels");
        helper.succeed();
    }

    // 34. Missing sulfur vessel for dialed aspect reports clear blocker
    public static void missingSulfurVesselMessage(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 1));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 1));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.CALORIC_SULFUR.get(), 4));
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        rescan(helper, rig.chamber);

        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        Component blocker = controller.getBlockerMessage(controller.getLastScan());
        helper.assertTrue("theurgy.apparatus.incubation.blocked.no_sulfur_vessel".equals(translationKey(blocker)),
                "Expected no_sulfur_vessel blocker, got: " + translationKey(blocker));
        helper.assertTrue("principle.theurgy.sulfur.fixative".equals(translationArgKey(blocker, 0)),
                "no_sulfur_vessel must name the missing sulfur type");
        helper.succeed();
    }

    // 34a. Salt selector: tag order cycle with wrap, held items ignored, clear with empty hand and item, save/load
    public static void saltSelectorInteractionsAndPersistence(GameTestHelper helper) {
        BlockPos rel = new BlockPos(2, 2, 2);
        BlockPos abs = helper.absolutePos(rel);
        BlockState state = BlockRegistry.SALT_SELECTOR.get().defaultBlockState()
                .setValue(SaltSelectorBlock.FACING, Direction.NORTH);
        helper.setBlock(rel, state);
        SaltSelectorBlockEntity reg = (SaltSelectorBlockEntity) helper.getLevel().getBlockEntity(abs);

        helper.assertTrue(reg.getPrinciple() == null, "Salt selector starts unset");
        helper.assertTrue(reg.selectableTypes().equals(List.of(SaltDomain.values())),
                "Salt selector must offer all principle salts in domain order from the tag, got " + reg.selectableTypes());
        helper.assertTrue("theurgy.apparatus.incubation.hud.salt_selector_unset".equals(translationKey(reg.getHudLabel())),
                "Unset salt selector HUD label must name salt");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        // Held salt item is ignored: from unset, holding a STRATA salt still selects the first entry (VEGETAL).
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemRegistry.STRATA_SALT.get(), 3));
        BlockHitResult frontHit = new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0, -0.5), Direction.NORTH, abs, false);
        state.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, frontHit);
        helper.assertTrue(reg.getPrinciple() == SaltDomain.VEGETAL,
                "Held salt item must be ignored; first click on unset selector must select VEGETAL, got " + reg.getPrinciple());
        helper.assertTrue(player.getMainHandItem().getCount() == 3, "Cycling must not consume the held item");

        // Continue cycling through the tag order with wrap-around, using an unrelated held item.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE, 5));
        SaltDomain[] order = {SaltDomain.ANIMUS, SaltDomain.STRATA, SaltDomain.METALLIC,
                SaltDomain.CRYSTALLINE, SaltDomain.AETHERIC, SaltDomain.VEGETAL};
        for (SaltDomain expected : order) {
            state.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, frontHit);
            helper.assertTrue(reg.getPrinciple() == expected,
                    "Salt selector must cycle to " + expected + " from the tag order, got " + reg.getPrinciple());
        }
        helper.assertTrue(player.getMainHandItem().getCount() == 5, "Cycling must not consume an unrelated held item");
        helper.assertTrue("theurgy.apparatus.incubation.hud.salt_selector".equals(translationKey(reg.getHudLabel())),
                "Set salt selector HUD label must use the salt selector key");

        // Sneak + empty hand clears
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        state.useWithoutItem(helper.getLevel(), player, frontHit);
        helper.assertTrue(reg.getPrinciple() == null, "Shift + empty hand must clear the salt type");

        // Sneak + held salt item clears too (the click is forced to reach the block) without consuming it.
        player.setShiftKeyDown(false);
        state.useWithoutItem(helper.getLevel(), player, frontHit);
        helper.assertTrue(reg.getPrinciple() == SaltDomain.VEGETAL, "Setup click must set a salt");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemRegistry.AETHERIC_SALT.get(), 2));
        player.setShiftKeyDown(true);
        state.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, frontHit);
        helper.assertTrue(reg.getPrinciple() == null, "Shift + held salt must clear the salt type");
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "Clearing must not consume the held salt");
        // Sneak + click while unset shows diagnostics without crashing
        state.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, frontHit);
        helper.assertTrue(reg.getPrinciple() == null, "Unset selector remains unset");

        // Save/load round-trip
        reg.setType(SaltDomain.METALLIC);
        CompoundTag saved = reg.saveWithoutMetadata(helper.getLevel().registryAccess());
        SaltSelectorBlockEntity loaded = new SaltSelectorBlockEntity(abs, helper.getBlockState(rel));
        loaded.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
        helper.assertTrue(loaded.getPrinciple() == SaltDomain.METALLIC,
                "Salt selector type must round-trip");
        helper.succeed();
    }

    // 34b. Mercury selector: tag order cycle with wrap, held items ignored, clear with empty hand and item, save/load
    public static void mercurySelectorInteractionsAndPersistence(GameTestHelper helper) {
        BlockPos rel = new BlockPos(2, 2, 2);
        BlockPos abs = helper.absolutePos(rel);
        BlockState state = BlockRegistry.MERCURY_SELECTOR.get().defaultBlockState()
                .setValue(MercurySelectorBlock.FACING, Direction.NORTH);
        helper.setBlock(rel, state);
        MercurySelectorBlockEntity reg = (MercurySelectorBlockEntity) helper.getLevel().getBlockEntity(abs);

        helper.assertTrue(reg.getPrinciple() == null, "Mercury selector starts unset");
        helper.assertTrue(reg.selectableTypes().equals(List.of(MercuryTier.values())),
                "Mercury selector must offer all principle mercuries in tier order from the tag, got " + reg.selectableTypes());
        helper.assertTrue("theurgy.apparatus.incubation.hud.mercury_selector_unset".equals(translationKey(reg.getHudLabel())),
                "Unset mercury selector HUD label must name mercury");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        // Held mercury item is ignored: from unset, holding REFINED still selects the first entry (CRUDE).
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemRegistry.REFINED_MERCURY.get(), 2));
        BlockHitResult frontHit = new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0, -0.5), Direction.NORTH, abs, false);
        state.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, frontHit);
        helper.assertTrue(reg.getPrinciple() == MercuryTier.CRUDE,
                "Held mercury item must be ignored; first click on unset selector must select CRUDE, got " + reg.getPrinciple());
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "Cycling must not consume the held item");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE, 5));
        MercuryTier[] order = {MercuryTier.REFINED, MercuryTier.SUBLIMATED, MercuryTier.CRUDE};
        for (MercuryTier expected : order) {
            state.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, frontHit);
            helper.assertTrue(reg.getPrinciple() == expected,
                    "Mercury selector must cycle to " + expected + " from the tag order, got " + reg.getPrinciple());
        }
        helper.assertTrue("theurgy.apparatus.incubation.hud.mercury_selector".equals(translationKey(reg.getHudLabel())),
                "Set mercury selector HUD label must use the mercury selector key");

        // Sneak + empty clears
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        state.useWithoutItem(helper.getLevel(), player, frontHit);
        helper.assertTrue(reg.getPrinciple() == null, "Shift + empty hand must clear the mercury type");

        // Sneak + held mercury clears too without consuming it.
        player.setShiftKeyDown(false);
        state.useWithoutItem(helper.getLevel(), player, frontHit);
        helper.assertTrue(reg.getPrinciple() == MercuryTier.CRUDE, "Setup click must set a mercury tier");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemRegistry.SUBLIMATED_MERCURY.get(), 2));
        player.setShiftKeyDown(true);
        state.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, frontHit);
        helper.assertTrue(reg.getPrinciple() == null, "Shift + held mercury must clear the mercury type");
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "Clearing must not consume the held mercury");
        state.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, frontHit);
        helper.assertTrue(reg.getPrinciple() == null, "Unset selector remains unset");

        // Save/load round-trip
        reg.setType(MercuryTier.SUBLIMATED);
        CompoundTag saved = reg.saveWithoutMetadata(helper.getLevel().registryAccess());
        MercurySelectorBlockEntity loaded = new MercurySelectorBlockEntity(abs, helper.getBlockState(rel));
        loaded.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
        helper.assertTrue(loaded.getPrinciple() == MercuryTier.SUBLIMATED,
                "Mercury selector type must round-trip");
        helper.succeed();
    }

    // 34c. Missing, unset and duplicate salt/mercury/sulfur regulators report messages naming the regulator
    public static void missingUnsetDuplicateRegulatorMessages(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 1));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 1));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 3));
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        rescan(helper, rig.chamber);
        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);

        // Unset each regulator
        setSaltDomain(helper, rig.saltSelector, null);
        rescan(helper, rig.chamber);
        helper.assertTrue("theurgy.apparatus.incubation.blocked.salt_selector_unset".equals(
                translationKey(controller.getBlockerMessage(controller.getLastScan()))), "Expected salt_selector_unset");
        setSaltDomain(helper, rig.saltSelector, SaltDomain.METALLIC);

        setMercuryTier(helper, rig.mercurySelector, null);
        rescan(helper, rig.chamber);
        helper.assertTrue("theurgy.apparatus.incubation.blocked.mercury_selector_unset".equals(
                translationKey(controller.getBlockerMessage(controller.getLastScan()))), "Expected mercury_selector_unset");
        setMercuryTier(helper, rig.mercurySelector, MercuryTier.CRUDE);

        setAspect(helper, rig.regulator, null);
        rescan(helper, rig.chamber);
        helper.assertTrue("theurgy.apparatus.incubation.blocked.regulator_unset".equals(
                translationKey(controller.getBlockerMessage(controller.getLastScan()))), "Expected regulator_unset");
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);

        // Missing each regulator
        BlockState saltRegState = helper.getBlockState(rig.saltSelector);
        helper.setBlock(rig.saltSelector, Blocks.AIR);
        rescan(helper, rig.chamber);
        helper.assertTrue("theurgy.apparatus.incubation.blocked.missing_salt_selector".equals(
                translationKey(controller.getBlockerMessage(controller.getLastScan()))), "Expected missing_salt_selector");
        helper.setBlock(rig.saltSelector, saltRegState);
        setSaltDomain(helper, rig.saltSelector, SaltDomain.METALLIC);

        BlockState mercuryRegState = helper.getBlockState(rig.mercurySelector);
        helper.setBlock(rig.mercurySelector, Blocks.AIR);
        rescan(helper, rig.chamber);
        helper.assertTrue("theurgy.apparatus.incubation.blocked.missing_mercury_selector".equals(
                translationKey(controller.getBlockerMessage(controller.getLastScan()))), "Expected missing_mercury_selector");
        helper.setBlock(rig.mercurySelector, mercuryRegState);
        setMercuryTier(helper, rig.mercurySelector, MercuryTier.CRUDE);

        BlockState sulfurRegState = helper.getBlockState(rig.regulator);
        helper.setBlock(rig.regulator, Blocks.AIR);
        rescan(helper, rig.chamber);
        helper.assertTrue("theurgy.apparatus.incubation.blocked.no_regulators".equals(
                translationKey(controller.getBlockerMessage(controller.getLastScan()))), "Expected no_regulators");
        helper.setBlock(rig.regulator, sulfurRegState);
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);

        // Duplicate salt and mercury regulators
        BlockPos dupPipe = new BlockPos(6, 2, 3);
        BlockPos dupPos = new BlockPos(6, 2, 4);
        helper.setBlock(dupPipe, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(dupPos, BlockRegistry.SALT_SELECTOR.get().defaultBlockState()
                .setValue(SaltSelectorBlock.FACING, Direction.EAST));
        rescan(helper, rig.chamber);
        helper.assertTrue("theurgy.apparatus.incubation.blocked.too_many_salt_selectors".equals(
                translationKey(controller.getBlockerMessage(controller.getLastScan()))), "Expected too_many_salt_selectors");
        helper.setBlock(dupPos, BlockRegistry.MERCURY_SELECTOR.get().defaultBlockState()
                .setValue(MercurySelectorBlock.FACING, Direction.EAST));
        rescan(helper, rig.chamber);
        helper.assertTrue("theurgy.apparatus.incubation.blocked.too_many_mercury_selectors".equals(
                translationKey(controller.getBlockerMessage(controller.getLastScan()))), "Expected too_many_mercury_selectors");
        helper.succeed();
    }

    // 34d. Multiple salt and mercury vessels of different types: material comes from vessels holding the selected type
    public static void multipleVesselsSelectedByRegulators(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, true);
        fuelHeater(helper, rig.heater, 1000);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 2));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 2));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 4));

        // Extra salt vessel locked to STRATA
        helper.setBlock(new BlockPos(6, 2, 3), BlockRegistry.BRASS_PIPE.get());
        BlockPos strataVessel = new BlockPos(6, 2, 4);
        helper.setBlock(strataVessel, BlockRegistry.SALT_VESSEL.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.SOUTH));
        insertInto(helper, strataVessel, new ItemStack(ItemRegistry.STRATA_SALT.get(), 1));

        // Extra mercury vessel locked to REFINED, and solar vessel + second sulfur regulator for the refined recipe
        helper.setBlock(new BlockPos(7, 2, 3), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(8, 2, 3), BlockRegistry.BRASS_PIPE.get());
        BlockPos solarVessel = new BlockPos(7, 2, 4);
        helper.setBlock(solarVessel, BlockRegistry.SULFUR_VESSEL.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.SOUTH));
        insertInto(helper, solarVessel, new ItemStack(ItemRegistry.SOLAR_SULFUR.get(), 2));
        BlockPos refinedVessel = new BlockPos(8, 2, 4);
        helper.setBlock(refinedVessel, BlockRegistry.MERCURY_VESSEL.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.SOUTH));
        insertInto(helper, refinedVessel, new ItemStack(ItemRegistry.REFINED_MERCURY.get(), 1));

        // Batch 1: fixative 3 + metallic salt + crude mercury -> iron
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        rescan(helper, rig.chamber);
        tickRig(helper, rig, 1);
        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        helper.assertTrue(controller.getIncubationJob() != null
                        && controller.getIncubationJob().result.is(Items.IRON_INGOT),
                "Batch 1 should start iron ingot");
        helper.assertTrue(stored(helper, rig.salt) == 1 && stored(helper, strataVessel) == 1,
                "Batch 1 must only consume the selected metallic salt vessel");
        helper.assertTrue(stored(helper, rig.mercury) == 1 && stored(helper, refinedVessel) == 1,
                "Batch 1 must only consume the selected crude mercury vessel");
        helper.assertTrue(stored(helper, solarVessel) == 2, "Idle solar vessel must stay untouched");

        // Let batch 1 finish, then add a second sulfur regulator and turn the mercury regulator to REFINED
        tickRig(helper, rig, 200);
        helper.assertTrue(controller.getIncubationJob() == null, "Batch 1 should finish");
        BlockPos solarRegulator = new BlockPos(4, 2, 4);
        helper.setBlock(solarRegulator, BlockRegistry.SULFUR_REGULATOR.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.EAST));
        setAspect(helper, solarRegulator, SulfurAspect.SOLAR);
        setDial(helper, solarRegulator, 2);
        setMercuryTier(helper, rig.mercurySelector, MercuryTier.REFINED);
        setDial(helper, rig.regulator, 1);
        rescan(helper, rig.chamber);
        tickRig(helper, rig, 1);
        helper.assertTrue(controller.getIncubationJob() != null
                        && controller.getIncubationJob().result.is(Items.GOLD_INGOT),
                "Turning the mercury regulator to refined must switch to the gold recipe, blocker="
                        + translationKey(controller.getBlockerMessage(controller.getLastScan()))
                        + " signature=" + (controller.getCachedProfile(controller.getLastScan()).signature() == null
                        ? "null" : controller.getCachedProfile(controller.getLastScan()).signature().format()));
        helper.assertTrue(stored(helper, refinedVessel) == 0 && stored(helper, rig.mercury) == 1,
                "Batch 2 must consume mercury from the refined vessel, leaving crude untouched");
        helper.assertTrue(stored(helper, solarVessel) == 0 && stored(helper, strataVessel) == 1,
                "Batch 2 must consume solar and leave the unused strata vessel untouched");
        helper.assertTrue(stored(helper, rig.salt) == 0 && stored(helper, strataVessel) == 1,
                "Batch 2 must consume metallic salt and leave the unused strata vessel untouched");
        helper.succeed();
    }

    // 34e. Switching recipes by turning regulators only (same vessels, same contents)
    public static void switchingRecipeByRegulatorOnly(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.VEGETAL_SALT.get(), 1));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 1));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FERMENTATIVE_SULFUR.get(), 2));
        setSaltDomain(helper, rig.saltSelector, SaltDomain.VEGETAL);
        setMercuryTier(helper, rig.mercurySelector, MercuryTier.CRUDE);
        setAspect(helper, rig.regulator, SulfurAspect.FERMENTATIVE);
        setDial(helper, rig.regulator, 1);
        rescan(helper, rig.chamber);
        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        helper.assertTrue(controller.getCachedProfile(controller.getLastScan()).recipe() != null
                        && controller.getCachedProfile(controller.getLastScan()).recipe().value()
                        .getResultItem(helper.getLevel().registryAccess()).is(Items.OAK_LOG),
                "Vegetal crude fermentative 1 must resolve to oak log");
        setDial(helper, rig.regulator, 2);
        rescan(helper, rig.chamber);
        helper.assertTrue(controller.getCachedProfile(controller.getLastScan()).recipe() != null
                        && controller.getCachedProfile(controller.getLastScan()).recipe().value()
                        .getResultItem(helper.getLevel().registryAccess()).is(Items.APPLE),
                "Turning the sulfur dial to 2 must switch the recipe to apple without touching vessels");
        setSaltDomain(helper, rig.saltSelector, SaltDomain.ANIMUS);
        rescan(helper, rig.chamber);
        helper.assertTrue(controller.getCachedProfile(controller.getLastScan()).recipe() == null,
                "Turning the salt regulator to animus must change the signature to a missing recipe");
        helper.succeed();
    }

    // 34f. Selected salt type without a matching vessel names the missing salt type
    public static void noSaltVesselOfChosenType(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.STRATA_SALT.get(), 1));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 1));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 3));
        setSaltDomain(helper, rig.saltSelector, SaltDomain.METALLIC);
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        rescan(helper, rig.chamber);
        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        Component blocker = controller.getBlockerMessage(controller.getLastScan());
        helper.assertTrue("theurgy.apparatus.incubation.blocked.no_salt_vessel".equals(translationKey(blocker)),
                "Expected no_salt_vessel blocker, got: " + translationKey(blocker));
        helper.assertTrue("principle.theurgy.salt.metallic".equals(translationArgKey(blocker, 0)),
                "no_salt_vessel must name the missing salt domain");
        helper.succeed();
    }

    // 34g. Selected mercury type without a matching vessel names the missing mercury tier
    public static void noMercuryVesselOfChosenType(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 1));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.REFINED_MERCURY.get(), 1));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 3));
        setMercuryTier(helper, rig.mercurySelector, MercuryTier.CRUDE);
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        rescan(helper, rig.chamber);
        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        Component blocker = controller.getBlockerMessage(controller.getLastScan());
        helper.assertTrue("theurgy.apparatus.incubation.blocked.no_mercury_vessel".equals(translationKey(blocker)),
                "Expected no_mercury_vessel blocker, got: " + translationKey(blocker));
        helper.assertTrue("principle.theurgy.mercury.crude".equals(translationArgKey(blocker, 0)),
                "no_mercury_vessel must name the missing mercury tier");
        helper.succeed();
    }

    private static int stored(GameTestHelper helper, BlockPos pos) {
        var be = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        if (be instanceof SaltVesselBlockEntity vessel) {
            return vessel.getStoredCount();
        }
        if (be instanceof MercuryVesselBlockEntity vessel) {
            return vessel.getStoredCount();
        }
        if (be instanceof SulfurVesselBlockEntity vessel) {
            return vessel.getStoredCount();
        }
        return -1;
    }

    // 35. OKLab colour mix properties: single, two equal, order-independent, weighted, dominance, continuity
    public static void oklabColorMixProperties(GameTestHelper helper) {
        int red = 0xE04040;
        int blue = 0x3070E8;
        helper.assertTrue(PelicanVisual.mixOklabWeighted(new int[]{red}, new int[]{1}) == red,
                "Single colour mix must return the exact colour");
        int ab = PelicanVisual.mixOklabWeighted(new int[]{red, blue}, new int[]{1, 1});
        int ba = PelicanVisual.mixOklabWeighted(new int[]{blue, red}, new int[]{1, 1});
        helper.assertTrue(ab == ba, "Equal mix must be order-independent");
        int heavyRed = PelicanVisual.mixOklabWeighted(new int[]{red, blue}, new int[]{4, 1});
        int heavyBlue = PelicanVisual.mixOklabWeighted(new int[]{red, blue}, new int[]{1, 4});
        helper.assertTrue(heavyRed != heavyBlue && heavyRed != ab, "Weights must shift the mixed colour");
        helper.assertTrue(PelicanVisual.aspectLiquidColor(new int[]{red}, new int[]{3}, 0.5F) == red,
                "Single aspect pelican liquid must always return that aspect's colour");

        // Netherite recipe: caloric 2, fixative 2, umbral 3 (60-tick conjunction)
        int[] netheriteColors = {SulfurAspect.CALORIC.color(), SulfurAspect.FIXATIVE.color(), SulfurAspect.UMBRAL.color()};
        int[] netheriteWeights = {2, 2, 3};
        int expectedMix = PelicanVisual.mixOklabWeighted(netheriteColors, netheriteWeights);

        // End colour equals mix and holds from SETTLE_END to 1.0
        helper.assertTrue(PelicanVisual.aspectLiquidColor(netheriteColors, netheriteWeights, PelicanVisual.SETTLE_END) == expectedMix,
                "Colour at SETTLE_END must equal weighted mix");
        helper.assertTrue(PelicanVisual.aspectLiquidColor(netheriteColors, netheriteWeights, 1.0F) == expectedMix,
                "Colour at 1.0 must equal weighted mix");

        // Each aspect hits its pure colour while liquid is visible, with weight-proportional shares
        int[] pureCounts = new int[3];
        int prev = PelicanVisual.aspectLiquidColor(netheriteColors, netheriteWeights, 0.0F);
        int samples = 200;
        int maxStepDelta = 0;
        for (int s = 0; s <= samples; s++) {
            float p = s / (float) samples;
            int c = PelicanVisual.aspectLiquidColor(netheriteColors, netheriteWeights, p);
            for (int i = 0; i < 3; i++) {
                if (c == netheriteColors[i]) {
                    pureCounts[i]++;
                }
            }
            if (s > 0) {
                int dr = Math.abs(((c >> 16) & 0xFF) - ((prev >> 16) & 0xFF));
                int dg = Math.abs(((c >> 8) & 0xFF) - ((prev >> 8) & 0xFF));
                int db = Math.abs((c & 0xFF) - (prev & 0xFF));
                maxStepDelta = Math.max(maxStepDelta, Math.max(dr, Math.max(dg, db)));
            }
            prev = c;
        }
        helper.assertTrue(pureCounts[0] > 0 && pureCounts[1] > 0 && pureCounts[2] > 0,
                "Every aspect must appear at pure colour during drift");
        helper.assertTrue(pureCounts[2] > pureCounts[0] && pureCounts[2] > pureCounts[1],
                "Heavier aspect (umbral=3) must have a longer pure share than lighter aspects (2)");
        helper.assertTrue(maxStepDelta <= 25,
                "Colour drift must be continuous without jumps, max step delta=" + maxStepDelta);
        helper.succeed();
    }

    // 36. Pelican colour visual set, persisted across save/load, and cleared
    public static void pelicanColorVisualSaveLoadAndClear(GameTestHelper helper) {
        BlockPos rel = new BlockPos(2, 2, 2);
        helper.setBlock(rel, BlockRegistry.PELICAN_VESSEL.get().defaultBlockState()
                .setValue(PelicanVesselBlock.FACING, Direction.NORTH));
        var pelican = (PelicanVesselBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(rel));
        int[] colors = {SulfurAspect.CALORIC.color(), SulfurAspect.FIXATIVE.color()};
        int[] weights = {2, 3};
        pelican.applyColorVisualSnapshot(colors, weights, 5.0, 20, 1.0, true, false);
        helper.assertTrue(pelican.hasColorVisual(), "Color visual should be active");

        CompoundTag tag = pelican.saveWithoutMetadata(helper.getLevel().registryAccess());

        PelicanVesselBlockEntity loaded = new PelicanVesselBlockEntity(helper.absolutePos(rel), helper.getBlockState(rel));
        loaded.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
        helper.assertTrue(loaded.hasColorVisual() && loaded.getVisualColors().length == 2
                        && loaded.getVisualWeights()[0] == 2 && loaded.getVisualWeights()[1] == 3,
                "Color visual must round-trip across save/load");

        pelican.clearCirculation();
        helper.assertTrue(!pelican.hasColorVisual(), "clearCirculation must clear color visual");
        helper.succeed();
    }

    // 37. Old regulator NBT (locked + inventory) loads safely without crashing, preserves aspect, discards inventory
    public static void oldRegulatorNbtLoadsSafely(GameTestHelper helper) {
        BlockPos rel = new BlockPos(2, 2, 2);
        BlockPos abs = helper.absolutePos(rel);
        helper.setBlock(rel, BlockRegistry.SULFUR_REGULATOR.get());
        CompoundTag legacy = new CompoundTag();
        legacy.putString("locked", "fixative");
        legacy.putInt("dial", 3);
        legacy.put("inventory", new CompoundTag());
        var loaded = new SulfurRegulatorBlockEntity(abs, helper.getBlockState(rel));
        loaded.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), legacy));
        helper.assertTrue(loaded.getAspect() == SulfurAspect.FIXATIVE, "Legacy locked aspect must load as aspect");
        helper.assertTrue(loaded.getDial() == 3, "Legacy dial must load");
        helper.assertTrue(helper.getLevel().getCapability(CapabilityRegistry.ITEM_HANDLER, abs, null) == null,
                "Regulator must NOT expose an ITEM_HANDLER capability");
        helper.succeed();
    }

    // 38. Regression test: IncubationApparatusEntry generated texts have no bare '%' or stray trailing '\' before newlines
    public static void hermeticaIncubationTextClean(GameTestHelper helper) {
        try (InputStream stream = IncubationApparatusGameTests.class.getResourceAsStream("/assets/theurgy/lang/en_us.json")) {
            helper.assertTrue(stream != null, "en_us.json must be present on classpath");
            JsonObject enUs = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            String prefix = "book.theurgy.the_hermetica.apparatus.incubation_apparatus.";
            int checked = 0;
            for (Map.Entry<String, JsonElement> entry : enUs.entrySet()) {
                if (!entry.getKey().startsWith(prefix) || !entry.getKey().endsWith(".text")) {
                    continue;
                }
                checked++;
                String text = entry.getValue().getAsString();
                // Hard breaks only work between paragraphs; before a list item or an empty line the backslash is shown as is.
                helper.assertTrue(!STRAY_HARD_BREAK.matcher(text).find(),
                        entry.getKey() + " contains a hard break that is rendered as a literal backslash");
                // Every '%' in a translatable string must be escaped as '%%' so String.format never fails.
                String strippedEscaped = text.replace("%%", "");
                helper.assertTrue(!strippedEscaped.contains("%"),
                        entry.getKey() + " contains an unescaped '%' that breaks translation formatting: " + text);
            }
            helper.assertTrue(checked > 0, "Expected at least one incubation_apparatus book text entry");
        } catch (Exception e) {
            helper.fail("Failed to read en_us.json: " + e.getMessage());
        }
        helper.succeed();
    }

    private static Rig buildPelicanIronRig(GameTestHelper helper, int batches) {
        Rig rig = buildMinimalRig(helper, false);
        addPelicanPair(helper, new BlockPos(4, 2, 5), new BlockPos(4, 2, 4));
        fuelHeater(helper, rig.heater, 16);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), batches));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), batches));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 3 * batches));
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        rescan(helper, rig.chamber);
        return rig;
    }

    /** Replays what a client shows, using only the snapshots the server actually syncs. */
    private static final class PelicanClientReplay {
        private double syncedProgress = -1.0;
        private double syncedSpeed = -1.0;
        private long syncTick;
        private boolean showing;
        private int batches;
        private double maxError;
        private double lastDisplayed;
        private double lastStageTicks;
        private double firstDisplayedOfLastBatch;
        private int drains;
        private boolean wasDraining;

        private void sample(GameTestHelper helper, PelicanVesselBlockEntity pelican, IncubationJob job) {
            long now = helper.getLevel().getGameTime();
            boolean draining = pelican.hasColorDrain();
            if (draining && !this.wasDraining) {
                this.drains++;
                helper.assertTrue(pelican.getDrainColor() == SulfurAspect.FIXATIVE.color(), "Drain must keep the final colour");
                float endLevel = PelicanVisual.vesselLevelPx(this.lastStageTicks, (int) this.lastStageTicks, false);
                helper.assertTrue(Math.abs(pelican.getDrainLevelPx() - endLevel) < 0.01F, "Drain must start at the final level");
                helper.assertTrue(this.lastStageTicks - this.lastDisplayed <= 2.0,
                        "Client must have seen the stage finish, but stopped at " + this.lastDisplayed + "/" + this.lastStageTicks);
            }
            if (draining) {
                helper.assertTrue(now - pelican.getDrainStartTickForTicker() <= PelicanVisual.DRAIN_TICKS + 1, "Drain must expire");
            }
            this.wasDraining = draining;

            if (!pelican.hasColorVisual()) {
                this.showing = false;
                return;
            }
            boolean newBatch = !this.showing;
            if (newBatch || pelican.getVisualProgress() != this.syncedProgress || pelican.getVisualProgressPerTick() != this.syncedSpeed) {
                this.syncedProgress = pelican.getVisualProgress();
                this.syncedSpeed = pelican.getVisualProgressPerTick();
                this.syncTick = now;
            }
            this.showing = true;
            this.lastStageTicks = pelican.getVisualCirculationTicks();
            this.lastDisplayed = Math.min(this.lastStageTicks,
                    CondensationVisual.interpolatedProgress(this.syncedProgress, this.syncedSpeed, now - this.syncTick));
            if (newBatch) {
                this.batches++;
                this.firstDisplayedOfLastBatch = this.lastDisplayed;
            }
            if (job != null && !job.done) {
                this.maxError = Math.max(this.maxError, Math.abs(this.lastDisplayed - job.progress));
            }
        }
    }

    // 39. The client-side pelican progress follows the server for the whole stage, then drains, and the next batch starts from 0
    public static void pelicanClientProgressFollowsServer(GameTestHelper helper) {
        Rig rig = buildPelicanIronRig(helper, 2);
        BlockPos pelicanPos = helper.absolutePos(new BlockPos(4, 2, 5));
        var pelican = (PelicanVesselBlockEntity) helper.getLevel().getBlockEntity(pelicanPos);
        PelicanClientReplay replay = new PelicanClientReplay();
        for (int tick = 1; tick <= 220; tick++) {
            helper.runAtTickTime(tick, () -> replay.sample(helper, pelican, chamber(helper, rig.chamber).getConjunctionJobs().get(pelicanPos)));
        }
        helper.runAtTickTime(221, () -> {
            helper.assertTrue(replay.lastStageTicks > CondensationVisual.MAX_INTERPOLATION_TICKS,
                    "Stage must be longer than the interpolation cap to be a useful test, was " + replay.lastStageTicks);
            helper.assertTrue(replay.maxError <= 1.01, "Displayed progress must follow the server, max error " + replay.maxError);
            helper.assertTrue(replay.batches == 2 && replay.drains == 2,
                    "Expected 2 batches and 2 drains, got " + replay.batches + " and " + replay.drains);
            helper.assertTrue(replay.firstDisplayedOfLastBatch <= 2.0,
                    "Next batch must start from 0, started at " + replay.firstDisplayedOfLastBatch);
            helper.assertTrue(!pelican.hasColorVisual() && !pelican.isDraining(), "Pelican must be empty at the end");
            helper.succeed();
        });
    }

    // 40. A pelican cut off from the machine mid-batch does not keep showing liquid
    public static void pelicanCutOffClearsLiquid(GameTestHelper helper) {
        Rig rig = buildPelicanIronRig(helper, 1);
        tickRig(helper, rig, 5);
        var pelican = (PelicanVesselBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(4, 2, 5)));
        helper.assertTrue(pelican.hasColorVisual(), "Pelican must show the running batch");
        helper.setBlock(new BlockPos(4, 2, 4), Blocks.AIR);
        rescan(helper, rig.chamber);
        tickRig(helper, rig, 1);
        helper.assertTrue(!pelican.hasColorVisual() && !pelican.isDraining(), "Cut-off pelican must be empty");
        helper.succeed();
    }

    // --- Heat-dependent coagulation mold yield ---

    private static void addMold(GameTestHelper helper) {
        helper.setBlock(new BlockPos(6, 2, 3), BlockRegistry.COAGULATION_MOLD.get().defaultBlockState()
                .setValue(CoagulationMoldBlock.FACING, Direction.NORTH));
    }

    private static void setupIronPelicanMoldRig(GameTestHelper helper, Rig rig, boolean mercurialHeater, int batches) {
        addPelicanPair(helper, new BlockPos(4, 2, 5), new BlockPos(4, 2, 4));
        addMold(helper);
        fuelHeater(helper, rig.heater, mercurialHeater ? 20000 : 64);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), batches));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), batches));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 3 * batches));
        setSaltDomain(helper, rig.saltSelector, SaltDomain.METALLIC);
        setMercuryTier(helper, rig.mercurySelector, MercuryTier.CRUDE);
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        rescan(helper, rig.chamber);
    }

    private static String translationArgString(Component component, int index) {
        if (component != null && component.getContents() instanceof TranslatableContents tc
                && tc.getArgs().length > index && tc.getArgs()[index] instanceof String s) {
            return s;
        }
        return "";
    }

    // 41. Mold on CRUDE heat yields 87.5%: 8 batches = 7 items exactly, and the HUD shows 87.5 % plus the heat hint
    public static void moldCrudeHeatYields87Point5Percent(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        setupIronPelicanMoldRig(helper, rig, false, 8);
        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);

        var profile = controller.getCachedProfile(controller.getLastScan());
        helper.assertTrue(profile != null && profile.hasMold() && profile.yieldUnits(false) == 700
                        && profile.yieldUnits(true) == 800,
                "Crude mold yield should be 87.5% and refined mold yield 100%");
        helper.assertTrue(controller.getExpectedYieldUnits(profile, controller) == 700,
                "Expected yield on crude heat should be 700 units (87.5%)");

        ApparatusHudSnapshot hud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(rig.chamber));
        helper.assertTrue(hud.part().status().isPresent()
                        && "theurgy.apparatus.incubation.diagnostic.target".equals(translationKey(hud.part().status().get())),
                "Incubation HUD should show the target yield line, got " + hud.part().status());
        helper.assertTrue("87.5".equals(translationArgString(hud.part().status().get(), 1)),
                "Incubation HUD should show 87.5% yield on crude mold heat, got "
                        + translationArgString(hud.part().status().get(), 1));
        helper.assertTrue(hud.part().extra().isPresent()
                        && "theurgy.apparatus.incubation.hint.hotter_heat".equals(translationKey(hud.part().extra().get())),
                "Incubation HUD should show the hotter heat hint with a mold on crude heat");

        tickRig(helper, rig, 3000);
        helper.assertTrue(countInCollector(helper, rig.collector, Items.IRON_INGOT) == 7,
                "8 batches at 87.5% must make exactly 7 iron ingots, got "
                        + countInCollector(helper, rig.collector, Items.IRON_INGOT));
        helper.assertTrue(controller.getYieldRemainderUnits(Items.IRON_INGOT) == 0,
                "8 batches at 87.5% must leave no remainder");
        helper.succeed();
    }

    // 42. Mold on REFINED heat yields 100%: 4 batches (one ore's worth of sulfur) = 4 items exactly, no crude hint
    public static void moldRefinedHeatYields100Percent(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, true);
        setupIronPelicanMoldRig(helper, rig, true, 4);
        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);

        var profile = controller.getCachedProfile(controller.getLastScan());
        helper.assertTrue(controller.getExpectedYieldUnits(profile, controller) == 800,
                "Expected yield on REFINED heat should be 800 units (100%)");
        ApparatusHudSnapshot hud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(rig.chamber));
        helper.assertTrue("100".equals(translationArgString(hud.part().status().get(), 1)),
                "HUD should show 100% yield on REFINED heat, got "
                        + translationArgString(hud.part().status().get(), 1));
        helper.assertTrue(hud.part().extra().isEmpty(),
                "HUD must not show the crude-heat hint on REFINED heat");

        tickRig(helper, rig, 2500);
        helper.assertTrue(countInCollector(helper, rig.collector, Items.IRON_INGOT) == 4,
                "4 batches at 100% must make exactly 4 iron ingots, got "
                        + countInCollector(helper, rig.collector, Items.IRON_INGOT));
        helper.assertTrue(controller.getYieldRemainderUnits(Items.IRON_INGOT) == 0,
                "4 batches at 100% must leave no remainder");
        helper.succeed();
    }

    // 43. Pelican without mold yields 3x ore (4 batches = 3 iron ingots exactly) and never needs REFINED heat
    public static void exactTotalsThreeXIron(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        addPelicanPair(helper, new BlockPos(4, 2, 5), new BlockPos(4, 2, 4));
        fuelHeater(helper, rig.heater, 32);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 4));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 4));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 12));
        setSaltDomain(helper, rig.saltSelector, SaltDomain.METALLIC);
        setMercuryTier(helper, rig.mercurySelector, MercuryTier.CRUDE);
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        rescan(helper, rig.chamber);
        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);

        tickRig(helper, rig, 1500);
        helper.assertTrue(countInCollector(helper, rig.collector, Items.IRON_INGOT) == 3,
                "4 batches with pelican and no mold must make exactly 3 iron ingots, got "
                        + countInCollector(helper, rig.collector, Items.IRON_INGOT));
        helper.assertTrue(controller.getYieldRemainderUnits(Items.IRON_INGOT) == 0,
                "4 batches at 75% must leave no remainder");
        helper.succeed();
    }

    // 44. Mold without pelican follows the same rule: CRUDE heat gives 62.5% (8 batches = 5 ingots exactly)
    public static void moldWithoutPelicanCrudeYields62Point5Percent(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        addMold(helper);
        fuelHeater(helper, rig.heater, 64);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 8));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 8));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 24));
        setSaltDomain(helper, rig.saltSelector, SaltDomain.METALLIC);
        setMercuryTier(helper, rig.mercurySelector, MercuryTier.CRUDE);
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        rescan(helper, rig.chamber);
        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);

        var profile = controller.getCachedProfile(controller.getLastScan());
        helper.assertTrue(profile != null && profile.yieldUnits(false) == 500 && profile.yieldUnits(true) == 600,
                "Mold without pelican should be 62.5% on crude and 75% on refined heat");
        tickRig(helper, rig, 3000);
        helper.assertTrue(countInCollector(helper, rig.collector, Items.IRON_INGOT) == 5,
                "8 batches at 62.5% must make exactly 5 iron ingots, got "
                        + countInCollector(helper, rig.collector, Items.IRON_INGOT));
        helper.assertTrue(controller.getYieldRemainderUnits(Items.IRON_INGOT) == 0,
                "8 batches at 62.5% must leave no remainder");
        helper.succeed();
    }

    // 45. Gold always needs REFINED heat, so mold gives the full 4x (4 batches = 4 gold ingots exactly)
    public static void exactTotalsGoldFourXOnRefinedHeat(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, true);
        addPelicanPair(helper, new BlockPos(4, 2, 5), new BlockPos(4, 2, 4));
        BlockPos solarPipe = new BlockPos(6, 2, 3);
        BlockPos solarRegulator = new BlockPos(6, 2, 2);
        BlockPos solarVessel = new BlockPos(6, 2, 4);
        BlockPos mold = new BlockPos(7, 2, 3);
        helper.setBlock(solarPipe, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(mold, BlockRegistry.COAGULATION_MOLD.get().defaultBlockState()
                .setValue(CoagulationMoldBlock.FACING, Direction.NORTH));
        helper.setBlock(solarRegulator, BlockRegistry.SULFUR_REGULATOR.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.NORTH));
        helper.setBlock(solarVessel, BlockRegistry.SULFUR_VESSEL.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.SOUTH));

        fuelHeater(helper, rig.heater, 20000);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 4));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.REFINED_MERCURY.get(), 4));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 4));
        insertInto(helper, solarVessel, new ItemStack(ItemRegistry.SOLAR_SULFUR.get(), 8));
        setSaltDomain(helper, rig.saltSelector, SaltDomain.METALLIC);
        setMercuryTier(helper, rig.mercurySelector, MercuryTier.REFINED);
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 1);
        setAspect(helper, solarRegulator, SulfurAspect.SOLAR);
        setDial(helper, solarRegulator, 2);
        rescan(helper, rig.chamber);
        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);

        tickRig(helper, rig, 4000);
        helper.assertTrue(countInCollector(helper, rig.collector, Items.GOLD_INGOT) == 4,
                "4 gold batches at 100% on REFINED heat must make exactly 4 gold ingots, got "
                        + countInCollector(helper, rig.collector, Items.GOLD_INGOT));
        helper.assertTrue(controller.getYieldRemainderUnits(Items.GOLD_INGOT) == 0,
                "4 gold batches at 100% must leave no remainder");
        helper.succeed();
    }

    // 46. Heat dropping below REFINED once mid-batch permanently degrades the batch to the 87.5% tier
    public static void heatDropBelowRefinedDegradesBatch(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, true);
        setupIronPelicanMoldRig(helper, rig, true, 1);
        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);

        tickRig(helper, rig, 45);
        IncubationJob job = controller.getIncubationJob();
        helper.assertTrue(job != null && job.progress > 0, "Batch should be incubating on the tower");
        helper.assertTrue(job.heatTracked && job.refinedHeatHeld && job.yieldUnits == 800,
                "Refined batch should start on the full 100% tier");

        // Drop from REFINED to CRUDE heat by replacing the mercurial heater with a plain heater.
        helper.setBlock(rig.heater, BlockRegistry.HEATER.get());
        fuelHeater(helper, rig.heater, 16);
        rescan(helper, rig.chamber);
        tickRig(helper, rig, 5);
        helper.assertTrue(!job.refinedHeatHeld && job.yieldUnits == 700,
                "One working tick below REFINED heat must degrade the batch to 700 units, got "
                        + job.yieldUnits + " held=" + job.refinedHeatHeld);

        tickRig(helper, rig, 400);
        helper.assertTrue(countInCollector(helper, rig.collector, Items.IRON_INGOT) == 0,
                "One degraded 87.5% batch must not produce a whole item yet");
        helper.assertTrue(controller.getYieldRemainderUnits(Items.IRON_INGOT) == 700,
                "Degraded batch must leave exactly 700 units (87.5%) remainder, got "
                        + controller.getYieldRemainderUnits(Items.IRON_INGOT));
        helper.succeed();
    }

    // 47. Heat becoming REFINED only mid-batch still counts as a crude batch
    public static void heatBecomingRefinedMidBatchStillDegrades(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        setupIronPelicanMoldRig(helper, rig, false, 1);
        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);

        tickRig(helper, rig, 45);
        IncubationJob job = controller.getIncubationJob();
        helper.assertTrue(job != null && !job.refinedHeatHeld && job.yieldUnits == 700,
                "Crude working tick must degrade the batch to 700 units");

        helper.setBlock(rig.heater, BlockRegistry.MERCURIAL_HEATER.get());
        fuelHeater(helper, rig.heater, 5000);
        rescan(helper, rig.chamber);
        tickRig(helper, rig, 30);
        helper.assertTrue(!job.refinedHeatHeld && job.yieldUnits == 700,
                "Becoming REFINED mid-batch must not restore the full mold bonus");

        tickRig(helper, rig, 400);
        helper.assertTrue(controller.getYieldRemainderUnits(Items.IRON_INGOT) == 700,
                "Batch that started on crude heat must keep the 87.5% tier, got "
                        + controller.getYieldRemainderUnits(Items.IRON_INGOT));
        helper.succeed();
    }

    // 48. Heat-tracked state and yields survive save/load; old save data converts to fine units and keeps promises
    public static void heatStateSaveLoadAndOldSaveConversion(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        IncubationSignature sig = IncubationSignature.of(SaltDomain.METALLIC, MercuryTier.CRUDE, SulfurAspect.FIXATIVE, 3);
        var access = helper.getLevel().registryAccess();

        // New job: degraded state round-trips exactly.
        IncubationJob degraded = new IncubationJob(sig, new ItemStack(Items.IRON_INGOT), 800, 0, 20, 0,
                List.of(), true, true);
        helper.assertTrue(degraded.applyHeatTick(false) && degraded.yieldUnits == 700 && !degraded.refinedHeatHeld,
                "Crude tick should degrade new batch");
        degraded.progress = 6.25;
        TagValueOutput degradedOut = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, access);
        degraded.save(degradedOut);
        IncubationJob degradedLoaded = IncubationJob.load(TagValueInput.create(ProblemReporter.DISCARDING, access,
                degradedOut.buildResult()));
        helper.assertTrue(degradedLoaded != null && degradedLoaded.heatTracked && !degradedLoaded.refinedHeatHeld
                        && degradedLoaded.yieldUnits == 700 && degradedLoaded.progress == 6.25,
                "Heat-tracked degraded job state must persist across save/load");

        IncubationJob intact = new IncubationJob(sig, new ItemStack(Items.IRON_INGOT), 800, 0, 20, 0,
                List.of(), true, true);
        TagValueOutput intactOut = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, access);
        intact.save(intactOut);
        IncubationJob intactLoaded = IncubationJob.load(TagValueInput.create(ProblemReporter.DISCARDING, access,
                intactOut.buildResult()));
        helper.assertTrue(intactLoaded != null && intactLoaded.heatTracked && intactLoaded.refinedHeatHeld
                        && intactLoaded.yieldUnits == 800,
                "Heat-tracked intact job state must persist across save/load");

        // Old job NBT: whole-percent yield becomes fine units and is not heat-tracked (promised yield kept).
        TagValueOutput oldJobOut = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, access);
        oldJobOut.store("signature", IncubationSignature.CODEC, sig);
        oldJobOut.store("result", ItemStack.CODEC, new ItemStack(Items.IRON_INGOT));
        oldJobOut.putInt("yieldPercent", 100);
        oldJobOut.putInt("incubationTicks", 5);
        IncubationJob oldJob = IncubationJob.load(TagValueInput.create(ProblemReporter.DISCARDING, access,
                oldJobOut.buildResult()));
        helper.assertTrue(oldJob != null && oldJob.yieldUnits == 800 && !oldJob.heatTracked,
                "Old job yieldPercent 100 must convert to 800 units and stay fixed");
        helper.assertTrue(!oldJob.applyHeatTick(false) && oldJob.yieldUnits == 800,
                "Old running batch must keep its promised yield even on crude heat");

        // Old remainder map: integer percent becomes fine units, and the new save uses the unit map.
        IncubationPedestalBlockEntity detached = new IncubationPedestalBlockEntity(helper.absolutePos(rig.chamber),
                helper.getBlockState(rig.chamber));
        TagValueOutput oldRemainderOut = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, access);
        oldRemainderOut.store("yieldRemainders", Codec.unboundedMap(Identifier.CODEC, Codec.INT),
                Map.of(Identifier.fromNamespaceAndPath("minecraft", "iron_ingot"), 50));
        detached.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, access, oldRemainderOut.buildResult()));
        helper.assertTrue(detached.getYieldRemainderUnits(Items.IRON_INGOT) == 400,
                "Old 50% remainder must convert to 400 fine units, got "
                        + detached.getYieldRemainderUnits(Items.IRON_INGOT));

        TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, access);
        detached.saveAdditional(saved);
        IncubationPedestalBlockEntity reloaded = new IncubationPedestalBlockEntity(helper.absolutePos(rig.chamber),
                helper.getBlockState(rig.chamber));
        reloaded.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, access, saved.buildResult()));
        helper.assertTrue(reloaded.getYieldRemainderUnits(Items.IRON_INGOT) == 400,
                "Converted remainder must round-trip through the new unit save key");

        // Old running batch on the live machine finishes at its promised 100% on a crude heater.
        fuelHeater(helper, rig.heater, 16);
        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        TagValueOutput controllerOut = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, access);
        oldJob.progress = 0;
        oldJob.done = false;
        oldJob.save(controllerOut.child("incubation"));
        controller.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, access, controllerOut.buildResult()));
        controller.rescan();
        tickRig(helper, rig, 40);
        helper.assertTrue(countInCollector(helper, rig.collector, Items.IRON_INGOT) == 1,
                "Old save running batch at 100% must still deliver one iron ingot on crude heat");
        helper.succeed();
    }

    // 49. Simple plant and stone incubation recipes need only salts from the Calcination Kiln (no Digestion)
    private static ItemStack takeFromCollector(GameTestHelper helper, BlockPos collectorPos, Item item, int count) {
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(collectorPos)) instanceof CollectorBlockEntity collector)) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = ItemStack.EMPTY;
        for (int i = 0; i < collector.output.size() && taken.getCount() < count; i++) {
            ItemStack stack = ItemUtil.getStack(collector.output, i);
            if (!stack.is(item)) {
                continue;
            }
            int take = Math.min(count - taken.getCount(), stack.getCount());
            if (taken.isEmpty()) {
                taken = stack.copyWithCount(take);
            } else {
                taken.grow(take);
            }
            ItemStack remainder = stack.copyWithCount(stack.getCount() - take);
            collector.output.set(i, remainder.isEmpty() ? ItemResource.EMPTY : ItemResource.of(remainder), remainder.getCount());
        }
        return taken;
    }

    public static void simplePlantIncubationFromKilnSalt(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        fuelHeater(helper, rig.heater, 64);
        BlockPos kilnHeaterPos = new BlockPos(8, 1, 1);
        BlockPos kilnPos = new BlockPos(8, 2, 1);
        BlockPos kilnPipePos = new BlockPos(9, 2, 1);
        BlockPos kilnCollectorPos = new BlockPos(10, 2, 1);
        BlockPos tankPos = new BlockPos(9, 3, 1);
        BlockPos topPipePos = new BlockPos(10, 3, 1);
        BlockPos crystallizerPos = new BlockPos(11, 3, 1);
        helper.setBlock(kilnHeaterPos, BlockRegistry.HEATER.get());
        helper.setBlock(kilnPos, BlockRegistry.CALCINATION_KILN.get());
        helper.setBlock(kilnPipePos, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(kilnCollectorPos, BlockRegistry.COLLECTOR.get());
        helper.setBlock(tankPos, BlockRegistry.TANK.get());
        helper.setBlock(topPipePos, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(crystallizerPos, BlockRegistry.CRYSTALLIZER.get());
        fuelHeater(helper, kilnHeaterPos, 64);
        TankBlockEntity tank = helper.getBlockEntity(tankPos, TankBlockEntity.class);
        tank.tank.setFluid(new FluidStack(Fluids.WATER, 2000));
        CalcinationKilnBlockEntity kiln = helper.getBlockEntity(kilnPos, CalcinationKilnBlockEntity.class);
        kiln.rescan();
        kiln.input.set(0, ItemResource.of(new ItemStack(Items.OAK_LOG, 2)), 2);
        HeaterBlockEntity kilnHeater = helper.getBlockEntity(kilnHeaterPos, HeaterBlockEntity.class);
        for (int i = 0; i < 1000 && countInCollector(helper, kilnCollectorPos, ItemRegistry.VEGETAL_SALT.get()) < 2; i++) {
            kiln.tickServer();
            kilnHeater.tickServer();
        }
        helper.assertTrue(countInCollector(helper, kilnCollectorPos, ItemRegistry.VEGETAL_SALT.get()) >= 2,
                "Calcination Kiln must produce vegetal salt from oak logs");
        ItemStack salts = takeFromCollector(helper, kilnCollectorPos, ItemRegistry.VEGETAL_SALT.get(), 2);
        helper.assertTrue(salts.is(ItemRegistry.VEGETAL_SALT.get()) && salts.getCount() == 2,
                "Expected 2 vegetal salt from the kiln collector, got " + salts);

        insertInto(helper, rig.salt, salts);
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 2));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FERMENTATIVE_SULFUR.get(), 2));
        setSaltDomain(helper, rig.saltSelector, SaltDomain.VEGETAL);
        setMercuryTier(helper, rig.mercurySelector, MercuryTier.CRUDE);
        setAspect(helper, rig.regulator, SulfurAspect.FERMENTATIVE);
        setDial(helper, rig.regulator, 1);
        rescan(helper, rig.chamber);
        tickRig(helper, rig, 400);
        helper.assertTrue(countInCollector(helper, rig.collector, Items.OAK_LOG) == 1,
                "2 oak log batches must produce 1 oak log using only kiln vegetal salt, got "
                        + countInCollector(helper, rig.collector, Items.OAK_LOG));
        helper.assertTrue(chamber(helper, rig.chamber).getYieldRemainderUnits(Items.OAK_LOG) == 0,
                "2 batches at 50% must leave no remainder");
        helper.succeed();
    }

    public static void simpleStoneIncubationFromKilnSalt(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        fuelHeater(helper, rig.heater, 64);
        BlockPos kilnHeaterPos = new BlockPos(8, 1, 1);
        BlockPos kilnPos = new BlockPos(8, 2, 1);
        BlockPos kilnPipePos = new BlockPos(9, 2, 1);
        BlockPos kilnCollectorPos = new BlockPos(10, 2, 1);
        BlockPos tankPos = new BlockPos(9, 3, 1);
        BlockPos topPipePos = new BlockPos(10, 3, 1);
        BlockPos crystallizerPos = new BlockPos(11, 3, 1);
        helper.setBlock(kilnHeaterPos, BlockRegistry.HEATER.get());
        helper.setBlock(kilnPos, BlockRegistry.CALCINATION_KILN.get());
        helper.setBlock(kilnPipePos, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(kilnCollectorPos, BlockRegistry.COLLECTOR.get());
        helper.setBlock(tankPos, BlockRegistry.TANK.get());
        helper.setBlock(topPipePos, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(crystallizerPos, BlockRegistry.CRYSTALLIZER.get());
        fuelHeater(helper, kilnHeaterPos, 64);
        TankBlockEntity tank = helper.getBlockEntity(tankPos, TankBlockEntity.class);
        tank.tank.setFluid(new FluidStack(Fluids.WATER, 2000));
        CalcinationKilnBlockEntity kiln = helper.getBlockEntity(kilnPos, CalcinationKilnBlockEntity.class);
        kiln.rescan();
        kiln.input.set(0, ItemResource.of(new ItemStack(Items.COBBLESTONE, 2)), 2);
        HeaterBlockEntity kilnHeater = helper.getBlockEntity(kilnHeaterPos, HeaterBlockEntity.class);
        for (int i = 0; i < 1000 && countInCollector(helper, kilnCollectorPos, ItemRegistry.STRATA_SALT.get()) < 2; i++) {
            kiln.tickServer();
            kilnHeater.tickServer();
        }
        helper.assertTrue(countInCollector(helper, kilnCollectorPos, ItemRegistry.STRATA_SALT.get()) >= 2,
                "Calcination Kiln must produce strata salt from cobblestone");
        ItemStack salts = takeFromCollector(helper, kilnCollectorPos, ItemRegistry.STRATA_SALT.get(), 2);
        helper.assertTrue(salts.is(ItemRegistry.STRATA_SALT.get()) && salts.getCount() == 2,
                "Expected 2 strata salt from the kiln collector, got " + salts);

        insertInto(helper, rig.salt, salts);
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 2));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 2));
        setSaltDomain(helper, rig.saltSelector, SaltDomain.STRATA);
        setMercuryTier(helper, rig.mercurySelector, MercuryTier.CRUDE);
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 1);
        rescan(helper, rig.chamber);
        tickRig(helper, rig, 400);
        helper.assertTrue(countInCollector(helper, rig.collector, Items.COBBLESTONE) == 1,
                "2 cobblestone batches must produce 1 cobblestone using only kiln strata salt, got "
                        + countInCollector(helper, rig.collector, Items.COBBLESTONE));
        helper.assertTrue(chamber(helper, rig.chamber).getYieldRemainderUnits(Items.COBBLESTONE) == 0,
                "2 batches at 50% must leave no remainder");
        helper.succeed();
    }

    // 33b. Crystallized Lava resolves through the signature lookup and is produced by the apparatus.
    public static void crystallizedLavaSignatureResolvesAndProduces(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, false);
        BlockPos reg2 = rig.regulator.east();
        helper.setBlock(reg2, BlockRegistry.SULFUR_REGULATOR.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.SOUTH));
        fuelHeater(helper, rig.heater, 16);

        IncubationSignature expected = IncubationSignature.of(SaltDomain.STRATA, MercuryTier.CRUDE,
                SulfurAspect.CALORIC, 2, SulfurAspect.FIXATIVE, 1);
        var resolved = TheurgyRecipeManager.get().getSignatureIncubationRecipe(expected, helper.getLevel());
        helper.assertTrue(resolved.isPresent(), "Crystallized Lava signature must resolve: " + expected.format());
        helper.assertTrue(resolved.get().value().getResultItem(helper.getLevel().registryAccess())
                        .is(ItemRegistry.CRYSTALLIZED_LAVA.get()),
                "Crystallized Lava signature must produce crystallized lava, got "
                        + resolved.get().value().getResultItem(helper.getLevel().registryAccess()));

        // Two batches at base 50 % yield consume 2 of each input and leave no remainder.
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.STRATA_SALT.get(), 2));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 2));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 2));
        BlockPos caloricVessel = rig.sulfur.east();
        helper.setBlock(caloricVessel, BlockRegistry.SULFUR_VESSEL.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.SOUTH));
        helper.setBlock(rig.pipe.east().east().east(), BlockRegistry.BRASS_PIPE.get());
        insertInto(helper, caloricVessel, new ItemStack(ItemRegistry.CALORIC_SULFUR.get(), 4));
        setSaltDomain(helper, rig.saltSelector, SaltDomain.STRATA);
        setMercuryTier(helper, rig.mercurySelector, MercuryTier.CRUDE);
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 1);
        setAspect(helper, reg2, SulfurAspect.CALORIC);
        setDial(helper, reg2, 2);
        rescan(helper, rig.chamber);

        IncubationPedestalBlockEntity controller = chamber(helper, rig.chamber);
        var profile = controller.getCachedProfile(controller.getLastScan());
        helper.assertTrue(profile != null && profile.recipe() != null
                        && profile.recipe().value().getResultItem(helper.getLevel().registryAccess())
                        .is(ItemRegistry.CRYSTALLIZED_LAVA.get()),
                "Crystallized Lava signature must match in the incubation apparatus");
        tickRig(helper, rig, 400);
        helper.assertTrue(countInCollector(helper, rig.collector, ItemRegistry.CRYSTALLIZED_LAVA.get()) == 1,
                "Crystallized Lava signature must produce 1 crystallized lava from 2 batches, got "
                        + countInCollector(helper, rig.collector, ItemRegistry.CRYSTALLIZED_LAVA.get()));
        helper.assertTrue(controller.getYieldRemainderUnits(ItemRegistry.CRYSTALLIZED_LAVA.get()) == 0,
                "Two batches at 50 % must leave no crystallized lava remainder");
        helper.succeed();
    }

    // --- Non-master ACTIVE stability ---

    private record TwoTowerIncubationRig(
            Rig rig,
            BlockPos secondHeater,
            BlockPos secondChamber,
            BlockPos secondPipe,
            BlockPos firstPipe
    ) {
    }

    private static TwoTowerIncubationRig buildTwoMercurialIncubationTowers(GameTestHelper helper) {
        Rig rig = buildMinimalRig(helper, true);
        BlockPos h2 = new BlockPos(3, 1, 0);
        BlockPos c2 = h2.above();
        BlockPos pipe2 = new BlockPos(3, 2, 1);
        helper.setBlock(h2, BlockRegistry.MERCURIAL_HEATER.get());
        helper.setBlock(c2, BlockRegistry.INCUBATION_PEDESTAL.get().defaultBlockState()
                .setValue(IncubationPedestalBlock.FACING, Direction.NORTH));
        helper.setBlock(c2.above(), BlockRegistry.INCUBATION_CHAMBER.get().defaultBlockState()
                .setValue(IncubationChamberBlock.FACING, Direction.NORTH));
        helper.setBlock(pipe2, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(4, 2, 1), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(2, 2, 1), BlockRegistry.BRASS_PIPE.get());

        fuelHeater(helper, rig.heater, 1000);
        fuelHeater(helper, h2, 1000);
        insertInto(helper, rig.salt, new ItemStack(ItemRegistry.METALLIC_SALT.get(), 8));
        insertInto(helper, rig.mercury, new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 8));
        insertInto(helper, rig.sulfur, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 24));
        setAspect(helper, rig.regulator, SulfurAspect.FIXATIVE);
        setDial(helper, rig.regulator, 3);
        rescan(helper, rig.chamber);
        rescan(helper, c2);
        return new TwoTowerIncubationRig(rig, h2, c2, pipe2, rig.pipe);
    }

    public static void nonMasterActiveStable(GameTestHelper helper) {
        TwoTowerIncubationRig two = buildTwoMercurialIncubationTowers(helper);
        IncubationPedestalBlockEntity c1 = chamber(helper, two.rig.chamber);
        IncubationPedestalBlockEntity c2 = chamber(helper, two.secondChamber);
        IncubationPedestalBlockEntity master = c1.isMaster() ? c1 : c2;
        IncubationPedestalBlockEntity nonMaster = c1.isMaster() ? c2 : c1;

        master.tickServer();
        nonMaster.tickServer();
        helper.assertTrue(master.getBlockState().getValue(IncubationPedestalBlock.ACTIVE), "Master chamber should be active");
        helper.assertTrue(nonMaster.getBlockState().getValue(IncubationPedestalBlock.ACTIVE), "Non-master chamber should be active");

        int flips = 0;
        boolean prev = nonMaster.getBlockState().getValue(IncubationPedestalBlock.ACTIVE);
        for (int i = 0; i < 20; i++) {
            nonMaster.tickServer();
            boolean afterNonMaster = nonMaster.getBlockState().getValue(IncubationPedestalBlock.ACTIVE);
            if (afterNonMaster != prev) {
                flips++;
                prev = afterNonMaster;
            }
            master.tickServer();
            boolean afterMaster = nonMaster.getBlockState().getValue(IncubationPedestalBlock.ACTIVE);
            if (afterMaster != prev) {
                flips++;
                prev = afterMaster;
            }
        }
        helper.assertTrue(flips == 0, "Expected 0 ACTIVE flips on running non-master incubation chamber, got " + flips);
        helper.succeed();
    }

    public static void disconnectedNonMasterGoesInactive(GameTestHelper helper) {
        TwoTowerIncubationRig two = buildTwoMercurialIncubationTowers(helper);
        IncubationPedestalBlockEntity c1 = chamber(helper, two.rig.chamber);
        IncubationPedestalBlockEntity c2 = chamber(helper, two.secondChamber);
        IncubationPedestalBlockEntity master = c1.isMaster() ? c1 : c2;
        IncubationPedestalBlockEntity nonMaster = c1.isMaster() ? c2 : c1;
        BlockPos nonMasterPipe = c1.isMaster() ? two.secondPipe : two.firstPipe;

        master.tickServer();
        nonMaster.tickServer();
        helper.assertTrue(nonMaster.getBlockState().getValue(IncubationPedestalBlock.ACTIVE), "Non-master chamber should start active");

        helper.setBlock(nonMasterPipe, Blocks.AIR);
        nonMaster.rescan();
        nonMaster.tickServer();
        helper.assertTrue(!nonMaster.getBlockState().getValue(IncubationPedestalBlock.ACTIVE),
                "Disconnected non-master incubation chamber must go inactive");
        helper.succeed();
    }

    public static void nonMasterHeaterRemovedGoesInactive(GameTestHelper helper) {
        TwoTowerIncubationRig two = buildTwoMercurialIncubationTowers(helper);
        IncubationPedestalBlockEntity c1 = chamber(helper, two.rig.chamber);
        IncubationPedestalBlockEntity c2 = chamber(helper, two.secondChamber);
        IncubationPedestalBlockEntity master = c1.isMaster() ? c1 : c2;
        IncubationPedestalBlockEntity nonMaster = c1.isMaster() ? c2 : c1;
        BlockPos nonMasterHeater = c1.isMaster() ? two.secondHeater : two.rig.heater;

        master.tickServer();
        nonMaster.tickServer();
        helper.assertTrue(nonMaster.getBlockState().getValue(IncubationPedestalBlock.ACTIVE), "Non-master chamber should start active");

        helper.setBlock(nonMasterHeater, Blocks.AIR);
        master.rescan();
        nonMaster.rescan();
        master.tickServer();
        nonMaster.tickServer();
        helper.assertTrue(!nonMaster.getBlockState().getValue(IncubationPedestalBlock.ACTIVE),
                "Non-master incubation chamber without heater must go inactive");
        helper.assertTrue(!master.getBlockState().getValue(IncubationPedestalBlock.ACTIVE),
                "Master incubation chamber must also go inactive when evaluate() fails for missing heater");
        helper.succeed();
    }

    public static void nonMasterColdHeaterGoesInactive(GameTestHelper helper) {
        TwoTowerIncubationRig two = buildTwoMercurialIncubationTowers(helper);
        IncubationPedestalBlockEntity c1 = chamber(helper, two.rig.chamber);
        IncubationPedestalBlockEntity c2 = chamber(helper, two.secondChamber);
        IncubationPedestalBlockEntity master = c1.isMaster() ? c1 : c2;
        IncubationPedestalBlockEntity nonMaster = c1.isMaster() ? c2 : c1;
        BlockPos nonMasterHeater = c1.isMaster() ? two.secondHeater : two.rig.heater;

        master.tickServer();
        nonMaster.tickServer();
        helper.assertTrue(nonMaster.getBlockState().getValue(IncubationPedestalBlock.ACTIVE), "Non-master chamber should start active");

        helper.getBlockEntity(nonMasterHeater, MercurialHeaterBlockEntity.class).mercuryFlux.set(0);
        master.tickServer();
        nonMaster.tickServer();
        helper.assertTrue(!nonMaster.getBlockState().getValue(IncubationPedestalBlock.ACTIVE),
                "Non-master incubation chamber with cold heater must go inactive");
        helper.assertTrue(master.getBlockState().getValue(IncubationPedestalBlock.ACTIVE),
                "Master incubation chamber should remain active");
        helper.succeed();
    }
}
