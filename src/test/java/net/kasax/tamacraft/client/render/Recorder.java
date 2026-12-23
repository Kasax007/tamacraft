package net.kasax.tamacraft.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Stands in for the game's draw queue: collects the faces a renderer draws instead of drawing them. */
final class Recorder {
    private static final Pattern TEXTURE = Pattern.compile("location=([a-z0-9_.-]+:[a-z0-9_./-]+)");
    private static final Map<RenderType, Identifier> TEXTURES = new ConcurrentHashMap<>();

    private Recorder() {
    }

    /** A queue that adds everything drawn into it to {@code out}, named {@code prefix} + bone. */
    static SubmitNodeCollector into(List<Face> out, String prefix) {
        InvocationHandler handler = (proxy, method, args) -> {
            switch (method.getName()) {
                case "order" -> {
                    return proxy;
                }
                case "submitModel" -> {
                    if (!method.isDefault()) {
                        @SuppressWarnings("unchecked") Model<Object> model = (Model<Object>) args[0];
                        model.setupAnim(args[1]);
                        RenderType type = (RenderType) args[3];
                        add(out, prefix, model.root(), (PoseStack) args[2], Pixels.load(path(texture(type))), !type.pipeline().isCull(), (int) args[6]);
                        return null;
                    }
                }
                case "submitText" -> {      // centred text: one card as large as the whole line
                    float left = (float) args[1], top = (float) args[2];
                    Matrix4f m = ((PoseStack) args[0]).last().pose();
                    Vector3f[] v = {new Vector3f(left, top, 0), new Vector3f(left, top + 9, 0), new Vector3f(-left, top + 9, 0), new Vector3f(-left, top, 0)};
                    for (Vector3f c : v) {
                        m.transformPosition(c).mul(16);
                    }
                    out.add(new Face(prefix + "text", v, new float[]{0, 0, 1, 1}, new float[]{0, 1, 1, 0}, m.transformDirection(new Vector3f(0, 0, 1)), false,
                            Pixels.WHITE, (int) args[7]));
                    return null;
                }
                default -> {
                }
            }
            if (method.isDefault()) {
                return InvocationHandler.invokeDefault(proxy, method, args);
            }
            throw new UnsupportedOperationException("The z-fighting check does not know " + method);
        };
        return (SubmitNodeCollector) Proxy.newProxyInstance(Recorder.class.getClassLoader(), new Class<?>[]{SubmitNodeCollector.class}, handler);
    }

    /** All faces of a model part and its children as they stand right now. */
    static void add(List<Face> out, String prefix, ModelPart root, PoseStack poseStack, Pixels texture, boolean bothSides, int tint) {
        root.visit(poseStack, (pose, path, index, cube) -> {
            if (!drawn(root, path)) {
                return;
            }
            Matrix4f m = pose.pose();
            for (ModelPart.Polygon polygon : cube.polygons) {
                ModelPart.Vertex[] corners = polygon.vertices();
                Vector3f[] v = new Vector3f[4];
                float[] u = new float[4], w = new float[4];
                for (int i = 0; i < 4; i++) {
                    ModelPart.Vertex c = corners[i];
                    v[i] = m.transformPosition(c.worldX(), c.worldY(), c.worldZ(), new Vector3f()).mul(16);
                    u[i] = c.u();
                    w[i] = c.v();
                }
                Vector3f outside = m.transformDirection(new Vector3f(polygon.normal()));
                if (!bothSides && new Vector3f(v[1]).sub(v[0]).cross(new Vector3f(v[2]).sub(v[0])).dot(outside) < 0) {
                    throw new IllegalStateException(prefix + path + " is drawn inside out: the game takes the outer sides of its faces for the inner ones");
                }
                out.add(new Face(prefix + path.substring(Math.min(1, path.length())) + "#" + index + " " + side(polygon), v, u, w, outside, bothSides, texture, tint));
            }
        });
    }

    /** Hidden parts (a backpack that is not worn, the toad's tongue) are visited but not drawn. */
    private static boolean drawn(ModelPart root, String path) {
        ModelPart part = root;
        if (!part.visible) {
            return false;
        }
        for (String name : path.split("/")) {
            if (!name.isEmpty()) {
                part = part.getChild(name);
                if (!part.visible) {
                    return false;
                }
            }
        }
        return !part.skipDraw;
    }

    /** Which side of its box a face is, seen from the pet (y points down in entity models). */
    private static String side(ModelPart.Polygon p) {
        float x = p.normal().x(), y = p.normal().y(), z = p.normal().z();
        if (Math.abs(x) > 0.5F) {
            return x < 0 ? "right" : "left";
        }
        if (Math.abs(y) > 0.5F) {
            return y < 0 ? "top" : "bottom";
        }
        return z < 0 ? "front" : "back";
    }

    static Identifier texture(RenderType type) {
        return TEXTURES.computeIfAbsent(type, t -> {
            try {
                Field f = RenderType.class.getDeclaredField("state");
                f.setAccessible(true);
                Matcher m = TEXTURE.matcher(f.get(t).toString());
                if (m.find()) {
                    return Identifier.parse(m.group(1));
                }
                throw new IllegalStateException("No texture in " + f.get(t));
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    private static String path(Identifier id) {
        return "assets/" + id.getNamespace() + "/" + id.getPath();
    }
}
