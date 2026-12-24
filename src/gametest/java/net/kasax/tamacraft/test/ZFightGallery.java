package net.kasax.tamacraft.test;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.kasax.tamacraft.block.PetBathBlock;
import net.kasax.tamacraft.block.PetIncubatorBlockEntity;
import net.kasax.tamacraft.block.PetPortraitBlock;
import net.kasax.tamacraft.block.PetPortraitBlockEntity;
import net.kasax.tamacraft.block.PlushBlock;
import net.kasax.tamacraft.block.RunningWheelBlock;
import net.kasax.tamacraft.block.ToyBoxBlock;
import net.kasax.tamacraft.item.TamaEggItem;
import net.kasax.tamacraft.pet.PetSpecies;
import net.kasax.tamacraft.pet.TamaPet;
import net.kasax.tamacraft.registry.ModBlocks;
import net.kasax.tamacraft.registry.ModEntities;
import net.kasax.tamacraft.registry.ModItems;
import net.kasax.tamacraft.registry.ModTab;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.ShelfBlock;
import net.minecraft.world.level.block.entity.ShelfBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Pictures of everything the mod draws, for the eye check after a change to a model: near, and 10 to 25 blocks away. The world
 * stands still and each view is taken several times with the camera a few millimetres further: what jumps between them flickers
 * in the game. Only on request: {@code ./gradlew runClientGameTest -Ptests=zfight}. ZFightTest does the calculation.
 * {@code -Ptests=plush}: only the plushies, one picture per view, in every place where they are drawn (see PlushItemTest).
 */
public class ZFightGallery implements FabricClientGameTest {
    private static final int Y = -60;   // flat world ground is at y=-61
    private static final double EYES = 1.62;

    private ClientGameTestContext ctx;
    private TestServerContext server;

    @Override
    public void runTest(ClientGameTestContext context) {
        String tests = System.getProperty("tama.tests", "all");
        if (!tests.contains("zfight") && !tests.contains("plush")) {
            return;
        }
        this.ctx = context;
        ctx.getInput().resizeWindow(1280, 800);
        hud(false);
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            this.server = sp.getServer();
            cmd("gamemode creative @p");
            cmd("time set noon");
            cmd("weather clear");
            cmd("gamerule advance_time false");
            ctx.waitTicks(40);
            if (tests.contains("zfight")) {
                pets();
                petsFar();
                blocks();
                furniture();
                together();
                items();
            }
            if (tests.contains("plush")) {
                plushies();
            }
        }
    }

    // ------------------------------------------------------------------ helpers

    private void hud(boolean visible) {
        ctx.runOnClient(mc -> {
            if (mc.gui.hud.isHidden() == visible) {
                mc.gui.hud.toggle();
            }
        });
    }

    private void fov(int degrees) {
        ctx.runOnClient(mc -> mc.options.fov().set(degrees));
    }

    private void cmd(String c) {
        this.server.runCommand(c);
    }

    private static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().get(0);
    }

    /** Looks from {@code height} above the ground at a point {@code far} blocks south of the camera, {@code at} above the ground. */
    private void look(double x, double height, double z, double far, double at) {
        double pitch = Math.toDegrees(Math.atan2(height - at, far));
        cmd(String.format(java.util.Locale.ROOT, "tp @p %.4f %.4f %.4f 0 %.3f", x, Y + height - EYES, z, pitch));
        server.runOnServer(s -> {
            player(s).getAbilities().flying = true;
            player(s).onUpdateAbilities();
        });
    }

    /** The same view {@code frames} times, each a few millimetres further to the side and closer. */
    private void series(String name, int frames, double x, double height, double z, double far, double at) {
        for (int i = 0; i < frames; i++) {
            look(x + i * 0.004, height, z + i * 0.003, far, at);
            ctx.waitTicks(i == 0 ? 6 : 3);
            ctx.takeScreenshot(TestScreenshotOptions.of(name + "_" + i).disableCounterPrefix());
        }
    }

    private void freeze(boolean on) {
        cmd(on ? "tick freeze" : "tick unfreeze");
        ctx.waitTicks(2);
    }

    private void clear() {
        server.runOnServer(s -> {
            for (Entity e : s.overworld().getEntitiesOfClass(Entity.class, player(s).getBoundingBox().inflate(80))) {
                if (!(e instanceof Player)) {
                    e.discard();
                }
            }
        });
        cmd("fill -20 " + Y + " -20 20 " + (Y + 8) + " 20 air");
    }

    private static TamaPet spawn(ServerLevel level, ServerPlayer owner, PetSpecies s, double x, double y, double z, float yaw) {
        TamaPet pet = ModEntities.type(s).create(level, EntitySpawnReason.COMMAND);
        pet.snapTo(x, y, z, yaw, 0);
        pet.setYHeadRot(yaw);
        pet.setYBodyRot(yaw);
        pet.tame(owner);
        pet.setNoAi(true);
        level.addFreshEntity(pet);
        return pet;
    }

    /** Standing with a backpack, sitting with a backpack, asleep, scared. */
    private static void pose(TamaPet pet, int pose) {
        switch (pose) {
            case 0 -> pet.equipBackpack();
            case 1 -> {
                pet.equipBackpack();
                pet.setInSittingPose(true);
            }
            case 2 -> pet.setSleeping(true);
            default -> pet.setFlag(TamaPet.F_SCARED, true);
        }
    }

    // ------------------------------------------------------------------ scenes

    private void pets() {
        fov(40);
        for (PetSpecies species : PetSpecies.values()) {
            for (int view = 0; view < 3; view++) {
                clear();
                float yaw = new float[]{25, 155, 90}[view];
                server.runOnServer(s -> {
                    for (int i = 0; i < 4; i++) {
                        pose(spawn(s.overworld(), player(s), species, -1.45 + i * 1.3, Y, 0.5, yaw), i);
                    }
                });
                ctx.waitTicks(20);
                freeze(true);
                series("z1_" + species.id() + "_" + new String[]{"back", "front", "side"}[view], 3, 0.5, 1.7, -4, 4.5, 0.42);
                freeze(false);
            }
        }
    }

    private void petsFar() {
        clear();
        server.runOnServer(s -> {
            PetSpecies[] all = PetSpecies.values();
            for (int i = 0; i < 40; i++) {
                // four rows on steps, turned a little more from pet to pet
                BlockPos step = new BlockPos(0, Y + i / 10 - 1, i / 10 * 2 + 1);
                if (i % 10 == 0) {
                    for (int x = -9; x <= 9; x++) {
                        s.overworld().setBlockAndUpdate(step.offset(x, 0, 0), Blocks.SMOOTH_QUARTZ.defaultBlockState());
                    }
                }
                pose(spawn(s.overworld(), player(s), all[i % 10], -6.7 + i % 10 * 1.6, step.getY() + 1, step.getZ() + 0.5, i % 2 == 0 ? 25 : 150), i / 10);
            }
        });
        ctx.waitTicks(20);
        freeze(true);
        fov(30);
        series("z2_far10_left", 4, -3.5, 3.5, -8.5, 13, 1.7);
        series("z2_far10_right", 4, 4.5, 3.5, -8.5, 13, 1.7);
        series("z2_far16", 4, 0.5, 4.5, -14.5, 19, 1.7);
        series("z2_far25", 4, 0.5, 6, -23.5, 28, 1.7);
        freeze(false);
    }

    private void blocks() {
        clear();
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            ServerPlayer p = player(s);
            Direction[] turns = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
            for (int i = 0; i < 4; i++) {
                level.setBlockAndUpdate(new BlockPos(i * 2 - 3, Y, 2), ModBlocks.RUNNING_WHEEL.defaultBlockState().setValue(RunningWheelBlock.FACING, turns[i]));
                BlockState nest = ModBlocks.DRAGON_NEST.defaultBlockState();
                level.setBlockAndUpdate(new BlockPos(i * 2 - 3, Y, 0), nest.hasProperty(HorizontalDirectionalBlock.FACING)
                        ? nest.setValue(HorizontalDirectionalBlock.FACING, turns[i]) : nest);
            }
            PetSpecies[] all = PetSpecies.values();
            for (int i = 0; i < 10; i++) {
                level.setBlockAndUpdate(new BlockPos(i - 5, Y + 1, 5), Blocks.SMOOTH_QUARTZ.defaultBlockState());
                level.setBlockAndUpdate(new BlockPos(i - 5, Y + 2, 5), ModBlocks.PLUSHES.get(all[i]).defaultBlockState().setValue(PlushBlock.ROTATION, i % 2 == 0 ? 7 : 1));
                level.setBlockAndUpdate(new BlockPos(i - 5, Y + 3, 7), Blocks.SMOOTH_QUARTZ.defaultBlockState());
                level.setBlockAndUpdate(new BlockPos(i - 5, Y + 4, 7), Blocks.SMOOTH_QUARTZ.defaultBlockState());
                BlockPos picture = new BlockPos(i - 5, Y + 4, 6);
                level.setBlockAndUpdate(picture, ModBlocks.PET_PORTRAIT.defaultBlockState().setValue(PetPortraitBlock.FACING, Direction.NORTH));
                TamaPet model = spawn(level, p, all[i], 0, Y + 8, -10, 0);
                model.setCustomName(net.minecraft.network.chat.Component.literal(all[i].names().getFirst()));
                if (i % 2 == 1) {
                    model.equipBackpack();
                }
                ((PetPortraitBlockEntity) level.getBlockEntity(picture)).paint(model);
                model.discard();
            }
            level.setBlockAndUpdate(new BlockPos(5, Y, 0), ModBlocks.PET_INCUBATOR.defaultBlockState());
            TamaPet penguin = spawn(level, p, PetSpecies.FROST_PENGUIN, 0, Y + 8, -10, 0);
            ((PetIncubatorBlockEntity) level.getBlockEntity(new BlockPos(5, Y, 0))).insert(TamaEggItem.fromPet(penguin), null);
            penguin.discard();
            level.setBlockAndUpdate(new BlockPos(-5, Y, 0), ModBlocks.TREAT_DISPENSER.defaultBlockState());
            level.setBlockAndUpdate(new BlockPos(5, Y, 2), ModBlocks.TOY_BOX.defaultBlockState());
            level.setBlockAndUpdate(new BlockPos(-5, Y, 2), ModBlocks.PET_BATH.defaultBlockState());
        });
        ctx.waitTicks(20);
        freeze(true);
        fov(40);
        series("z3_blocks_left", 3, -2.0, 2.6, -4, 5.5, 0.5);
        series("z3_blocks_right", 3, 3.0, 2.6, -4, 5.5, 0.5);
        series("z3_plushies_left", 3, -2.5, 3.2, 1.0, 4.5, 2.4);
        series("z3_plushies_right", 3, 2.5, 3.2, 1.0, 4.5, 2.4);
        series("z3_portraits_left", 3, -2.5, 4.6, 2.5, 4.4, 4.45);
        series("z3_portraits_right", 3, 2.5, 4.6, 2.5, 4.4, 4.45);
        fov(30);
        series("z3_far10", 4, 0.5, 3.5, -9.5, 12, 2);
        series("z3_far25", 4, 0.5, 5, -23.5, 27, 2);
        freeze(false);
    }

    /** Every pet asleep in the nest, the basket and the bed, in the bath, in the house and running in the wheel. */
    private void furniture() {
        for (int half = 0; half < 2; half++) {
            clear();
            Block[] rows = half == 0 ? new Block[]{ModBlocks.DRAGON_NEST, ModBlocks.PET_BASKET, ModBlocks.PET_BED}
                    : new Block[]{ModBlocks.PET_BATH, ModBlocks.RUNNING_WHEEL, ModBlocks.PET_HOUSE};
            server.runOnServer(s -> {
                PetSpecies[] all = PetSpecies.values();
                for (int row = 0; row < 3; row++) {
                    for (int i = 0; i < 10; i++) {
                        BlockPos pos = new BlockPos(i - 5, Y + row, row * 2 + 1);
                        s.overworld().setBlockAndUpdate(pos.below(), Blocks.SMOOTH_QUARTZ.defaultBlockState());
                        use(s.overworld(), player(s), rows[row], pos, all[i], i % 2 == 0 ? 20 : 145);
                    }
                }
            });
            ctx.waitTicks(30);
            freeze(true);
            String name = half == 0 ? "z8_beds" : "z8_bath_wheel_house";
            fov(40);
            series(name + "_left", 3, -2.5, 2.9, -4, 5.5, 0.9);
            series(name + "_right", 3, 2.5, 2.9, -4, 5.5, 0.9);
            fov(30);
            series(name + "_far10", 3, 0, 4, -10.5, 13, 1.3);
            series(name + "_far20", 3, 0, 5, -20.5, 23, 1.3);
            freeze(false);
        }
    }

    private static TamaPet use(ServerLevel level, ServerPlayer owner, Block furniture, BlockPos pos, PetSpecies species, float yaw) {
        BlockState state = furniture.defaultBlockState();
        if (furniture == ModBlocks.PET_BATH) {
            state = state.setValue(PetBathBlock.FILLED, true);
        }
        level.setBlockAndUpdate(pos, state);
        double height = furniture == ModBlocks.RUNNING_WHEEL ? 0.13 : furniture == ModBlocks.PET_HOUSE ? 1 / 16.0 : 0;
        if (furniture == ModBlocks.RUNNING_WHEEL) {
            yaw = state.getValue(RunningWheelBlock.FACING).getClockWise().toYRot();
            RunningWheelBlock.setRunning(level, pos, true);
        }
        TamaPet pet = spawn(level, owner, species, pos.getX() + 0.5, pos.getY() + height, pos.getZ() + 0.5, yaw);
        if (furniture == ModBlocks.RUNNING_WHEEL) {
            pet.setFlag(TamaPet.F_RUNNING, true);
        } else if (furniture == ModBlocks.PET_BATH) {
            pet.setFlag(TamaPet.F_BATHING, true);
        } else if (furniture == ModBlocks.PET_HOUSE) {
            pet.setInSittingPose(true);
        } else {
            pet.setSleeping(true);
        }
        return pet;
    }

    /**
     * What only meets by chance: pets that lie or sit exactly straight in their nest and house, plushies that touch each other,
     * blocks on an open toy box and wheels in a square.
     */
    private void together() {
        clear();
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            ServerPlayer p = player(s);
            for (int i = 0; i < 40; i++) {
                level.setBlockAndUpdate(new BlockPos(i % 10 - 5, Y + i / 10 - 1, i / 10 * 2 + 1), Blocks.SMOOTH_QUARTZ.defaultBlockState());
                level.setBlockAndUpdate(new BlockPos(i % 10 - 5, Y + 2, 8), Blocks.SMOOTH_QUARTZ.defaultBlockState());
            }
            for (int i = 0; i < 8; i++) {
                use(level, p, ModBlocks.DRAGON_NEST, new BlockPos(i - 4, Y, 1), i < 4 ? PetSpecies.MIMIC : PetSpecies.HEX_TOAD, i % 4 * 90);
            }
            for (int i = 0; i < 4; i++) {
                // seen from the side where the backpack touches the roof
                use(level, p, ModBlocks.PET_HOUSE, new BlockPos(new int[]{-5, -3, 2, 4}[i], Y + 1, 3), PetSpecies.SCULK_WISP, i < 2 ? 90 : 270).equipBackpack();
            }
            PetSpecies[] plushies = {PetSpecies.HEX_TOAD, PetSpecies.HEX_TOAD, PetSpecies.TIDE_DRAGON, PetSpecies.DESERT_DRAGON,
                    PetSpecies.EMBER_PUP, PetSpecies.HEX_TOAD, PetSpecies.VOID_KITTEN, PetSpecies.VOID_KITTEN};
            int[] turns = {10, 4, 12, 4, 12, 4, 12, 4};
            for (int i = 0; i < 8; i++) {
                level.setBlockAndUpdate(new BlockPos(i + i / 2 - 5, Y + 2, 5), ModBlocks.PLUSHES.get(plushies[i]).defaultBlockState().setValue(PlushBlock.ROTATION, turns[i]));
            }
            Block[] onTop = {ModBlocks.PET_BASKET, ModBlocks.TREAT_DISPENSER, ModBlocks.PET_BATH};
            for (int i = 0; i < 3; i++) {
                BlockPos box = new BlockPos(i * 2 - 5, Y + 3, 7);
                level.setBlockAndUpdate(box, ModBlocks.TOY_BOX.defaultBlockState().setValue(ToyBoxBlock.OPEN, true));
                level.setBlockAndUpdate(box.above(), onTop[i].defaultBlockState());
            }
            Direction[] facing = {Direction.NORTH, Direction.EAST, Direction.WEST, Direction.NORTH};
            for (int i = 0; i < 4; i++) {
                level.setBlockAndUpdate(new BlockPos(i % 2 + 1, Y + 3, i / 2 + 7), ModBlocks.RUNNING_WHEEL.defaultBlockState().setValue(RunningWheelBlock.FACING, facing[i]));
            }
        });
        ctx.waitTicks(30);
        freeze(true);
        fov(40);
        series("z9_together_left", 3, -2.0, 3.4, -4, 5.5, 1.2);
        series("z9_together_right", 3, 2.5, 3.4, -4, 5.5, 1.2);
        fov(25);
        series("z9_together_plushies", 3, 0, 4.6, 0, 5.5, 2.9);
        series("z9_together_top", 3, 0, 5.8, 0, 7.5, 3.9);
        fov(30);
        series("z9_together_far10", 3, 0, 5, -9.5, 13, 2);
        series("z9_together_far20", 3, 0, 6, -19.5, 23, 2);
        freeze(false);
    }

    private static List<ItemStack> everyItem() {
        List<ItemStack> out = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("tamacraft")) {
                out.add(new ItemStack(item));
            }
        }
        return out;
    }

    private void items() {
        clear();
        List<ItemStack> all = everyItem();
        int rows = (all.size() + 11) / 12;
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            for (int i = 0; i < rows * 12; i++) {
                BlockPos wall = new BlockPos(i % 12 - 6, Y + i / 12, 6);
                level.setBlockAndUpdate(wall, Blocks.SMOOTH_QUARTZ.defaultBlockState());
                if (i < all.size()) {
                    ItemFrame frame = new ItemFrame(level, wall.north(), Direction.NORTH);
                    frame.setItem(all.get(i));
                    level.addFreshEntity(frame);
                }
            }
        });
        ctx.waitTicks(20);
        freeze(true);
        fov(40);
        for (int row = 0; row < rows; row++) {
            series("z4_frames_" + row + "_left", 3, -3.0, row + 0.5, 1.5, 4.5, row + 0.5);
            series("z4_frames_" + row + "_right", 3, 3.0, row + 0.5, 1.5, 4.5, row + 0.5);
        }
        fov(30);
        series("z4_frames_far10", 3, 0, 3, -4.5, 10.5, 3);
        series("z4_frames_far25", 3, 0, 3, -19.5, 25.5, 3);
        freeze(false);

        clear();
        server.runOnServer(s -> {
            for (int i = 0; i < all.size(); i++) {
                ItemEntity item = new ItemEntity(s.overworld(), i % 12 * 0.8 - 3.9, Y, 0.5 + i / 12 * 0.8, all.get(i), 0, 0, 0);
                item.setPickUpDelay(32767);
                s.overworld().addFreshEntity(item);
            }
        });
        ctx.waitTicks(20);
        freeze(true);
        fov(40);
        series("z5_ground_left", 3, -2, 3, -3, 4.8, 0.2);
        series("z5_ground_right", 3, 3, 3, -3, 4.8, 0.2);
        freeze(false);

        clear();
        List<ItemStack> held = List.of(new ItemStack(ModBlocks.RUNNING_WHEEL), new ItemStack(ModBlocks.DRAGON_NEST),
                new ItemStack(ModBlocks.PLUSHES.get(PetSpecies.HEX_TOAD)), new ItemStack(ModBlocks.PLUSHES.get(PetSpecies.VOID_KITTEN)),
                new ItemStack(ModBlocks.PLUSHES.get(PetSpecies.EMBER_PUP)), new ItemStack(ModItems.TAMA_PAGER), new ItemStack(ModBlocks.PET_INCUBATOR),
                new ItemStack(ModBlocks.TREAT_DISPENSER));
        fov(70);
        for (int i = 0; i < held.size(); i += 2) {
            hands("z6_hand_" + i / 2, held.get(i), held.get(i + 1));
        }
        server.runOnServer(s -> {
            player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player(s).setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        });
        hud(true);
        for (int row = 0; row < 3; row++) {
            creativeTab("z7_inventory_" + row, row * 4);
        }
        ctx.runOnClient(mc -> mc.gui.setScreen(null));
        hud(false);
        fov(60);
    }

    /** Something in each hand, as the player sees it and from outside. */
    private void hands(String name, ItemStack main, ItemStack off) {
        server.runOnServer(s -> {
            player(s).setItemInHand(InteractionHand.MAIN_HAND, main);
            player(s).setItemInHand(InteractionHand.OFF_HAND, off);
        });
        hud(true);
        look(0.5, 1.7, 0.5, 5, 1.2);
        ctx.waitTicks(15);
        noMessages();
        ctx.takeScreenshot(TestScreenshotOptions.of(name + "_first").disableCounterPrefix());
        hud(false);
        for (CameraType type : new CameraType[]{CameraType.THIRD_PERSON_BACK, CameraType.THIRD_PERSON_FRONT}) {
            ctx.runOnClient(mc -> mc.options.setCameraType(type));
            ctx.waitTicks(4);
            ctx.takeScreenshot(TestScreenshotOptions.of(name + (type == CameraType.THIRD_PERSON_BACK ? "_back" : "_front")).disableCounterPrefix());
        }
        ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
    }

    /** Takes chat lines and toasts off the screen. */
    private void noMessages() {
        ctx.runOnClient(mc -> {
            mc.gui.toastManager().clear();
            mc.gui.hud.getChat().clearMessages(true);
        });
        ctx.waitTick();
    }

    /** The mod's creative tab, scrolled {@code down} rows. */
    private void creativeTab(String name, int down) {
        noMessages();
        ctx.runOnClient(mc -> {
            CreativeModeInventoryScreen inv = new CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), false);
            mc.gui.setScreen(inv);
            inv.setSelectedTab(BuiltInRegistries.CREATIVE_MODE_TAB.getValueOrThrow(ModTab.KEY));
            for (int i = 0; i < down; i++) {
                inv.mouseScrolled(0, 0, 0, -1);
            }
        });
        ctx.waitTicks(2);
        ctx.getInput().setCursorPos(1, 1);      // no tooltip in front of the items
        ctx.waitTicks(3);
        ctx.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix());
    }

    // ------------------------------------------------------------------ plushies

    /** All ten as blocks and in item frames, on shelves and on the ground, in a pet's mouth, in both hands and on the head, in slots. */
    private void plushies() {
        PetSpecies[] species = PetSpecies.values();
        List<ItemStack> all = new ArrayList<>();
        for (PetSpecies s : species) {
            all.add(new ItemStack(ModBlocks.PLUSHES.get(s)));
        }
        fov(40);
        clear();
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            for (int i = 0; i < 30; i++) {
                BlockPos wall = new BlockPos(4 - i % 10, Y + i / 10, 6);
                level.setBlockAndUpdate(wall, Blocks.SMOOTH_QUARTZ.defaultBlockState());
                if (i < 10) {
                    level.setBlockAndUpdate(wall.north(), ModBlocks.PLUSHES.get(species[i]).defaultBlockState().setValue(PlushBlock.ROTATION, 7 + i % 2 * 2));
                } else {
                    ItemFrame frame = new ItemFrame(level, wall.north(), Direction.NORTH);
                    frame.setItem(all.get(i % 10));
                    frame.setRotation(i < 20 ? 0 : i);
                    level.addFreshEntity(frame);
                }
            }
        });
        halves("p1_blocks_and_frames", 1, 1.6, 4.6, 1.5);

        clear();
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            for (int i = 0; i < 10; i++) {
                BlockPos shelf = new BlockPos(new int[]{2, 1, -2, -3}[i / 3], Y + 1, 5);
                level.setBlockAndUpdate(shelf, Blocks.OAK_SHELF.defaultBlockState().setValue(ShelfBlock.FACING, Direction.NORTH));
                ((ShelfBlockEntity) level.getBlockEntity(shelf)).setItem(i % 3, all.get(i));
                ItemEntity item = new ItemEntity(level, (4.5 - i) * 0.8, Y, 4.4, all.get(i), 0, 0, 0);
                item.setPickUpDelay(32767);
                level.addFreshEntity(item);
            }
        });
        halves("p2_shelves_and_ground", 0.8, 1.7, 4.2, 0.9);

        clear();
        server.runOnServer(s -> {
            for (int i = 0; i < 10; i++) {
                spawn(s.overworld(), player(s), species[i], (4.5 - i) * 0.95, Y, 5, 150).setCarried(all.get((i + 3) % 10));
            }
        });
        halves("p3_mouth", 0.95, 1.1, 4.2, 0.5);

        clear();
        for (int i = 0; i < 10; i++) {
            ItemStack hat = all.get((i + 3) % 10);
            server.runOnServer(s -> player(s).setItemSlot(EquipmentSlot.HEAD, hat));
            hands("p4_hands_" + i, all.get(i), all.get((i + 5) % 10));
        }
        server.runOnServer(s -> {
            for (int i = 0; i < 9; i++) {
                player(s).getInventory().setItem(i, all.get(i));
            }
        });
        hud(true);
        ctx.getInput().resizeWindow(1920, 1200);    // bigger slots
        creativeTab("p5_slots", (ModItems.TAB_ORDER.size() + ModBlocks.BLOCK_ITEMS.indexOf(all.getFirst().getItem())) / 9);
        ctx.runOnClient(mc -> mc.gui.setScreen(null));
        ctx.getInput().resizeWindow(1280, 800);
        hud(false);
    }

    /** Two pictures of a row of ten things that stand {@code gap} apart, the first one on the left. */
    private void halves(String name, double gap, double height, double far, double at) {
        ctx.waitTicks(20);
        freeze(true);
        for (int half = 0; half < 2; half++) {
            look((half == 0 ? 2.5 : -2.5) * gap, height, 5 - far, far, at);
            ctx.waitTicks(6);
            ctx.takeScreenshot(TestScreenshotOptions.of(name + "_" + half).disableCounterPrefix());
        }
        freeze(false);
    }
}
