package net.kasax.tamacraft.client.render;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import net.minecraft.resources.Identifier;

/** A texture, read from the resources, so the checks know which parts of a face are cut out and which colours meet. */
record Pixels(String name, int width, int height, int[] argb) {
    private static final Map<String, Pixels> CACHE = new HashMap<>();

    static final Pixels WHITE = new Pixels("white", 1, 1, new int[]{0xFFFFFFFF});

    /** {@code path} below {@code assets/<namespace>/textures/}, without the ending. */
    static synchronized Pixels texture(Identifier id) {
        return load("assets/" + id.getNamespace() + "/textures/" + id.getPath() + ".png");
    }

    static synchronized Pixels load(String resource) {
        return CACHE.computeIfAbsent(resource, r -> {
            try (InputStream in = Pixels.class.getClassLoader().getResourceAsStream(r)) {
                if (in == null) {
                    throw new IllegalStateException("No such texture: " + r);
                }
                BufferedImage img = ImageIO.read(in);
                int w = img.getWidth(), h = img.getHeight();
                return new Pixels(r.substring(r.lastIndexOf('/') + 1), w, h, img.getRGB(0, 0, w, h, null, 0, w));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }

    /** Colour at a texture position (0..1). */
    int at(float u, float v) {
        int x = Math.clamp((int) Math.floor(u * this.width), 0, this.width - 1);
        int y = Math.clamp((int) Math.floor(v * this.height), 0, this.height - 1);
        return this.argb[y * this.width + x];
    }
}
