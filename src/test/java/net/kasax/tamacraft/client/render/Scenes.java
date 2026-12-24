package net.kasax.tamacraft.client.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.math.Transformation;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.kasax.tamacraft.Tamacraft;
import net.kasax.tamacraft.client.TamacraftClient;
import net.kasax.tamacraft.client.model.PetModel;
import net.kasax.tamacraft.pet.PetSpecies;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Puts the blocks and items of the mod together the way the game does: positions, turns and what the renderers add. */
final class Scenes {
    private static final String ASSETS = "assets/tamacraft/";
    private static final EntityModelSet LAYERS = layers();
    static final BlockEntityRendererProvider.Context CONTEXT = new BlockEntityRendererProvider.Context(null, null, null, null, LAYERS, null, null, null);

    private Scenes() {
    }

    private static EntityModelSet layers() {
        Map<ModelLayerLocation, LayerDefinition> all = new HashMap<>();
        for (PetSpecies s : PetSpecies.values()) {
            ModelLayerLocation at = new ModelLayerLocation(Tamacraft.id(s.id()), "main");
            TamacraftClient.LAYERS.put(s, at);
            all.put(at, PetPoses.layer(s));
        }
        all.put(PlushTag.LAYER, PlushTag.createLayer());
        all.put(RunningWheelRenderer.LAYER, RunningWheelRenderer.createLayer());
        all.put(IncubatorRenderer.LAYER, IncubatorRenderer.createLayer());
        return new EntityModelSet(all);
    }

    /** Names (without ending) of all files in a folder of the mod's assets. */
    static List<String> files(String folder) {
        try (Stream<Path> files = Files.list(Path.of(Scenes.class.getClassLoader().getResource(ASSETS + folder).toURI()))) {
            return files.map(f -> f.getFileName().toString()).filter(f -> f.endsWith(".json")).map(f -> f.substring(0, f.length() - 5)).sorted().toList();
        } catch (IOException | URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    // ------------------------------------------------------------------ blocks

    /** Every state of a block: name to faces, in the block's cell (0..16). */
    static Map<String, List<Face>> states(String block) {
        Map<String, List<Face>> out = new LinkedHashMap<>();
        JsonObject variants = JsonParser.parseString(JsonModel.read(ASSETS + "blockstates/" + block + ".json")).getAsJsonObject().getAsJsonObject("variants");
        for (Map.Entry<String, JsonElement> variant : variants.entrySet()) {
            JsonArray choices = new JsonArray();
            if (variant.getValue().isJsonArray()) {
                choices = variant.getValue().getAsJsonArray();
            } else {
                choices.add(variant.getValue());
            }
            for (int i = 0; i < choices.size(); i++) {
                JsonObject choice = choices.get(i).getAsJsonObject();
                String name = block + "[" + variant.getKey() + "]" + (choices.size() > 1 ? " " + i : "");
                int turn = choice.has("y") ? choice.get("y").getAsInt() : 0;
                out.put(name, JsonModel.load(choice.get("model").getAsString()).faces("block", around(turn)));
            }
        }
        return out;
    }

    /** A turn to the right (seen from above) around the middle of the block. */
    static Matrix4f around(int degrees) {
        return new Matrix4f().translate(0.5F, 0.5F, 0.5F).rotateY((float) Math.toRadians(-degrees)).translate(-0.5F, -0.5F, -0.5F);
    }

    /** What a renderer draws; {@code draw} gets the queue and the pose the block starts with. */
    static List<Face> drawn(String prefix, BiConsumer<PoseStack, SubmitNodeCollector> draw) {
        List<Face> out = new ArrayList<>();
        draw.accept(new PoseStack(), Recorder.into(out, prefix));
        return out;
    }

    /** The wall behind a block that faces north. */
    static Face wall() {
        return Face.solid("the wall", new Vector3f(0, 0, -1),
                new Vector3f(48, 48, 16), new Vector3f(48, -32, 16), new Vector3f(-32, -32, 16), new Vector3f(-32, 48, 16));
    }

    /** The top of the block below, a bit larger than a block. */
    static Face floor() {
        return Face.solid("the floor", new Vector3f(0, 1, 0),
                new Vector3f(-32, 0, -32), new Vector3f(-32, 0, 48), new Vector3f(48, 0, 48), new Vector3f(48, 0, -32));
    }

    // ------------------------------------------------------------------ items

    /** An item the way it looks in one place (hand, item frame ...), around the origin. More than one if it has variants. */
    static Map<String, List<Face>> item(String id, ItemDisplayContext place) {
        Map<String, List<Face>> out = new LinkedHashMap<>();
        JsonObject root = JsonParser.parseString(JsonModel.read(ASSETS + "items/" + id + ".json")).getAsJsonObject();
        item(out, root.getAsJsonObject("model"), place);
        return out;
    }

    private static void item(Map<String, List<Face>> out, JsonObject m, ItemDisplayContext place) {
        String type = m.get("type").getAsString();
        switch (type) {
            case "minecraft:model" -> {
                JsonModel model = JsonModel.load(m.get("model").getAsString());
                out.computeIfAbsent(model.id().getPath(), k -> model.elements().isEmpty() ? flat(model, place) : model.faces("item", place));
            }
            case "minecraft:select" -> {
                boolean byPlace = m.get("property").getAsString().equals("minecraft:display_context");
                for (JsonElement e : m.getAsJsonArray("cases")) {
                    if (byPlace && e.getAsJsonObject().get("when").toString().contains("\"" + place.getSerializedName() + "\"")) {
                        item(out, e.getAsJsonObject().getAsJsonObject("model"), place);
                        return;
                    }
                    if (!byPlace) {
                        item(out, e.getAsJsonObject().getAsJsonObject("model"), place);
                    }
                }
                if (m.has("fallback")) {
                    item(out, m.getAsJsonObject("fallback"), place);
                }
            }
            case "minecraft:special" -> {
                PetSpecies s = PetSpecies.byId(m.getAsJsonObject("model").get("species").getAsString());
                out.put(s.id() + " plush", plushItem(s, place));
            }
            default -> throw new IllegalStateException("The z-fighting check does not know item models of type " + type);
        }
    }

    /** A flat item. */
    private static List<Face> flat(JsonModel model, ItemDisplayContext place) {
        PoseStack p = new PoseStack();
        model.transform(place).apply(place.leftHand(), p.last());
        List<Face> out = new ArrayList<>();
        sheet(out, p, Pixels.texture(model.texture("#layer0")));
        return out;
    }

    /** Front and back of a sheet one pixel thick, the shape the game gives to flat items. */
    private static void sheet(List<Face> out, PoseStack p, Pixels texture) {
        for (int side = 0; side < 2; side++) {
            float z = side == 0 ? 8.5F / 16 : 7.5F / 16;
            Vector3f[] v = {new Vector3f(0, 1, z), new Vector3f(0, 0, z), new Vector3f(1, 0, z), new Vector3f(1, 1, z)};
            for (Vector3f c : v) {
                p.last().pose().transformPosition(c).mul(16);
            }
            Vector3f outside = p.last().pose().transformDirection(new Vector3f(0, 0, side == 0 ? 1 : -1));
            out.add(new Face("item " + (side == 0 ? "front" : "back"), v, new float[]{0, 0, 1, 1}, new float[]{0, 1, 1, 0}, outside, false, texture, -1));
        }
    }

    /** What a pet carries in its mouth: a flat item without holes, so the whole sheet counts. Drawn into {@code out}. */
    static void carry(ItemStackRenderState held, List<Face> out) {
        ItemStackRenderState.LayerRenderState layer = held.newLayer();
        layer.setItemTransform(JsonModel.load("minecraft:item/generated").transform(ItemDisplayContext.GROUND));
        layer.setupSpecialModel(new SpecialModelRenderer<Boolean>() {
            @Override
            public void submit(Boolean argument, PoseStack p, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
                sheet(out, p, Pixels.WHITE);
            }

            @Override
            public void getExtents(Consumer<Vector3fc> output) {
            }

            @Override
            public Boolean extractArgument(ItemStack stack) {
                return true;
            }
        }, true);
    }

    /** A player's arm with its sleeve, hanging down (entity-model space). */
    static List<Face> arm(boolean left, boolean slim) {
        ModelPart root = LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, slim), 64, 64).bakeRoot();
        List<Face> out = new ArrayList<>();
        Recorder.add(out, "arm ", root.getChild(left ? "left_arm" : "right_arm"), new PoseStack(), Pixels.WHITE, true, 0xFF80604A);
        return out;
    }

    /** An item in that hand. */
    static List<Face> inHand(List<Face> item, boolean left, boolean slim) {
        return moved(item, p -> toHand(p, left, slim, 0));
    }

    /** To the item in a hand, with the arm lifted by {@code lift}: PlayerModel.translateToHand and ItemInHandLayer.submitArmWithItem. */
    static void toHand(PoseStack p, boolean left, boolean slim, float lift) {
        ModelPart arm = LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, slim), 64, 64).bakeRoot().getChild(left ? "left_arm" : "right_arm");
        arm.x += slim ? left ? -0.5F : 0.5F : 0;
        arm.xRot = -lift;
        arm.translateAndRotate(p);
        p.rotateDegrees(Axis.XP, -90);
        p.rotateDegrees(Axis.YP, 180);
        p.translate((left ? -1 : 1) / 16F, 2 / 16F, -10 / 16F);
    }

    private static List<Face> plushItem(PetSpecies s, ItemDisplayContext place) {
        List<Face> out = new ArrayList<>();
        PetModel model = new PetModel(LAYERS.bakeLayer(TamacraftClient.LAYERS.get(s)), s);
        PoseStack p = new PoseStack();
        toPlush(p, s, place);
        new PlushSpecialRenderer(s, model, LAYERS.bakeLayer(PlushTag.LAYER)).submit(p, Recorder.into(out, "plush "), 0, 0, false, 0);
        return out;
    }

    /** From where an item is drawn to where the plush itself is: head up, looking north and with its feet at y 24, but y points down. */
    static void toPlush(PoseStack p, PetSpecies s, ItemDisplayContext place) {
        JsonObject m = JsonParser.parseString(JsonModel.read(ASSETS + "items/" + s.id() + "_plush.json")).getAsJsonObject().getAsJsonObject("model");
        JsonModel.load(m.get("base").getAsString()).transform(place).apply(place.leftHand(), p.last());
        p.mulPose(Transformation.EXTENDED_CODEC.parse(JsonOps.INSTANCE, m.get("transformation")).getOrThrow());
    }

    /** An item frame that faces north, on a wall; middle of the block at the origin. */
    static List<Face> frame() {
        return moved(together(JsonModel.load("minecraft:block/item_frame").faces("frame", (Matrix4f) null), List.of(wall())),
                p -> p.translate(-0.5F, -0.5F, -0.5F));
    }

    /** An item in it, turned by {@code turn} times 45 degrees. In an invisible frame it hangs a pixel closer to the wall. */
    static List<Face> inFrame(List<Face> item, int turn, boolean invisible) {
        return moved(item, p -> {       // ItemFrameRenderer.submit
            p.translate(0, 0, invisible ? 0.5F : 0.4375F);
            p.rotateDegrees(Axis.ZP, turn * 45);
            p.scale(0.5F, 0.5F, 0.5F);
        });
    }

    /** A shelf that faces north, middle of the block at the origin, and an item in its middle slot. */
    static List<Face> shelf() {
        List<Face> out = new ArrayList<>(JsonModel.load("minecraft:block/oak_shelf").faces("shelf", new Matrix4f().translate(-0.5F, -0.5F, -0.5F)));
        out.addAll(JsonModel.load("minecraft:block/oak_shelf_unpowered").faces("shelf wall", new Matrix4f().translate(-0.5F, -0.5F, -0.5F)));
        return out;
    }

    static List<Face> onShelf(List<Face> item, boolean bottom) {
        float low = Float.MAX_VALUE, high = -Float.MAX_VALUE;
        for (Face f : item) {
            for (Vector3f c : f.v) {
                low = Math.min(low, c.y / 16);
                high = Math.max(high, c.y / 16);
            }
        }
        float up = bottom ? -low : -(low + high) / 2;
        return moved(item, p -> {       // ShelfRenderer.submitItem
            p.rotateDegrees(Axis.YP, -180);
            p.translate(0, bottom ? -0.25F : 0, -0.25F);
            p.scale(0.25F, 0.25F, 0.25F);
            p.translate(0, up, 0);
        });
    }

    /** The same faces somewhere else. */
    static List<Face> moved(List<Face> faces, Consumer<PoseStack> to) {
        PoseStack p = new PoseStack();
        to.accept(p);
        Matrix4f m = p.last().pose();
        List<Face> out = new ArrayList<>();
        for (Face f : faces) {
            Vector3f[] v = new Vector3f[4];
            for (int i = 0; i < 4; i++) {
                v[i] = m.transformPosition(new Vector3f(f.v[i]).div(16)).mul(16);
            }
            out.add(f.at(v, m.transformDirection(new Vector3f(f.normal))));
        }
        return out;
    }

    static List<Face> together(List<Face> a, List<Face> b) {
        List<Face> out = new ArrayList<>(a);
        out.addAll(b);
        return out;
    }
}
