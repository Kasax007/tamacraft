package net.kasax.tamacraft.client.render;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.client.resources.model.cuboid.CuboidModelElement;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.model.cuboid.UnbakedCuboidGeometry;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/** A block or item model file with its parents, read with the game's own parser and turned into faces. */
record JsonModel(Identifier id, List<CuboidModelElement> elements, Map<String, String> textures, List<CuboidModel> chain) {
    static JsonModel load(String id) {
        Identifier first = Identifier.parse(id);
        List<CuboidModel> chain = new ArrayList<>();
        Map<String, String> textures = new HashMap<>();
        List<CuboidModelElement> elements = null;
        for (Identifier at = first; at != null && !at.getPath().startsWith("builtin/"); ) {
            String json = read("assets/" + at.getNamespace() + "/models/" + at.getPath() + ".json");
            CuboidModel m = CuboidModel.fromStream(new StringReader(json));
            chain.add(m);
            JsonObject t = JsonParser.parseString(json).getAsJsonObject().getAsJsonObject("textures");
            if (t != null) {
                for (Map.Entry<String, JsonElement> e : t.entrySet()) {
                    JsonElement v = e.getValue();
                    textures.putIfAbsent(e.getKey(), v.isJsonObject() ? v.getAsJsonObject().get("sprite").getAsString() : v.getAsString());
                }
            }
            if (elements == null && m.geometry() instanceof UnbakedCuboidGeometry g) {
                elements = g.elements();
            }
            at = m.parent();
        }
        return new JsonModel(first, elements == null ? List.of() : elements, textures, chain);
    }

    static String read(String resource) {
        try (InputStream in = JsonModel.class.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalStateException("No such file: " + resource);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The faces as they are in the file. */
    List<Face> faces() {
        return faces("", (Matrix4f) null);
    }

    /** The faces in block space (0..16), turned by {@code turn} (block units around the middle of the block) if given. */
    List<Face> faces(String prefix, @Nullable Matrix4f turn) {
        List<Face> out = new ArrayList<>();
        for (int i = 0; i < this.elements.size(); i++) {
            CuboidModelElement e = this.elements.get(i);
            for (Map.Entry<Direction, CuboidFace> f : e.faces().entrySet()) {
                FaceInfo info = FaceInfo.fromFacing(f.getKey());
                CuboidFace.UVs uvs = f.getValue().uvs() != null ? f.getValue().uvs() : defaultUv(e.from(), e.to(), f.getKey());
                Vector3f[] v = new Vector3f[4];
                float[] u = new float[4], w = new float[4];
                Vector3f outside = new Vector3f(f.getKey().getStepX(), f.getKey().getStepY(), f.getKey().getStepZ());
                for (int c = 0; c < 4; c++) {
                    v[c] = info.getVertexInfo(c).select(e.from(), e.to()).div(16);
                    if (e.rotation() != null) {
                        e.rotation().transform().transformPosition(v[c].sub(e.rotation().origin())).add(e.rotation().origin());
                    }
                    if (turn != null) {
                        turn.transformPosition(v[c]);
                    }
                    v[c].mul(16);
                    u[c] = CuboidFace.getU(uvs, f.getValue().rotation(), c);
                    w[c] = CuboidFace.getV(uvs, f.getValue().rotation(), c);
                }
                if (e.rotation() != null) {
                    e.rotation().transform().transformDirection(outside);
                }
                if (turn != null) {
                    turn.transformDirection(outside);
                }
                out.add(new Face(prefix + "#" + i + " " + box(e) + " " + f.getKey().getSerializedName(), v, u, w, outside, false,
                        Pixels.texture(texture(f.getValue().texture())), -1));
            }
        }
        return out;
    }

    /** The faces as an item in the given place (hand, ground, item frame ...), around the origin. */
    List<Face> faces(String prefix, ItemDisplayContext context) {
        PoseStack p = new PoseStack();
        transform(context).apply(context.leftHand(), p.last());     // moves the middle of the block to the origin as well
        return faces(prefix, new Matrix4f(p.last().pose()));
    }

    ItemTransform transform(ItemDisplayContext context) {
        for (CuboidModel m : this.chain) {
            if (m.transforms() != null && m.transforms().getTransform(context) != ItemTransform.NO_TRANSFORM) {
                return m.transforms().getTransform(context);
            }
        }
        return ItemTransform.NO_TRANSFORM;
    }

    Identifier texture(String ref) {
        String t = ref;
        for (int i = 0; i < 10; i++) {
            String next = this.textures.get(t.startsWith("#") ? t.substring(1) : t);
            if (next == null) {
                break;
            }
            t = next;
        }
        if (t.startsWith("#")) {
            throw new IllegalStateException(this.id + ": texture " + ref + " is not set");
        }
        return Identifier.parse(t);
    }

    private static String box(CuboidModelElement e) {
        return "(" + num(e.from()) + ")-(" + num(e.to()) + ")" + (e.rotation() != null ? " turned" : "");
    }

    private static String num(Vector3fc v) {
        return trim(v.x()) + "," + trim(v.y()) + "," + trim(v.z());
    }

    private static String trim(float f) {
        return f == Math.rint(f) ? Integer.toString((int) f) : Float.toString(Math.round(f * 100) / 100F);
    }

    private static CuboidFace.UVs defaultUv(Vector3fc a, Vector3fc b, Direction d) {
        return switch (d) {
            case DOWN -> new CuboidFace.UVs(a.x(), 16 - b.z(), b.x(), 16 - a.z());
            case UP -> new CuboidFace.UVs(a.x(), a.z(), b.x(), b.z());
            case NORTH -> new CuboidFace.UVs(16 - b.x(), 16 - b.y(), 16 - a.x(), 16 - a.y());
            case SOUTH -> new CuboidFace.UVs(a.x(), 16 - b.y(), b.x(), 16 - a.y());
            case WEST -> new CuboidFace.UVs(a.z(), 16 - b.y(), b.z(), 16 - a.y());
            case EAST -> new CuboidFace.UVs(16 - b.z(), 16 - b.y(), 16 - a.z(), 16 - a.y());
        };
    }
}
