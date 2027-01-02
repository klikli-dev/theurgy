// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.divination.DivinationCradleBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.divination.DivinationCradleBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHudSnapshot;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationChamberBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationPedestalBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationPedestalBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.MercurySelectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.PrincipleStorageBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SaltSelectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SulfurRegulatorBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SulfurRegulatorBlockEntity;
import com.klikli_dev.theurgy.content.item.divinationrod.DivinationRodItem;
import com.klikli_dev.theurgy.content.principle.IncubationSignature;
import com.klikli_dev.theurgy.content.principle.MercuryTier;
import com.klikli_dev.theurgy.content.principle.SaltDomain;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import com.klikli_dev.theurgy.content.recipe.FindTarget;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.BlockTagRegistry;
import com.klikli_dev.theurgy.registry.CapabilityRegistry;
import com.klikli_dev.theurgy.registry.DataComponentRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import com.klikli_dev.theurgy.scanner.ScanManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Game tests for the divination cradle multiblock apparatus.
 */
public final class DivinationCradleGameTests {

    private DivinationCradleGameTests() {
    }

    private record Rig(
            BlockPos cradle,
            BlockPos salt,
            BlockPos mercury,
            BlockPos sulfur,
            BlockPos saltSelector,
            BlockPos mercurySelector,
            BlockPos sulfurRegulator
    ) {
    }

    /**
     * Cradle with only its controller, pipes, the three controls and no vessels.
     */
    private static Rig buildRig(GameTestHelper helper) {
        return buildRig(helper, false);
    }

    /**
     * Cradle with empty vessels connected; they must be ignored by the cradle.
     */
    private static Rig buildRigWithVessels(GameTestHelper helper) {
        return buildRig(helper, true);
    }

    private static Rig buildRig(GameTestHelper helper, boolean withVessels) {
        BlockPos cradle = new BlockPos(4, 2, 3);
        BlockPos salt = new BlockPos(2, 2, 3);
        BlockPos mercury = new BlockPos(6, 2, 3);
        BlockPos saltReg = new BlockPos(2, 2, 4);
        BlockPos mercuryReg = new BlockPos(6, 2, 4);
        BlockPos sulfur = new BlockPos(5, 2, 5);
        BlockPos sulfurReg = new BlockPos(3, 2, 5);

        helper.setBlock(cradle, BlockRegistry.DIVINATION_CRADLE.get());
        helper.setBlock(new BlockPos(3, 2, 3), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(5, 2, 3), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(4, 2, 4), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(3, 2, 4), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(5, 2, 4), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(4, 2, 5), BlockRegistry.BRASS_PIPE.get());

        if (withVessels) {
            helper.setBlock(salt, BlockRegistry.SALT_VESSEL.get());
            helper.setBlock(mercury, BlockRegistry.MERCURY_VESSEL.get());
            helper.setBlock(sulfur, BlockRegistry.SULFUR_VESSEL.get());
        }
        helper.setBlock(saltReg, BlockRegistry.SALT_SELECTOR.get());
        helper.setBlock(mercuryReg, BlockRegistry.MERCURY_SELECTOR.get());
        helper.setBlock(sulfurReg, BlockRegistry.SULFUR_REGULATOR.get());

        Rig rig = new Rig(cradle, salt, mercury, sulfur, saltReg, mercuryReg, sulfurReg);
        cradle(helper, rig).rescan();
        return rig;
    }

    private static DivinationCradleBlockEntity cradle(GameTestHelper helper, Rig rig) {
        return helper.getBlockEntity(rig.cradle, DivinationCradleBlockEntity.class);
    }

    private static void setSaltDomain(GameTestHelper helper, BlockPos pos, SaltDomain domain) {
        if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof SaltSelectorBlockEntity regulator) {
            regulator.setType(domain);
        }
    }

    private static void setMercuryTier(GameTestHelper helper, BlockPos pos, MercuryTier tier) {
        if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof MercurySelectorBlockEntity regulator) {
            regulator.setType(tier);
        }
    }

    private static void setSulfur(GameTestHelper helper, BlockPos pos, SulfurAspect aspect, int dial) {
        if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof SulfurRegulatorBlockEntity regulator) {
            regulator.setAspect(aspect);
            regulator.setDial(dial);
        }
    }

    private static void insertInto(GameTestHelper helper, BlockPos pos, ItemStack stack) {
        var be = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        if (be instanceof PrincipleStorageBlockEntity<?> storage) {
            storage.insertFromPlayer(stack);
        }
    }

    private static void clearStorage(GameTestHelper helper, BlockPos pos) {
        var be = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        if (be instanceof PrincipleStorageBlockEntity<?> storage) {
            storage.extractForPlayer();
            storage.clearLockIfEmpty();
        }
    }

    private static void configure(GameTestHelper helper, Rig rig, SaltDomain salt, MercuryTier mercury,
                                  SulfurAspect aspect, int dial, int saltCount, int mercuryCount, int sulfurCount) {
        clearStorage(helper, rig.salt);
        clearStorage(helper, rig.mercury);
        clearStorage(helper, rig.sulfur);
        setSaltDomain(helper, rig.saltSelector, salt);
        setMercuryTier(helper, rig.mercurySelector, mercury);
        setSulfur(helper, rig.sulfurRegulator, aspect, dial);
        if (saltCount > 0) {
            insertInto(helper, rig.salt, principleSalt(salt, saltCount));
        }
        if (mercuryCount > 0) {
            insertInto(helper, rig.mercury, principleMercury(mercury, mercuryCount));
        }
        if (sulfurCount > 0) {
            insertInto(helper, rig.sulfur, principleSulfur(aspect, sulfurCount));
        }
        cradle(helper, rig).invalidateProfile();
        cradle(helper, rig).rescan();
    }

    private static ItemStack principleSalt(SaltDomain domain, int count) {
        Item item = switch (domain) {
            case VEGETAL -> ItemRegistry.VEGETAL_SALT.get();
            case ANIMUS -> ItemRegistry.ANIMUS_SALT.get();
            case STRATA -> ItemRegistry.STRATA_SALT.get();
            case METALLIC -> ItemRegistry.METALLIC_SALT.get();
            case CRYSTALLINE -> ItemRegistry.CRYSTALLINE_SALT.get();
            case AETHERIC -> ItemRegistry.AETHERIC_SALT.get();
        };
        return new ItemStack(item, count);
    }

    private static ItemStack principleMercury(MercuryTier tier, int count) {
        Item item = switch (tier) {
            case CRUDE -> ItemRegistry.CRUDE_MERCURY.get();
            case REFINED -> ItemRegistry.REFINED_MERCURY.get();
            case SUBLIMATED -> ItemRegistry.SUBLIMATED_MERCURY.get();
        };
        return new ItemStack(item, count);
    }

    private static ItemStack principleSulfur(SulfurAspect aspect, int count) {
        Item item = switch (aspect) {
            case FERMENTATIVE -> ItemRegistry.FERMENTATIVE_SULFUR.get();
            case CALORIC -> ItemRegistry.CALORIC_SULFUR.get();
            case SOLAR -> ItemRegistry.SOLAR_SULFUR.get();
            case FIXATIVE -> ItemRegistry.FIXATIVE_SULFUR.get();
            case VITREOUS -> ItemRegistry.VITREOUS_SULFUR.get();
            case UMBRAL -> ItemRegistry.UMBRAL_SULFUR.get();
        };
        return new ItemStack(item, count);
    }

    private static void configureIron(GameTestHelper helper, Rig rig) {
        configure(helper, rig, SaltDomain.METALLIC, MercuryTier.CRUDE, SulfurAspect.FIXATIVE, 3, 5, 5, 10);
    }

    private static void insertRod(GameTestHelper helper, Rig rig, DivinationRodItem rodItem) {
        DivinationCradleBlockEntity cradle = cradle(helper, rig);
        ItemStack remainder = cradle.insertRodFromPlayer(new ItemStack(rodItem));
        helper.assertTrue(remainder.isEmpty(), "Cradle must accept an attunable divination rod");
        helper.assertTrue(cradle.getRod().is(rodItem), "Inserted rod must be stored in the cradle");
    }

    private static void tick(DivinationCradleBlockEntity cradle, int ticks) {
        for (int i = 0; i < ticks; i++) {
            cradle.tickServer();
        }
    }

    private static String key(Component component) {
        return component.getContents() instanceof TranslatableContents translatable ? translatable.getKey() : "";
    }

    public static void attunesToTagTarget(GameTestHelper helper) {
        Rig rig = buildRig(helper);
        configureIron(helper, rig);
        insertRod(helper, rig, ItemRegistry.DIVINATION_ROD_T1.get());
        DivinationCradleBlockEntity cradle = cradle(helper, rig);

        tick(cradle, 1);
        helper.assertTrue(cradle.isResonating() && cradle.getResonanceTicks() == 1,
                "Rod insertion must start resonance on the next tick");
        tick(cradle, 39);
        helper.assertTrue(!cradle.isResonating() && cradle.getResonanceTicks() == 0,
                "Resonance must end after exactly 40 ticks");
        ItemStack rod = cradle.getRod();
        helper.assertTrue(rod.has(DataComponentRegistry.DIVINATION_LINKED_TAG),
                "Iron recipe must attune the rod to its ore tag");
        helper.assertTrue(rod.get(DataComponentRegistry.DIVINATION_LINKED_TAG).location().toString().equals("c:ores/iron"),
                "Attuned tag must be c:ores/iron, got " + rod.get(DataComponentRegistry.DIVINATION_LINKED_TAG));
        helper.assertTrue(!rod.has(DataComponentRegistry.DIVINATION_LINKED_BLOCK),
                "Tag attunement must not leave a linked block on the rod");
        helper.assertTrue(rod.getOrDefault(DataComponentRegistry.DIVINATION_SETTINGS_RANGE, -1) == 96,
                "Attuned rod must keep its scan range 96");
        helper.succeed();
    }

    public static void attunesToBlockTarget(GameTestHelper helper) {
        Rig rig = buildRig(helper);
        // Quartz uses the block target minecraft:nether_quartz_ore.
        configure(helper, rig, SaltDomain.CRYSTALLINE, MercuryTier.CRUDE, SulfurAspect.VITREOUS, 1, 5, 5, 10);
        insertRod(helper, rig, ItemRegistry.DIVINATION_ROD_T1.get());
        DivinationCradleBlockEntity cradle = cradle(helper, rig);
        tick(cradle, 40);
        ItemStack rod = cradle.getRod();
        helper.assertTrue(rod.has(DataComponentRegistry.DIVINATION_LINKED_BLOCK),
                "Quartz recipe must attune the rod to its block target");
        helper.assertTrue(rod.get(DataComponentRegistry.DIVINATION_LINKED_BLOCK).value() == Blocks.NETHER_QUARTZ_ORE,
                "Attuned block must be nether_quartz_ore, got " + rod.get(DataComponentRegistry.DIVINATION_LINKED_BLOCK));
        helper.assertTrue(!rod.has(DataComponentRegistry.DIVINATION_LINKED_TAG),
                "Block attunement must not leave a linked tag on the rod");
        helper.succeed();
    }

    public static void attunementConsumesNothing(GameTestHelper helper) {
        Rig rig = buildRigWithVessels(helper);
        // Empty vessels: the cradle ignores them and must attune from the controls alone.
        setSaltDomain(helper, rig.saltSelector, SaltDomain.METALLIC);
        setMercuryTier(helper, rig.mercurySelector, MercuryTier.CRUDE);
        setSulfur(helper, rig.sulfurRegulator, SulfurAspect.FIXATIVE, 3);
        cradle(helper, rig).invalidateProfile();
        cradle(helper, rig).rescan();
        insertRod(helper, rig, ItemRegistry.DIVINATION_ROD_T1.get());
        DivinationCradleBlockEntity cradle = cradle(helper, rig);
        tick(cradle, 40);
        helper.assertTrue(storedCount(helper, rig.salt) == 0
                        && storedCount(helper, rig.mercury) == 0
                        && storedCount(helper, rig.sulfur) == 0,
                "Empty vessels must stay empty during attunement");
        helper.assertTrue(cradle.getRod().is(ItemRegistry.DIVINATION_ROD_T1.get()) && cradle.getRod().getCount() == 1,
                "Attunement must not consume or duplicate the rod");
        helper.assertTrue(cradle.getRod().has(DataComponentRegistry.DIVINATION_LINKED_TAG)
                        && cradle.getRod().get(DataComponentRegistry.DIVINATION_LINKED_TAG).location().toString().equals("c:ores/iron"),
                "Cradle must attune with empty vessels connected");
        helper.succeed();
    }

    private static int storedCount(GameTestHelper helper, BlockPos pos) {
        var be = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        return be instanceof PrincipleStorageBlockEntity<?> storage ? storage.getStoredCount() : -1;
    }

    public static void missingMaterialBlocksAttunement(GameTestHelper helper) {
        // Renamed behaviour: the cradle needs only the controls and ignores vessels/materials.
        Rig rig = buildRigWithVessels(helper);
        configure(helper, rig, SaltDomain.METALLIC, MercuryTier.CRUDE, SulfurAspect.FIXATIVE, 3, 0, 0, 0);
        insertRod(helper, rig, ItemRegistry.DIVINATION_ROD_T1.get());
        DivinationCradleBlockEntity cradle = cradle(helper, rig);
        tick(cradle, 40);
        helper.assertTrue(cradle.getRod().has(DataComponentRegistry.DIVINATION_LINKED_TAG),
                "Empty vessels must not block attunement");
        helper.assertTrue(storedCount(helper, rig.salt) == 0
                        && storedCount(helper, rig.mercury) == 0
                        && storedCount(helper, rig.sulfur) == 0,
                "Attunement must not require or consume vessel material");
        helper.succeed();
    }

    public static void nothingToFindMessage(GameTestHelper helper) {
        Rig rig = buildRig(helper);
        // Cobblestone recipe has no find target.
        configure(helper, rig, SaltDomain.STRATA, MercuryTier.CRUDE, SulfurAspect.FIXATIVE, 1, 5, 5, 10);
        insertRod(helper, rig, ItemRegistry.DIVINATION_ROD_T1.get());
        DivinationCradleBlockEntity cradle = cradle(helper, rig);
        tick(cradle, 5);
        helper.assertTrue(!cradle.isResonating(), "Recipe without target must not resonate");
        var status = cradle.getStatus(cradle.getLastScan());
        helper.assertTrue(status.state() == DivinationCradleBlockEntity.State.NOTHING_TO_FIND,
                "Expected NOTHING_TO_FIND state, got " + status.state());
        helper.assertTrue(key(status.message()).equals("theurgy.apparatus.divination_cradle.status.nothing_to_find"),
                "Unexpected nothing-to-find message key " + key(status.message()));
        helper.assertTrue(status.message().getString().contains("Nothing to find"),
                "Nothing-to-find message must be clear, got " + status.message().getString());
        ApparatusHudSnapshot hud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(rig.cradle));
        helper.assertTrue(hud.blocker().isPresent()
                        && key(hud.blocker().get()).equals("theurgy.apparatus.divination_cradle.status.nothing_to_find"),
                "HUD must show the nothing-to-find blocker");
        helper.succeed();
    }

    public static void unknownSignatureMessage(GameTestHelper helper) {
        Rig rig = buildRig(helper);
        // No recipe has aetheric/crude/vitreous:1.
        configure(helper, rig, SaltDomain.AETHERIC, MercuryTier.CRUDE, SulfurAspect.VITREOUS, 1, 5, 5, 10);
        insertRod(helper, rig, ItemRegistry.DIVINATION_ROD_T1.get());
        DivinationCradleBlockEntity cradle = cradle(helper, rig);
        tick(cradle, 5);
        helper.assertTrue(!cradle.isResonating(), "Unknown signature must not resonate");
        var status = cradle.getStatus(cradle.getLastScan());
        helper.assertTrue(status.state() == DivinationCradleBlockEntity.State.UNKNOWN_SIGNATURE,
                "Expected UNKNOWN_SIGNATURE state, got " + status.state());
        helper.assertTrue(key(status.message()).equals("theurgy.apparatus.divination_cradle.status.unknown_signature"),
                "Unexpected unknown-signature message key " + key(status.message()));
        List<Component> diagnostics = ApparatusDiagnostics.describe(helper.getLevel(), helper.absolutePos(rig.cradle));
        helper.assertTrue(diagnostics.stream().anyMatch(line ->
                        key(line).equals("theurgy.apparatus.divination_cradle.status.unknown_signature")),
                "Diagnostics must report the unknown signature");
        helper.succeed();
    }

    public static void tierGatePerRod(GameTestHelper helper) {
        Map<String, TagKey<Block>> tags = Map.ofEntries(
                Map.entry("coal", Tags.Blocks.ORES_COAL),
                Map.entry("copper", Tags.Blocks.ORES_COPPER),
                Map.entry("iron", Tags.Blocks.ORES_IRON),
                Map.entry("zinc", BlockTagRegistry.ZINC_ORES),
                Map.entry("lapis", Tags.Blocks.ORES_LAPIS),
                Map.entry("redstone", Tags.Blocks.ORES_REDSTONE),
                Map.entry("gold", Tags.Blocks.ORES_GOLD),
                Map.entry("emerald", Tags.Blocks.ORES_EMERALD),
                Map.entry("diamond", Tags.Blocks.ORES_DIAMOND),
                Map.entry("netherite_scrap", Tags.Blocks.ORES_NETHERITE_SCRAP)
        );
        Map<String, FindTarget> targets = new LinkedHashMap<>();
        targets.put("coal", FindTarget.ofTag(tags.get("coal")));
        targets.put("copper", FindTarget.ofTag(tags.get("copper")));
        targets.put("iron", FindTarget.ofTag(tags.get("iron")));
        targets.put("zinc", FindTarget.ofTag(tags.get("zinc")));
        targets.put("lapis", FindTarget.ofTag(tags.get("lapis")));
        targets.put("quartz", FindTarget.ofBlock(Blocks.NETHER_QUARTZ_ORE));
        targets.put("redstone", FindTarget.ofTag(tags.get("redstone")));
        targets.put("gold", FindTarget.ofTag(tags.get("gold")));
        targets.put("emerald", FindTarget.ofTag(tags.get("emerald")));
        targets.put("diamond", FindTarget.ofTag(tags.get("diamond")));
        targets.put("netherite_scrap", FindTarget.ofTag(tags.get("netherite_scrap")));

        Map<DivinationRodItem, Set<String>> allowed = Map.of(
                ItemRegistry.DIVINATION_ROD_T1.get(), Set.of("coal", "copper", "iron", "zinc", "lapis", "quartz"),
                ItemRegistry.DIVINATION_ROD_T2.get(), Set.of("coal", "copper", "iron", "zinc", "lapis", "quartz",
                        "redstone", "gold", "emerald", "diamond"),
                ItemRegistry.DIVINATION_ROD_T3.get(), Set.of("coal", "copper", "iron", "zinc", "lapis", "quartz",
                        "redstone", "gold", "emerald", "diamond", "netherite_scrap"),
                ItemRegistry.DIVINATION_ROD_T4.get(), Set.of("coal", "copper", "iron", "zinc", "lapis", "quartz",
                        "redstone", "gold", "emerald", "diamond", "netherite_scrap")
        );
        for (var entry : allowed.entrySet()) {
            DivinationRodItem rodItem = entry.getKey();
            ItemStack rod = new ItemStack(rodItem);
            for (var targetEntry : targets.entrySet()) {
                boolean shouldAllow = entry.getValue().contains(targetEntry.getKey());
                boolean actual = rodItem.checkTargetAttunement(rod, targetEntry.getValue()).allowed();
                helper.assertTrue(actual == shouldAllow,
                        "Rod " + rodItem.getDescriptionId() + " target " + targetEntry.getKey()
                                + ": expected allowed=" + shouldAllow + " but was " + actual);
            }
        }

        // Cradle behaviour: glass rod is too low for redstone; iron rod succeeds.
        Rig rig = buildRig(helper);
        configure(helper, rig, SaltDomain.STRATA, MercuryTier.CRUDE, SulfurAspect.CALORIC, 2, 5, 5, 10);
        insertRod(helper, rig, ItemRegistry.DIVINATION_ROD_T1.get());
        DivinationCradleBlockEntity cradle = cradle(helper, rig);
        tick(cradle, 5);
        var lowStatus = cradle.getStatus(cradle.getLastScan());
        helper.assertTrue(lowStatus.state() == DivinationCradleBlockEntity.State.TIER_TOO_LOW,
                "Glass rod must be too low for redstone, got " + lowStatus.state());
        helper.assertTrue(key(lowStatus.message()).equals("theurgy.apparatus.divination_cradle.status.tier_too_low"),
                "Tier too low must use its message key, got " + key(lowStatus.message()));
        helper.assertTrue(!cradle.isResonating() && !cradle.getRod().has(DataComponentRegistry.DIVINATION_LINKED_TAG),
                "Tier too low must leave the rod unchanged and not resonate");

        cradle.extractRodForPlayer();
        insertRod(helper, rig, ItemRegistry.DIVINATION_ROD_T2.get());
        tick(cradle, 40);
        helper.assertTrue(cradle.getRod().has(DataComponentRegistry.DIVINATION_LINKED_TAG)
                        && cradle.getRod().get(DataComponentRegistry.DIVINATION_LINKED_TAG).location().toString().equals("c:ores/redstone"),
                "Iron rod must attune to redstone");
        helper.succeed();
    }

    public static void nonAttunableRodRejected(GameTestHelper helper) {
        Rig rig = buildRig(helper);
        configureIron(helper, rig);
        DivinationCradleBlockEntity cradle = cradle(helper, rig);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack rod = new ItemStack(ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_ABUNDANT.get());
        rod.set(DataComponentRegistry.DIVINATION_LINKED_BLOCK, Blocks.DIRT.builtInRegistryHolder());
        player.setItemInHand(InteractionHand.MAIN_HAND, rod);
        BlockPos abs = helper.absolutePos(rig.cradle);
        BlockState state = helper.getBlockState(rig.cradle);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.NORTH, abs, false);
        InteractionResult result = state.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(!result.consumesAction(), "Non-attunable rod must be rejected by the cradle");
        helper.assertTrue(cradle.getRod().isEmpty(), "Non-attunable rod must not enter the cradle");
        helper.assertTrue(player.getMainHandItem().is(ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_ABUNDANT.get()),
                "Rejected rod must stay in the player's hand");
        helper.assertTrue(DivinationRodItem.getLinkedBlockStack(rod).is(Blocks.DIRT.asItem()),
                "Existing sulfur-attuned rods must keep working");

        var capability = helper.getLevel().getCapability(CapabilityRegistry.ITEM_HANDLER, abs, state, cradle, Direction.NORTH);
        helper.assertTrue(capability != null, "Cradle must expose its item capability");
        try (var tx = Transaction.openRoot()) {
            int inserted = capability.insert(0, ItemResource.of(rod), 1, tx);
            helper.assertTrue(inserted == 0, "Automation must not insert a non-attunable rod");
        }
        helper.succeed();
    }

    public static void signatureChangeReattunesAndDoesNotLoop(GameTestHelper helper) {
        Rig rig = buildRig(helper);
        configureIron(helper, rig);
        insertRod(helper, rig, ItemRegistry.DIVINATION_ROD_T1.get());
        DivinationCradleBlockEntity cradle = cradle(helper, rig);
        tick(cradle, 40);
        helper.assertTrue(cradle.getRod().get(DataComponentRegistry.DIVINATION_LINKED_TAG).location().toString().equals("c:ores/iron"),
                "Setup must attune to iron");

        // Change the dial from 3 to 2 fixative parts -> copper recipe (same principles, different target).
        setSulfur(helper, rig.sulfurRegulator, SulfurAspect.FIXATIVE, 2);
        cradle.invalidateProfile();
        tick(cradle, 1);
        helper.assertTrue(cradle.isResonating(),
                "Changing the signature to another valid target must start a new resonance");
        tick(cradle, 39);
        helper.assertTrue(cradle.getRod().get(DataComponentRegistry.DIVINATION_LINKED_TAG).location().toString().equals("c:ores/copper"),
                "Rod must re-attune to copper");

        // Already attuned to the current target: no further resonance or loop.
        for (int i = 0; i < 100; i++) {
            tick(cradle, 1);
            helper.assertTrue(!cradle.isResonating(),
                    "Cradle must not loop while the rod already has the current target");
        }
        helper.assertTrue(cradle.getResonanceTicks() == 0, "No resonance progress must remain when already attuned");
        helper.succeed();
    }

    public static void cancelDuringResonanceAndAutomationExtract(GameTestHelper helper) {
        Rig rig = buildRig(helper);
        configureIron(helper, rig);
        insertRod(helper, rig, ItemRegistry.DIVINATION_ROD_T1.get());
        DivinationCradleBlockEntity cradle = cradle(helper, rig);
        tick(cradle, 10);
        helper.assertTrue(cradle.isResonating() && cradle.getResonanceTicks() == 10,
                "Setup must be mid-resonance");

        // Automation extraction is blocked while attuning.
        var capability = helper.getLevel().getCapability(CapabilityRegistry.ITEM_HANDLER,
                helper.absolutePos(rig.cradle), helper.getBlockState(rig.cradle), cradle, Direction.NORTH);
        helper.assertTrue(capability != null, "Cradle must expose its item capability");
        ItemStack rodStack = cradle.getRod();
        try (var tx = Transaction.openRoot()) {
            int extracted = capability.extract(0, ItemResource.of(rodStack), 1, tx);
            helper.assertTrue(extracted == 0, "Automation must not extract the rod while it is being attuned");
        }
        helper.assertTrue(cradle.getRod().is(ItemRegistry.DIVINATION_ROD_T1.get()),
                "Blocked automation extraction must leave the rod in place");

        // Clear the salt selector -> clean cancellation and reset (the machine becomes invalid).
        setSaltDomain(helper, rig.saltSelector, null);
        cradle.invalidateProfile();
        tick(cradle, 1);
        helper.assertTrue(!cradle.isResonating() && cradle.getResonanceTicks() == 0,
                "Control change must cancel resonance cleanly and reset progress");
        helper.assertTrue(!cradle.getRod().has(DataComponentRegistry.DIVINATION_LINKED_TAG),
                "Cancelled resonance must not attune the rod");
        var status = cradle.getStatus(cradle.getLastScan());
        helper.assertTrue(status.state() == DivinationCradleBlockEntity.State.CONFIG_ERROR,
                "Cancelled resonance must report a configuration error, got " + status.state());

        // Restore the control and finish; then automation may extract.
        setSaltDomain(helper, rig.saltSelector, SaltDomain.METALLIC);
        cradle.invalidateProfile();
        tick(cradle, 40);
        helper.assertTrue(cradle.getRod().has(DataComponentRegistry.DIVINATION_LINKED_TAG),
                "Restored conditions must attune the rod after a fresh 40 ticks");
        try (var tx = Transaction.openRoot()) {
            int extracted = capability.extract(0, ItemResource.of(cradle.getRod()), 1, tx);
            helper.assertTrue(extracted == 1, "Automation must extract the rod once attunement is done");
            tx.commit();
        }
        helper.assertTrue(cradle.getRod().isEmpty(), "Extracted rod must be removed from the cradle");
        helper.succeed();
    }

    public static void cancelRestartsProgressOnSignatureChange(GameTestHelper helper) {
        Rig rig = buildRig(helper);
        configureIron(helper, rig);
        insertRod(helper, rig, ItemRegistry.DIVINATION_ROD_T1.get());
        DivinationCradleBlockEntity cradle = cradle(helper, rig);
        tick(cradle, 20);
        helper.assertTrue(cradle.getResonanceTicks() == 20, "Setup must have 20 ticks of progress");

        setSulfur(helper, rig.sulfurRegulator, SulfurAspect.FIXATIVE, 2);
        cradle.invalidateProfile();
        tick(cradle, 1);
        helper.assertTrue(cradle.getResonanceTicks() == 1,
                "Changing the signature mid-resonance must cancel old progress and restart, got "
                        + cradle.getResonanceTicks());
        helper.assertTrue(!cradle.getRod().has(DataComponentRegistry.DIVINATION_LINKED_TAG),
                "Old target must not be attuned by the cancelled progress");
        helper.succeed();
    }

    public static void breakDropsRod(GameTestHelper helper) {
        Rig rig = buildRig(helper);
        configureIron(helper, rig);
        insertRod(helper, rig, ItemRegistry.DIVINATION_ROD_T1.get());
        DivinationCradleBlockEntity cradle = cradle(helper, rig);
        tick(cradle, 10);
        helper.destroyBlock(rig.cradle);
        int rods = 0;
        for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(helper.absolutePos(rig.cradle)).inflate(2.0))) {
            if (entity.getItem().is(ItemRegistry.DIVINATION_ROD_T1.get())) {
                rods += entity.getItem().getCount();
            }
        }
        helper.assertTrue(rods == 1, "Breaking the cradle must drop its rod exactly once, got " + rods);
        helper.succeed();
    }

    public static void saveLoadDuringResonance(GameTestHelper helper) {
        Rig rig = buildRig(helper);
        configureIron(helper, rig);
        insertRod(helper, rig, ItemRegistry.DIVINATION_ROD_T1.get());
        DivinationCradleBlockEntity cradle = cradle(helper, rig);
        tick(cradle, 10);
        helper.assertTrue(cradle.isResonating() && cradle.getResonanceTicks() == 10,
                "Setup must be mid-resonance");

        CompoundTag tag = cradle.saveWithoutMetadata(helper.getLevel().registryAccess());
        DivinationCradleBlockEntity reloaded = new DivinationCradleBlockEntity(helper.absolutePos(rig.cradle),
                helper.getBlockState(rig.cradle));
        reloaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,
                helper.getLevel().registryAccess(), tag));
        helper.assertTrue(reloaded.getResonanceTicks() == 10,
                "Resonance progress must survive save/load, got " + reloaded.getResonanceTicks());
        helper.assertTrue(reloaded.getRod().is(ItemRegistry.DIVINATION_ROD_T1.get()),
                "Stored rod must survive save/load");
        helper.assertTrue(reloaded.isResonating(), "Active resonance flag must survive save/load");
        helper.assertTrue(reloaded.isSaltLampLit() && reloaded.isMercuryLampLit() && reloaded.isSulfurLampLit(),
                "Synced lamp state must survive save/load");
        helper.assertTrue(reloaded.getSaltKnobDegrees() == cradle.getSaltKnobDegrees()
                        && reloaded.getSulfurKnobDegrees() == cradle.getSulfurKnobDegrees()
                        && reloaded.getMercuryKnobDegrees() == cradle.getMercuryKnobDegrees(),
                "Synced knob angles must survive save/load");
        helper.succeed();
    }

    public static void lampsAndKnobsPerPrinciple(GameTestHelper helper) {
        Rig rig = buildRig(helper);
        DivinationCradleBlockEntity cradle = cradle(helper, rig);
        tick(cradle, 1);
        helper.assertTrue(!cradle.isSaltLampLit() && !cradle.isMercuryLampLit() && !cradle.isSulfurLampLit(),
                "Unset controls must leave every lamp off");

        // A lamp lights when its control is set, independent of any vessels.
        setSaltDomain(helper, rig.saltSelector, SaltDomain.METALLIC);
        cradle.invalidateProfile();
        tick(cradle, 1);
        helper.assertTrue(cradle.isSaltLampLit() && !cradle.isMercuryLampLit() && !cradle.isSulfurLampLit(),
                "Only the set salt selector lamp may light");
        helper.assertTrue(cradle.getSaltKnobDegrees() == 30.0F, "Metallic salt knob angle must match the salt selector, got "
                + cradle.getSaltKnobDegrees());

        setMercuryTier(helper, rig.mercurySelector, MercuryTier.CRUDE);
        cradle.invalidateProfile();
        tick(cradle, 1);
        helper.assertTrue(cradle.isSaltLampLit() && cradle.isMercuryLampLit() && !cradle.isSulfurLampLit(),
                "Salt and mercury lamps must light independently");
        helper.assertTrue(cradle.getMercuryKnobDegrees() == -90.0F, "Crude mercury knob angle must match the mercury selector, got "
                + cradle.getMercuryKnobDegrees());

        setSulfur(helper, rig.sulfurRegulator, SulfurAspect.FIXATIVE, 3);
        cradle.invalidateProfile();
        tick(cradle, 1);
        helper.assertTrue(cradle.isSaltLampLit() && cradle.isMercuryLampLit() && cradle.isSulfurLampLit(),
                "All three lamps must light once every control is set");

        // Unset sulfur regulator turns its lamp off again.
        setSulfur(helper, rig.sulfurRegulator, null, 3);
        cradle.invalidateProfile();
        tick(cradle, 1);
        helper.assertTrue(!cradle.isSulfurLampLit(), "Unset sulfur regulator must turn its lamp off");

        // Two connected sulfur regulators with distinct aspects light the sulfur lamp; duplicate aspects do not.
        setSulfur(helper, rig.sulfurRegulator, SulfurAspect.FIXATIVE, 3);
        BlockPos secondRegulator = new BlockPos(5, 2, 5);
        helper.setBlock(secondRegulator, BlockRegistry.SULFUR_REGULATOR.get());
        setSulfur(helper, secondRegulator, SulfurAspect.FIXATIVE, 1);
        cradle.invalidateProfile();
        cradle.rescan();
        tick(cradle, 1);
        helper.assertTrue(!cradle.isSulfurLampLit(), "Duplicate sulfur aspects must leave the sulfur lamp off");
        setSulfur(helper, secondRegulator, SulfurAspect.SOLAR, 1);
        cradle.invalidateProfile();
        cradle.rescan();
        tick(cradle, 1);
        helper.assertTrue(cradle.isSulfurLampLit(),
                "Sulfur lamp must light when all connected sulfur regulators are set and distinct");
        helper.succeed();
    }

    public static void handInsertExtract(GameTestHelper helper) {
        Rig rig = buildRig(helper);
        configureIron(helper, rig);
        DivinationCradleBlockEntity cradle = cradle(helper, rig);
        BlockPos abs = helper.absolutePos(rig.cradle);
        BlockState state = helper.getBlockState(rig.cradle);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.NORTH, abs, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemRegistry.DIVINATION_ROD_T1.get()));
        InteractionResult inserted = state.useItemOn(player.getMainHandItem(), helper.getLevel(), player,
                InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(inserted.consumesAction() && cradle.getRod().is(ItemRegistry.DIVINATION_ROD_T1.get()),
                "Right-click with a divination rod must insert it");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "Inserted rod must leave the player's hand");

        state.useWithoutItem(helper.getLevel(), player, hit);
        helper.assertTrue(cradle.getRod().isEmpty(), "Empty-hand right-click must take the rod out");
        helper.assertTrue(player.getInventory().countItem(ItemRegistry.DIVINATION_ROD_T1.get()) == 1,
                "Player must receive the rod back");
        helper.succeed();
    }

    public static void mixedMachinesRejected(GameTestHelper helper) {
        BlockPos cradlePos = new BlockPos(8, 2, 2);
        BlockPos pipePos = new BlockPos(8, 2, 3);
        BlockPos pedestalPos = new BlockPos(8, 2, 4);
        helper.setBlock(cradlePos, BlockRegistry.DIVINATION_CRADLE.get().defaultBlockState()
                .setValue(DivinationCradleBlock.FACING, Direction.NORTH));
        helper.setBlock(pipePos, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(pedestalPos, BlockRegistry.INCUBATION_PEDESTAL.get().defaultBlockState()
                .setValue(IncubationPedestalBlock.FACING, Direction.SOUTH));
        DivinationCradleBlockEntity cradle = helper.getBlockEntity(cradlePos, DivinationCradleBlockEntity.class);
        cradle.rescan();
        ApparatusNetwork network = cradle.getLastScan();
        helper.assertTrue(network != null && network.hasMixedMachines(),
                "Cradle and incubator in one network must be reported as mixed machines");
        List<Component> problems = cradle.evaluate(network).problems();
        helper.assertTrue(problems.stream().anyMatch(problem -> key(problem).equals("theurgy.apparatus.diagnostic.mixed_machines")),
                "Cradle diagnostics must report mixed machines, got " + problems);
        helper.succeed();
    }

    public static void vesselsAndRegulatorsWorkWithIncubator(GameTestHelper helper) {
        // Minimal incubator rig using the same vessel and regulator blocks as the cradle.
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

        helper.setBlock(heater, BlockRegistry.HEATER.get());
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
                .setValue(SulfurRegulatorBlock.FACING, Direction.NORTH));
        helper.setBlock(mercurySelector, BlockRegistry.MERCURY_SELECTOR.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.NORTH));
        helper.setBlock(collector, BlockRegistry.COLLECTOR.get().defaultBlockState()
                .setValue(SulfurRegulatorBlock.FACING, Direction.EAST));

        setSaltDomain(helper, saltSelector, SaltDomain.METALLIC);
        setMercuryTier(helper, mercurySelector, MercuryTier.CRUDE);
        setSulfur(helper, regulator, SulfurAspect.FIXATIVE, 3);
        insertInto(helper, salt, principleSalt(SaltDomain.METALLIC, 4));
        insertInto(helper, mercury, principleMercury(MercuryTier.CRUDE, 4));
        insertInto(helper, sulfur, principleSulfur(SulfurAspect.FIXATIVE, 9));

        IncubationPedestalBlockEntity controller = helper.getBlockEntity(chamber, IncubationPedestalBlockEntity.class);
        controller.rescan();
        ApparatusNetwork network = controller.getLastScan();
        helper.assertTrue(network != null && controller.evaluate(network).valid(),
                "Shared vessels and regulators must work with the incubator, problems: "
                        + (network == null ? "null scan" : controller.evaluate(network).problems()));
        var profile = controller.getCachedProfile(network);
        helper.assertTrue(profile != null && profile.configError() == null && profile.recipe() != null,
                "Incubator must resolve the same shared vessel/regulator setup");
        helper.succeed();
    }

    public static void attunedRodScansForTarget(GameTestHelper helper) {
        Rig rig = buildRig(helper);
        configureIron(helper, rig);
        insertRod(helper, rig, ItemRegistry.DIVINATION_ROD_T1.get());
        DivinationCradleBlockEntity cradle = cradle(helper, rig);
        tick(cradle, 40);
        ItemStack ironRod = cradle.getRod();
        helper.assertTrue(ironRod.has(DataComponentRegistry.DIVINATION_LINKED_TAG),
                "Setup rod must be attuned to the iron tag");
        TagKey<Block> ironTag = ironRod.get(DataComponentRegistry.DIVINATION_LINKED_TAG);
        Set<Block> ironTargets = blockTargetsForTag(ironTag);
        helper.assertTrue(ironTargets.contains(Blocks.IRON_ORE) && ironTargets.contains(Blocks.DEEPSLATE_IRON_ORE),
                "Iron tag attunement must scan both stone and deepslate iron ore, got " + ironTargets);

        // Actually run the scan around a placed iron ore in the test world.
        BlockPos orePos = new BlockPos(8, 2, 2);
        helper.setBlock(orePos, Blocks.IRON_ORE);
        BlockPos absOre = helper.absolutePos(orePos);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(absOre.getX() + 2.5, absOre.getY(), absOre.getZ() + 2.5);
        ScanManager.get().beginScan(player, ironTargets, 16, 1);
        BlockPos result = ScanManager.get().finishScan(player);
        helper.assertTrue(absOre.equals(result),
                "Attuned rod scan must find the placed iron ore, got " + result);

        // Block target: quartz recipe -> linked block -> scan targets include the block.
        cradle.extractRodForPlayer();
        configure(helper, rig, SaltDomain.CRYSTALLINE, MercuryTier.CRUDE, SulfurAspect.VITREOUS, 1, 5, 5, 10);
        insertRod(helper, rig, ItemRegistry.DIVINATION_ROD_T1.get());
        tick(cradle, 40);
        ItemStack quartzRod = cradle.getRod();
        helper.assertTrue(quartzRod.has(DataComponentRegistry.DIVINATION_LINKED_BLOCK),
                "Quartz rod must be attuned to a linked block");
        Identifier blockId = BuiltInRegistries.BLOCK.getKey(quartzRod.get(DataComponentRegistry.DIVINATION_LINKED_BLOCK).value());
        Set<Block> quartzTargets = DivinationRodItem.getScanTargetsForId(blockId);
        helper.assertTrue(quartzTargets.contains(Blocks.NETHER_QUARTZ_ORE),
                "Block-attuned quartz rod must scan nether quartz ore, got " + quartzTargets);
        helper.succeed();
    }

    private static Set<Block> blockTargetsForTag(TagKey<Block> tag) {
        return Set.copyOf(BuiltInRegistries.BLOCK.get(tag)
                .map(holders -> holders.stream().map(holder -> holder.value()).toList())
                .orElse(List.of()));
    }
}
