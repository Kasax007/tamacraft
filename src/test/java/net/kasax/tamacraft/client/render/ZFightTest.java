package net.kasax.tamacraft.client.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.function.DoubleFunction;
import net.kasax.tamacraft.client.model.PetModel;
import net.kasax.tamacraft.pet.PetSpecies;
import net.kasax.tamacraft.pet.TamaPet;
import net.minecraft.SharedConstants;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * No z-fighting: this puts all models together the way the game draws them and looks for faces that lie in (nearly) the same
 * plane where a player can see them. Such spots flicker, and the more the further away one stands.
 *
 * <p>If it finds one: lift the detail by 0.15 to 0.25 pixels, or cut away the part nobody sees. Models come from the scripts
 * in tools/, so change them there. The rules are in docs/ART.md.
 */
class ZFightTest {
    /** Items and the relief in the portrait are small and looked at from near: a quarter of the usual distance is plenty. */
    private static final float SMALL = Overlaps.NEAR / 4;
    /** A squeezed plush is flatter than usual, for a moment. */
    private static final float SQUEEZED = 0.8F * Overlaps.NEAR;

    /** Spots that may stay, as "place: face | face" (regular expression), each with its reason. */
    private static final Map<String, String> ALLOWED = Map.of(
            "sculk_wisp in pet_house.*: block#2[34] .* up \\| .* top", "The wisp is taller than the house and floats up and down through its roof. "
                    + "The faces pass each other within a moment, they never stay level.");

    private static final Direction[] FACINGS = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    /** The faces a pet makes: painted on, one texture each. */
    private static final List<String> EXPRESSIONS = List.of("normal", "happy", "sad", "angry", "love", "blink", "sleep");

    @BeforeAll
    static void start() {
        PrintStream out = System.out, err = System.err;     // the game puts its own streams there
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        System.setOut(out);
        System.setErr(err);
    }

    // ------------------------------------------------------------------ models

    @Test
    void everyJsonModel() {
        Findings found = new Findings();
        int n = 0;
        for (String folder : List.of("block", "item")) {
            for (String name : Scenes.files("models/" + folder)) {
                List<Face> faces = JsonModel.load("tamacraft:" + folder + "/" + name).faces();
                found.addAll(folder + "/" + name, Overlaps.find(faces));
                n += faces.isEmpty() ? 0 : 1;
            }
        }
        assertTrue(n > 20, "Only " + n + " models found");
        found.none();
    }

    /** Outside its texture a face shows whatever happens to lie next to it on the game's big texture sheet. */
    @Test
    void facesStayOnTheirTexture() {
        List<String> wrong = new ArrayList<>();
        for (String folder : List.of("block", "item")) {
            for (String name : Scenes.files("models/" + folder)) {
                for (Face f : JsonModel.load("tamacraft:" + folder + "/" + name).faces()) {
                    for (int i = 0; i < 4; i++) {
                        if (Math.min(f.u[i], f.w[i]) < -0.0001F || Math.max(f.u[i], f.w[i]) > 1.0001F) {
                            wrong.add(folder + "/" + name + " " + f.name);
                            break;
                        }
                    }
                }
            }
        }
        assertEquals(List.of(), wrong, "Faces with texture coordinates outside 0..16");
    }

    /**
     * Blocks and their neighbours: a face on the border that looks inwards would lie in the same plane as the side of the block
     * next to it, and look the same way. So there must not be any, and nothing may stick out of its block.
     */
    @Test
    void blocksKeepAwayFromTheirNeighbours() {
        List<String> wrong = new ArrayList<>();
        for (String block : Scenes.files("blockstates")) {
            Scenes.states(block).forEach((state, faces) -> {
                boolean lid = block.equals("toy_box") && state.contains("open=true");      // stands up while the box is open
                for (Face f : faces) {
                    for (int axis = 0; axis < 3; axis++) {
                        float to = f.normal.get(axis), low = 99, high = -99;
                        for (Vector3f corner : f.v) {
                            low = Math.min(low, corner.get(axis));
                            high = Math.max(high, corner.get(axis));
                        }
                        if (to > 0.99F && Math.abs(low) < Overlaps.NEAR || to < -0.99F && Math.abs(high - 16) < Overlaps.NEAR) {
                            wrong.add(state + " " + f.name + " looks inwards");
                        }
                        if (low < -0.001F || high > 16.001F && !(lid && axis == 1)) {
                            wrong.add(state + " " + f.name + " sticks out");
                        }
                    }
                }
            });
        }
        assertEquals(List.of(), wrong, "Faces that can meet those of a neighbour");
    }

    // ------------------------------------------------------------------ blocks and what their renderers add

    @Test
    void runningWheel() {
        Findings found = new Findings();
        for (Direction facing : FACINGS) {
            for (int place = 0; place < 2; place++) {
                for (int i = 0; i < 24; i++) {
                    found.addAll("wheel facing " + facing, Overlaps.find(wheel(facing, place, i * 0.2618F)));
                }
            }
        }
        found.none();
    }

    /** A wheel is wider than a block, so wheels side by side reach into each other. Standing still or turning alike. */
    @Test
    void runningWheelsSideBySide() {
        Findings found = new Findings();
        for (Direction facing : new Direction[]{Direction.NORTH, Direction.EAST}) {
            for (Direction other : FACINGS) {
                for (Direction to : Direction.values()) {
                    for (float angle : new float[]{0, 0.13F, 0.29F}) {
                        List<Face> next = Scenes.moved(wheel(other, 1, angle), p -> p.translate(to.getStepX(), to.getStepY(), to.getStepZ()));
                        List<Face> here = wheel(facing, 0, angle);
                        found.addAll("wheel facing " + facing + ", one facing " + other + " " + to + " of it",
                                Overlaps.find(here, Scenes.together(here, next), Overlaps.NEAR));
                    }
                }
            }
        }
        found.none();
    }

    /** The stand and the wheel; {@code place} 0 and 1 are neighbouring blocks. */
    private static List<Face> wheel(Direction facing, int place, float angle) {
        RunningWheelRenderer renderer = new RunningWheelRenderer(Scenes.CONTEXT);
        RunningWheelRenderer.State state = renderer.createRenderState();
        state.blockPos = new BlockPos(place, 0, 0);
        state.facing = facing;
        state.angle = angle;
        return Scenes.together(Scenes.states("running_wheel").get("running_wheel[facing=" + facing.getSerializedName() + "]"),
                Scenes.drawn("wheel ", (p, queue) -> renderer.submit(state, p, queue, null)));
    }

    @Test
    void eggInTheIncubator() {
        Findings found = new Findings();
        IncubatorRenderer renderer = new IncubatorRenderer(Scenes.CONTEXT);
        Scenes.states("pet_incubator").forEach((name, block) -> {
            for (int i = 0; i < 160; i++) {
                IncubatorRenderer.State state = renderer.createRenderState();
                state.hasEgg = true;
                state.color = 0xFFF4EEDC;
                state.progress = i % 5 / 4F;
                state.time = i * 1.37F;
                found.addAll(name, Overlaps.find(Scenes.together(block, Scenes.drawn("egg ", (p, queue) -> renderer.submit(state, p, queue, null)))));
            }
        });
        found.none();
    }

    @ParameterizedTest
    @EnumSource(PetSpecies.class)
    void plush(PetSpecies s) {
        Findings found = new Findings();
        PlushRenderer renderer = new PlushRenderer(Scenes.CONTEXT);
        for (float squish : new float[]{0, 0.25F, 0.5F, 0.75F, 1}) {
            PlushRenderer.State state = renderer.createRenderState();
            state.species = s;
            state.squish = squish;
            state.yaw = 180;
            List<Face> faces = Scenes.drawn("", (p, queue) -> renderer.submit(state, p, queue, null));
            faces.add(Scenes.floor());
            found.addAll(s.id() + " plush, squeezed by " + squish, Overlaps.find(faces, faces, squish > 0 ? SQUEEZED : Overlaps.NEAR));
        }
        found.none();
    }

    @ParameterizedTest
    @EnumSource(PetSpecies.class)
    void portrait(PetSpecies s) {
        Findings found = new Findings();
        PetPortraitRenderer renderer = new PetPortraitRenderer(Scenes.CONTEXT);
        PetStatues statues = new PetStatues(Scenes.CONTEXT::bakeLayer);
        List<Face> block = Scenes.together(Scenes.states("pet_portrait").get("pet_portrait[facing=north]"), List.of(Scenes.wall()));
        for (int flags : new int[]{0, TamaPet.F_BACKPACK}) {
            for (int i = 0; i < 8; i++) {
                PetPortraitRenderer.State state = renderer.createRenderState();
                state.species = s;
                state.pose = statues.newPose(s, flags);
                state.pose.sitting = false;
                state.pose.ageInTicks = i * 9.1F;
                state.name = FormattedCharSequence.EMPTY;
                state.nameWidth = 40;
                List<Face> drawn = Scenes.drawn("", (p, queue) -> renderer.submit(state, p, queue, null));
                List<Face> text = drawn.stream().filter(f -> f.name.equals("text")).toList();
                assertEquals(1, text.size(), "The name on the plate");
                String where = s.id() + " portrait" + (flags != 0 ? " with backpack" : "");
                found.addAll(where, Overlaps.find(drawn, Scenes.together(drawn, block), SMALL));
                found.addAll(where, Overlaps.find(text, Scenes.together(drawn, block), Overlaps.NEAR));
            }
        }
        found.none();
    }

    // ------------------------------------------------------------------ items

    @Test
    void itemsInItemFrames() {
        Findings found = new Findings();
        List<Face> frame = Scenes.frame(), wall = frame.stream().filter(f -> f.name.equals("the wall")).toList();
        for (String id : Scenes.files("items")) {
            Scenes.item(id, ItemDisplayContext.FIXED).forEach((name, item) -> {
                for (int turn = 0; turn < 8; turn++) {
                    for (boolean invisible : new boolean[]{false, true}) {
                        List<Face> faces = Scenes.inFrame(item, turn, invisible);
                        found.addAll(name + " in an " + (invisible ? "invisible " : "") + "item frame",
                                Overlaps.find(faces, invisible ? wall : frame, Scenes.together(faces, frame), Overlaps.NEAR));
                    }
                }
            });
        }
        found.none();
    }

    @Test
    void itemsOnShelves() {
        Findings found = new Findings();
        List<Face> shelf = Scenes.shelf();
        for (String id : Scenes.files("items")) {
            Scenes.item(id, ItemDisplayContext.ON_SHELF).forEach((name, item) -> {
                for (boolean bottom : new boolean[]{false, true}) {
                    List<Face> faces = Scenes.onShelf(item, bottom);
                    found.addAll(name + " on a shelf", Overlaps.find(faces, shelf, Scenes.together(faces, shelf), Overlaps.NEAR));
                }
            });
        }
        found.none();
    }

    /** In the hands of players with thick and thin arms. */
    @Test
    void itemsInHands() {
        Findings found = new Findings();
        for (boolean left : new boolean[]{false, true}) {
            ItemDisplayContext hand = left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            for (boolean slim : new boolean[]{false, true}) {
                List<Face> arm = Scenes.arm(left, slim);
                for (String id : Scenes.files("items")) {
                    Scenes.item(id, hand).forEach((name, item) -> {
                        List<Face> faces = Scenes.inHand(item, left, slim);
                        found.addAll(name + " in the " + (left ? "left" : "right") + " hand", Overlaps.find(faces, arm, Scenes.together(faces, arm), SMALL));
                    });
                }
            }
        }
        found.none();
    }

    /** By themselves, at the size they have in a hand, on the ground, in a frame ... */
    @Test
    void itemsEverywhere() {
        Findings found = new Findings();
        for (String id : Scenes.files("items")) {
            for (ItemDisplayContext place : ItemDisplayContext.values()) {
                Scenes.item(id, place).forEach((name, item) -> found.addAll(name + " " + place.getSerializedName(), Overlaps.find(item, item, SMALL)));
            }
        }
        found.none();
    }

    // ------------------------------------------------------------------ pets

    /**
     * Every pet in every pose, on the ground, with and without backpack. Moving parts pass through each other, which nobody
     * sees; so an overlap counts if it is still there a tick earlier or later, and if the two faces have different colours.
     */
    @ParameterizedTest
    @EnumSource(PetSpecies.class)
    @Execution(ExecutionMode.CONCURRENT)
    void petInEveryPose(PetSpecies s) {
        Findings found = new Findings();
        int[] poses = {0};
        PetPoses.all(s, (name, pose) -> {
            poses[0]++;
            lasting(found, s.id() + " " + name, s, pose, ticks -> List.of(Scenes.floor()));
        });
        assertTrue(poses[0] > 500, "Only " + poses[0] + " poses");
        found.none();
    }

    /** The faces a pet makes are painted on, so standing still with each of them is enough. */
    @ParameterizedTest
    @EnumSource(PetSpecies.class)
    @Execution(ExecutionMode.CONCURRENT)
    void petWithEveryFace(PetSpecies s) {
        Findings found = new Findings();
        for (String expression : EXPRESSIONS) {
            for (int flags : new int[]{0, TamaPet.F_BACKPACK}) {
                found.addAll(s.id() + " " + expression, Overlaps.find(PetPoses.faces(s, PetPoses.standing(s, flags), expression)));
            }
        }
        found.none();
    }

    /**
     * Only the outer sides of a pet are drawn, so that wings and leaves, which are two sheets, do not get a double edge. That
     * leaves no holes if both sheets have the same outline, and if the inner sides one can see are faces of their own.
     */
    @ParameterizedTest
    @EnumSource(PetSpecies.class)
    @Execution(ExecutionMode.CONCURRENT)
    void nobodySeesThroughAPet(PetSpecies s) {
        Set<String> holes = new TreeSet<>();
        for (String expression : EXPRESSIONS) {
            for (int flags : new int[]{0, TamaPet.F_BACKPACK}) {
                holes.addAll(Overlaps.holes(PetPoses.faces(s, PetPoses.standing(s, flags), expression)));
            }
        }
        assertTrue(holes.isEmpty(), () -> "One can look through these faces from behind, nothing is drawn there:\n  " + String.join("\n  ", holes));
    }

    /** Pets sit inside of these blocks, between cushions and in the water, turned any way they like. */
    @ParameterizedTest
    @EnumSource(PetSpecies.class)
    @Execution(ExecutionMode.CONCURRENT)
    void petInItsBed(PetSpecies s) {
        Findings found = new Findings();
        inside(found, s, "pet_bed[]", 0, p -> p.flags |= TamaPet.F_SLEEPING);
        inside(found, s, "pet_basket[facing=north]", 0, p -> p.flags |= TamaPet.F_SLEEPING);
        inside(found, s, "dragon_nest[]", 0, p -> p.flags |= TamaPet.F_SLEEPING);
        inside(found, s, "pet_house[facing=north]", 1, p -> p.flags |= TamaPet.F_SLEEPING);
        inside(found, s, "pet_house[facing=north]", 1, p -> p.sitting = true);
        inside(found, s, "pet_bath[filled=true]", 0, p -> p.flags |= TamaPet.F_BATHING);
        found.none();
    }

    /** {@code height}: how many pixels above the bottom of the block the pet sits. */
    private static void inside(Findings found, PetSpecies s, String state, float height, Consumer<PetRenderState> pose) {
        List<Face> block = Scenes.moved(Scenes.states(state.substring(0, state.indexOf('['))).get(state), p -> {
            p.rotateDegrees(Axis.YP, 33);
            p.translate(-0.5F, -height / 16, -0.5F);
        });
        block.add(Scenes.floor().moved(0, -height, 0));
        for (int i = 0; i < 24; i++) {
            PetRenderState p = PetPoses.standing(s, i % 2 == 0 ? TamaPet.F_BACKPACK : 0);
            p.ageInTicks = i * 17.3F;
            pose.accept(p);
            lasting(found, s.id() + " in " + state, s, p, ticks -> block);
        }
    }

    /** Running in the wheel, always straight across the axle. */
    @ParameterizedTest
    @EnumSource(PetSpecies.class)
    @Execution(ExecutionMode.CONCURRENT)
    void petInTheRunningWheel(PetSpecies s) {
        Findings found = new Findings();
        for (int i = 0; i < 48; i++) {
            PetRenderState pose = PetPoses.standing(s, TamaPet.F_RUNNING | (i % 2 == 0 ? TamaPet.F_BACKPACK : 0));
            pose.ageInTicks = i * 7.3F;
            int place = i / 2 % 2;
            lasting(found, s.id() + " in the running wheel", s, pose, ticks -> Scenes.moved(wheel(Direction.NORTH, place, (float) (pose.ageInTicks + ticks) * 0.32F), p -> {
                p.rotateDegrees(Axis.YP, 90);
                p.translate(-0.5F, -0.13F, -0.5F);
            }));
        }
        found.none();
    }

    /** What a pet carries in its mouth. */
    @ParameterizedTest
    @EnumSource(PetSpecies.class)
    void petWithItemInItsMouth(PetSpecies s) {
        Findings found = new Findings();
        PetModel model = PetPoses.model(s);
        PetHeldItemLayer layer = new PetHeldItemLayer(() -> model);
        for (int i = 0; i < 12; i++) {
            PetRenderState pose = PetPoses.standing(s, 0);
            pose.ageInTicks = i * 17.3F;
            pose.xRot = i % 4 * 10 - 15;
            List<Face> pet = PetPoses.faces(s, pose), item = new ArrayList<>();
            Scenes.carry(pose.heldItem, item);
            PoseStack p = PetPoses.place();
            layer.submit(p, Recorder.into(item, ""), 0, pose, 0, 0);
            assertEquals(2, item.size());
            found.addAll(s.id() + " with something in its mouth", Overlaps.find(item, pet, Scenes.together(item, pet), SMALL));
        }
        found.none();
    }

    /** {@code around}: what is around the pet that many ticks later. */
    private static void lasting(Findings found, String where, PetSpecies s, PetRenderState pose, DoubleFunction<List<Face>> around) {
        List<Overlaps.Spot> spots = visible(s, pose, around.apply(0));
        if (spots.isEmpty()) {
            return;
        }
        Set<String> near = new HashSet<>();
        for (float ticks : new float[]{-1, 1}) {
            visible(s, PetPoses.later(pose, ticks), around.apply(ticks)).forEach(spot -> near.add(spot.pair()));
        }
        found.addAll(where, spots.stream().filter(spot -> near.contains(spot.pair())).toList());
    }

    private static List<Overlaps.Spot> visible(PetSpecies s, PetRenderState pose, List<Face> around) {
        List<Face> pet = PetPoses.faces(s, pose);
        return Overlaps.find(pet, Scenes.together(pet, around), Overlaps.NEAR).stream().filter(spot -> spot.flicker() >= Overlaps.MIN_AREA).toList();
    }

    // ------------------------------------------------------------------ the calculation itself

    /** Would it find something? A small plate on a big one, at different heights and seen from different sides. */
    @Test
    void findsOverlaps() {
        assertEquals(1, Overlaps.find(List.of(plate(8, 0, 1, false), plate(3, 0, 1, false))).size(), "in the same plane");
        assertEquals(1, Overlaps.find(List.of(plate(8, 0, 1, false), plate(3, 0.05F, 1, false))).size(), "almost in the same plane");
        assertEquals(0, Overlaps.find(List.of(plate(8, 0, 1, false), plate(3, 0.15F, 1, false))).size(), "lifted");
        assertEquals(0, Overlaps.find(List.of(plate(8, 0, 1, false), plate(3, 0, -1, false))).size(), "back to back, each drawn from its own side");
        assertEquals(1, Overlaps.find(List.of(plate(8, 0, 1, true), plate(3, 0, -1, true))).size(), "back to back, both drawn from both sides");
        assertEquals(0, Overlaps.find(List.of(plate(8, 0, 1, false), plate(3, 0, 1, false), plate(9, 1, 1, false), plate(9, -1, -1, false),
                Face.solid("a wall in front", new Vector3f(0, 0, 1), new Vector3f(-90, -90, 0.5F), new Vector3f(90, -90, 0.5F), new Vector3f(90, 90, 0.5F),
                        new Vector3f(-90, 90, 0.5F)))).size(), "inside a wall");
    }

    /** Would it find a missing inner side? A closed box has none, but without its lid one looks at the other five from behind. */
    @Test
    void findsHoles() {
        assertEquals(List.of(), Overlaps.holes(box(EnumSet.allOf(Direction.class))));
        assertEquals(5, Overlaps.holes(box(EnumSet.complementOf(EnumSet.of(Direction.DOWN)))).size());
    }

    /** A mirrored model has its outer sides inside, and only those would be drawn. */
    @Test
    void findsModelsTurnedInsideOut() {
        PoseStack mirrored = new PoseStack();
        mirrored.scale(-1, 1, 1);
        assertThrows(IllegalStateException.class, () -> box(EnumSet.allOf(Direction.class), mirrored));
    }

    private static List<Face> box(Set<Direction> sides) {
        return box(sides, new PoseStack());
    }

    private static List<Face> box(Set<Direction> sides, PoseStack at) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("box", CubeListBuilder.create().addBox(0, 0, 0, 4, 4, 4, sides), PartPose.ZERO);
        List<Face> out = new ArrayList<>();
        Recorder.add(out, "", LayerDefinition.create(mesh, 16, 16).bakeRoot(), at, Pixels.WHITE, false, -1);
        return out;
    }

    /** A square with this half size at height {@code z} that looks up ({@code to} = 1) or down. */
    private static Face plate(float half, float z, int to, boolean bothSides) {
        return new Face("plate " + half + " at " + z, new Vector3f[]{new Vector3f(-half, half, z), new Vector3f(-half, -half, z), new Vector3f(half, -half, z),
                new Vector3f(half, half, z)}, new float[]{0, 0, 1, 1}, new float[]{0, 1, 1, 0}, new Vector3f(0, 0, to), bothSides, Pixels.WHITE,
                half > 5 ? 0xFF404040 : 0xFFC04040);
    }

    /** Collects everything a test finds, so that one run names all of it; the closest spot stands for each pair of faces. */
    private static final class Findings {
        private final Map<String, Overlaps.Spot> closest = new TreeMap<>();
        private final Map<String, Integer> count = new TreeMap<>();
        private final Map<String, String> where = new TreeMap<>();

        void addAll(String place, List<Overlaps.Spot> spots) {
            for (Overlaps.Spot s : spots) {
                if (ALLOWED.keySet().stream().anyMatch((place + ": " + s.pair())::matches)) {
                    continue;
                }
                this.count.merge(s.pair(), 1, Integer::sum);
                Overlaps.Spot before = this.closest.get(s.pair());
                if (before == null || s.gap() < before.gap()) {
                    this.closest.put(s.pair(), s);
                    this.where.put(s.pair(), place);
                }
            }
        }

        void none() {
            if (!this.closest.isEmpty()) {
                StringBuilder text = new StringBuilder(this.closest.size() + " pairs of faces in the same plane, these spots flicker:");
                this.closest.forEach((pair, spot) -> text.append("\n  ").append(this.where.get(pair)).append(": ").append(spot)
                        .append(this.count.get(pair) > 1 ? ", found " + this.count.get(pair) + " times" : ""));
                fail(text.toString());
            }
        }
    }
}
