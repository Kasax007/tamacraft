package net.kasax.tamacraft.client.render;

import org.joml.Vector3f;

/**
 * One flat four-sided face the way the game draws it. Positions are in pixels (1/16 block) in the world, so a pet that
 * is drawn at 0.8 size comes in at 0.8 size.
 */
final class Face {
    /** What it belongs to, e.g. {@code body/head#0 left}. */
    final String name;
    final Vector3f[] v;
    final float[] u, w;
    /** Points out of the box the face belongs to. */
    final Vector3f normal;
    /** Drawn from behind as well (many entity render types have no culling, the one for pets has). */
    final boolean bothSides;
    /** The front of something massive like a wall: nobody looks through it, from neither side. */
    private final boolean solid;
    final Pixels texture;
    final int tint;
    final float area;
    /** Give the position inside the face as shares of its two edges: {@code across.dot(p) - across0} and {@code down.dot(p) - down0}. */
    private final Vector3f across, down;
    private final float across0, down0, level;

    Face(String name, Vector3f[] v, float[] u, float[] w, Vector3f outside, boolean bothSides, Pixels texture, int tint) {
        this(name, v, u, w, outside, bothSides, false, texture, tint);
    }

    /** A plain grey piece of the world around a block, e.g. the wall behind it. */
    static Face solid(String name, Vector3f outside, Vector3f... v) {
        return new Face(name, v, new float[]{0, 0, 1, 1}, new float[]{0, 1, 1, 0}, outside, false, true, Pixels.WHITE, 0xFF707070);
    }

    private Face(String name, Vector3f[] v, float[] u, float[] w, Vector3f outside, boolean bothSides, boolean solid, Pixels texture, int tint) {
        this.name = name;
        this.solid = solid;
        this.v = v;
        this.u = u;
        this.w = w;
        this.bothSides = bothSides;
        this.texture = texture;
        this.tint = tint;
        Vector3f cross = new Vector3f(v[1]).sub(v[0]).cross(new Vector3f(v[3]).sub(v[0]));
        this.area = cross.length();
        this.normal = this.area > 1.0E-6F ? cross.div(this.area) : new Vector3f(outside);
        if (this.normal.dot(outside) < 0) {
            this.normal.negate();
        }
        Vector3f a = new Vector3f(v[1]).sub(v[0]), b = new Vector3f(v[3]).sub(v[0]);
        float aa = a.dot(a), bb = b.dot(b), ab = a.dot(b), det = aa * bb - ab * ab;
        float k = det > 1.0E-9F ? 1 / det : 0;
        this.across = new Vector3f(a).mul(bb * k).fma(-ab * k, b);
        this.down = new Vector3f(b).mul(aa * k).fma(-ab * k, a);
        this.across0 = this.across.dot(v[0]);
        this.down0 = this.down.dot(v[0]);
        this.level = this.normal.dot(v[0]);
    }

    /** The same face somewhere else. */
    Face at(Vector3f[] v, Vector3f outside) {
        return new Face(this.name, v, this.u, this.w, outside, this.bothSides, this.solid, this.texture, this.tint);
    }

    Face moved(float x, float y, float z) {
        Vector3f[] to = new Vector3f[4];
        for (int i = 0; i < 4; i++) {
            to[i] = new Vector3f(this.v[i]).add(x, y, z);
        }
        return at(to, this.normal);
    }

    /** Signed distance of a point from the plane of this face. */
    float height(Vector3f p) {
        return this.normal.dot(p) - this.level;
    }

    /** How far to the right (0..1) and how far down (0..1) of the face a point of its plane is. */
    float right(Vector3f p) {
        return this.across.dot(p) - this.across0;
    }

    float down(Vector3f p) {
        return this.down.dot(p) - this.down0;
    }

    /** Does the straight line from {@code p} along {@code ray} end at a painted spot of this face, for someone looking back along it? */
    boolean blocks(Vector3f p, Vector3f ray) {
        if (this.solid && this.normal.dot(p) < this.level) {
            return true;    // inside the wall
        }
        float along = this.normal.dot(ray);
        if (along < 0 && !this.bothSides && !this.solid || Math.abs(along) < 1.0E-5F) {
            return false;   // seen from outside it shows its back, which is not drawn
        }
        float t = (this.level - this.normal.dot(p)) / along;
        if (t < 1.0E-4F) {
            return false;
        }
        float x = p.x + ray.x * t, y = p.y + ray.y * t, z = p.z + ray.z * t;
        float a = this.across.x * x + this.across.y * y + this.across.z * z - this.across0;
        float b = this.down.x * x + this.down.y * y + this.down.z * z - this.down0;
        return a >= 0 && a <= 1 && b >= 0 && b <= 1 && (colour(a, b) >>> 24) > 250;
    }

    /** How many pixels of the texture lie between the first corner and this one. */
    int texels(int corner) {
        float across = (this.u[corner] - this.u[0]) * this.texture.width(), down = (this.w[corner] - this.w[0]) * this.texture.height();
        return Math.max(1, Math.round(Math.max(Math.abs(across), Math.abs(down))));
    }

    /** Colour (ARGB) at a point of the face, tinted. */
    int colour(float a, float b) {
        float tu = this.u[0] + (this.u[1] - this.u[0]) * a + (this.u[3] - this.u[0]) * b;
        float tw = this.w[0] + (this.w[1] - this.w[0]) * a + (this.w[3] - this.w[0]) * b;
        int c = this.texture.at(tu, tw);
        if (this.tint == -1) {
            return c;
        }
        int out = c & 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            out |= ((c >> shift & 0xFF) * (this.tint >> shift & 0xFF) / 255) << shift;
        }
        return out;
    }
}
