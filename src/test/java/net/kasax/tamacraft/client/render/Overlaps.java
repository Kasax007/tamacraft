package net.kasax.tamacraft.client.render;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.joml.Vector3f;

/**
 * Finds z-fighting by calculation: two faces in (nearly) the same plane that overlap, where the player can see the spot. The
 * graphics card cannot decide which of them is in front, so the spot flickers when the camera moves.
 *
 * <p>Faces that look the same way always count. Faces back to back count only if one of them is drawn from behind as well
 * (many entity render types have no culling). Spots inside closed boxes never count: from there no line of sight leads out.
 */
final class Overlaps {
    /** Faces closer than this (pixels, 1/16 block) are too close: far away the depth buffer cannot tell them apart. */
    static final float NEAR = 0.1F;
    /** Overlaps smaller than this (square pixels) cannot be seen. */
    static final float MIN_AREA = 0.05F;
    /** Two colours further apart than this (0..255) can be told apart; if not, nobody sees the flicker. */
    private static final int DIFFERENT = 8;
    /** Two faces are parallel up to about one degree. */
    private static final float PARALLEL = 0.99985F;
    /** Sample points per overlap (at most), at least this far apart (pixels). */
    private static final int SAMPLES = 64;
    private static final float STEP = 0.2F;
    private static final Vector3f[] RAYS = rays(96);

    /**
     * One spot. {@code area} is how much of it can be seen (square pixels), {@code flicker} the part of that where the two faces
     * show different colours, {@code contrast} how different these are (0..255).
     */
    record Spot(Face a, Face b, float gap, float area, float flicker, float contrast) {
        boolean sameWay() {
            return this.a.normal.dot(this.b.normal) > 0;
        }

        String pair() {
            return this.a.name.compareTo(this.b.name) <= 0 ? this.a.name + " | " + this.b.name : this.b.name + " | " + this.a.name;
        }

        @Override
        public String toString() {
            return String.format(Locale.ROOT, "%s (%s, %.3f px apart, %.2f px\u00b2 can be seen, %.2f px\u00b2 in different colours: %.0f/255)",
                    pair(), sameWay() ? "same way" : "back to back", this.gap, this.area, this.flicker, this.contrast);
        }
    }

    private Overlaps() {
    }

    static List<Spot> find(List<Face> faces) {
        return find(faces, faces, NEAR);
    }

    /** Overlaps inside {@code moving} and between {@code moving} and the rest of {@code all} (which starts with {@code moving}). */
    static List<Spot> find(List<Face> moving, List<Face> all, float near) {
        return find(moving, all, all, near);
    }

    /** Overlaps between {@code moving} and {@code others}; {@code all} decides what is hidden. */
    static List<Spot> find(List<Face> moving, List<Face> others, List<Face> all, float near) {
        List<Spot> out = new ArrayList<>();
        for (int i = 0; i < moving.size(); i++) {
            Face a = moving.get(i);
            if (a.area < MIN_AREA) {
                continue;
            }
            for (int k = i < others.size() && others.get(i) == a ? i + 1 : 0; k < others.size(); k++) {     // each pair once
                Face b = others.get(k);
                float dot = a.normal.dot(b.normal);
                if (Math.abs(dot) < PARALLEL || a == b || b.area < MIN_AREA) {
                    continue;
                }
                Spot s = check(a, b, dot, all, near);
                if (s != null) {
                    out.add(s);
                }
            }
        }
        return out;
    }

    private static Spot check(Face a, Face b, float dot, List<Face> all, float near) {
        if (dot < 0 && !a.bothSides && !b.bothSides) {
            return null;    // each is drawn from its own side only
        }
        float lo = Float.MAX_VALUE, hi = -Float.MAX_VALUE;
        for (Vector3f p : b.v) {
            float h = a.height(p);
            lo = Math.min(lo, h);
            hi = Math.max(hi, h);
        }
        if (lo > near || hi < -near) {
            return null;
        }
        if (dot > 0 && identical(a, b)) {
            return null;    // the very same corners give the very same depth: drawn in order, like layered vanilla items
        }
        // the shared part, seen along the normal of a, cut down to where the two planes are close
        List<Vector3f> shared = new ArrayList<>(List.of(b.v[0], b.v[1], b.v[2], b.v[3]));
        for (int i = 0; i < 4 && !shared.isEmpty(); i++) {
            Vector3f from = a.v[i], to = a.v[(i + 1) % 4], other = a.v[(i + 2) % 4];
            Vector3f in = new Vector3f(to).sub(from).cross(a.normal);
            float side = in.dot(new Vector3f(other).sub(from));
            if (side < 0) {
                in.negate();
            }
            shared = clip(shared, in, in.dot(from));
        }
        float base = a.normal.dot(a.v[0]);
        shared = clip(shared, a.normal, base - near);
        shared = clip(shared, new Vector3f(a.normal).negate(), -base - near);
        if (shared.size() < 3 || area(shared) < MIN_AREA) {
            return null;
        }
        return see(a, b, dot, shared, all, near);
    }

    /** Samples the shared part: which points are painted on both faces and can be seen from outside? */
    private static Spot see(Face a, Face b, float dot, List<Vector3f> shared, List<Face> all, float near) {
        Vector3f x = new Vector3f(a.v[1]).sub(a.v[0]).normalize();
        Vector3f y = new Vector3f(a.normal).cross(x);
        Vector3f o = shared.getFirst();
        float x0 = 0, x1 = 0, y0 = 0, y1 = 0;
        for (Vector3f p : shared) {
            Vector3f d = new Vector3f(p).sub(o);
            x0 = Math.min(x0, d.dot(x));
            x1 = Math.max(x1, d.dot(x));
            y0 = Math.min(y0, d.dot(y));
            y1 = Math.max(y1, d.dot(y));
        }
        float step = Math.max(STEP, (float) Math.sqrt((x1 - x0) * (y1 - y0) / SAMPLES));
        int nx = Math.max(2, Math.round((x1 - x0) / step)), ny = Math.max(2, Math.round((y1 - y0) / step));
        float cell = (x1 - x0) / nx * (y1 - y0) / ny;
        int seen = 0, differ = 0;
        double contrast = 0;
        float gap = Float.MAX_VALUE;
        Face[] before = new Face[RAYS.length];
        for (int i = 0; i < nx; i++) {
            for (int k = 0; k < ny; k++) {
                Vector3f p = new Vector3f(o).fma(x0 + (i + 0.5F) * (x1 - x0) / nx, x).fma(y0 + (k + 0.5F) * (y1 - y0) / ny, y);
                p.fma(-b.height(p) / dot, a.normal);    // onto b, also if the two planes are not quite parallel
                float h = a.height(p);      // how far b is above a, along the normal of a
                if (Math.abs(h) > near || !inside(shared, p, a.normal)) {
                    continue;
                }
                int ca = a.colour(a.right(p), a.down(p)), cb = b.colour(b.right(p), b.down(p));
                if ((ca >>> 24) < 26 || (cb >>> 24) < 26) {
                    continue;   // cut out on one of them
                }
                boolean visible = false;
                for (int side = 1; side >= -1 && !visible; side -= 2) {
                    boolean drawnA = side > 0 || a.bothSides, drawnB = dot * side > 0 || b.bothSides;
                    if (drawnA && drawnB) {     // start just outside of both
                        float out = side > 0 ? Math.max(0, -h) : Math.min(0, -h);
                        visible = escapes(new Vector3f(p).fma(out + side * 0.02F, a.normal), a.normal, side, 0.12F, all, before);
                    }
                }
                if (visible) {
                    seen++;
                    gap = Math.min(gap, Math.abs(h));
                    float d = difference(ca, cb);
                    if (d >= DIFFERENT) {
                        differ++;
                        contrast += d;
                    }
                }
            }
        }
        return seen * cell < MIN_AREA ? null : new Spot(a, b, gap, seen * cell, differ * cell, (float) (contrast / Math.max(1, differ)));
    }

    /**
     * Do straight lines lead from here to the outside without hitting something solid? A single one does not count: it slips
     * through the edge between two faces of a closed box now and then. {@code flat}: lines closer to the face than this (cosine)
     * do not count either. {@code before} remembers what stopped each direction last time: mostly the same face stops it again.
     */
    private static boolean escapes(Vector3f p, Vector3f normal, int side, float flat, List<Face> all, Face[] before) {
        boolean one = false;
        for (int i = 0; i < RAYS.length; i++) {
            Vector3f ray = RAYS[i];
            if (ray.dot(normal) * side < flat || before[i] != null && before[i].blocks(p, ray)) {
                continue;
            }
            Face hit = null;
            for (Face f : all) {
                if (f.blocks(p, ray)) {
                    hit = f;
                    break;
                }
            }
            if (hit == null) {
                if (one) {
                    return true;
                }
                one = true;
            }
            before[i] = hit;
        }
        return false;
    }

    /**
     * The opposite mistake: faces whose back can be seen, for example through the notch of an ear, though nothing is drawn there.
     * Only the outer side of a face is drawn, so its back has to be a face of its own in the same plane, with the same picture.
     * Slits as thin as the gap between two sheets do not count.
     */
    static List<String> holes(List<Face> all) {
        List<String> out = new ArrayList<>();
        Face[] before = new Face[RAYS.length];
        for (Face f : all) {
            Vector3f across = new Vector3f(f.v[1]).sub(f.v[0]), down = new Vector3f(f.v[3]).sub(f.v[0]);
            int nx = f.texels(1), ny = f.texels(3), painted = 0, open = 0;
            for (int i = 0; i < nx * ny && !f.bothSides; i++) {     // the middle of every pixel of the picture
                float a = (i % nx + 0.5F) / nx, b = (i / nx + 0.5F) / ny;
                int c = f.colour(a, b);
                if ((c >>> 24) < 26) {
                    continue;
                }
                painted++;
                Vector3f p = new Vector3f(f.v[0]).fma(a, across).fma(b, down);
                if (all.stream().noneMatch(g -> g.normal.dot(f.normal) < -PARALLEL && Math.abs(g.height(p)) < 0.01F && shows(g, p, c))
                        && escapes(new Vector3f(p).fma(-0.02F, f.normal), f.normal, -1, 0.5F, all, before)) {
                    open++;
                }
            }
            if (open > 0) {
                out.add(f.name + ": " + open + " of " + painted + " px");
            }
        }
        return out;
    }

    private static boolean shows(Face f, Vector3f p, int colour) {
        float a = f.right(p), b = f.down(p);
        return a >= 0 && a <= 1 && b >= 0 && b <= 1 && (f.colour(a, b) >>> 24) >= 26 && difference(f.colour(a, b), colour) < DIFFERENT;
    }

    private static boolean identical(Face a, Face b) {
        for (int i = 0; i < 4; i++) {
            if (a.v[i].distanceSquared(b.v[i]) > 1.0E-12F) {
                return false;
            }
        }
        return true;
    }

    static float difference(int a, int b) {
        int d = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            d = Math.max(d, Math.abs((a >> shift & 0xFF) - (b >> shift & 0xFF)));
        }
        return d;
    }

    /** Keeps the part of a convex polygon with {@code n * p >= c}. */
    private static List<Vector3f> clip(List<Vector3f> poly, Vector3f n, float c) {
        List<Vector3f> out = new ArrayList<>(poly.size() + 1);
        for (int i = 0; i < poly.size(); i++) {
            Vector3f p = poly.get(i), q = poly.get((i + 1) % poly.size());
            float dp = n.dot(p) - c, dq = n.dot(q) - c;
            if (dp >= 0) {
                out.add(p);
            }
            if (dp > 0 && dq < 0 || dp < 0 && dq > 0) {
                out.add(new Vector3f(p).lerp(q, dp / (dp - dq)));
            }
        }
        return out;
    }

    private static float area(List<Vector3f> poly) {
        Vector3f sum = new Vector3f();
        for (int i = 1; i + 1 < poly.size(); i++) {
            sum.add(new Vector3f(poly.get(i)).sub(poly.getFirst()).cross(new Vector3f(poly.get(i + 1)).sub(poly.getFirst())));
        }
        return sum.length() / 2;
    }

    private static boolean inside(List<Vector3f> poly, Vector3f p, Vector3f normal) {
        int sign = 0;
        for (int i = 0; i < poly.size(); i++) {
            Vector3f from = poly.get(i), to = poly.get((i + 1) % poly.size());
            float d = new Vector3f(to).sub(from).cross(new Vector3f(p).sub(from)).dot(normal);
            if (Math.abs(d) > 1.0E-7F) {
                int s = d > 0 ? 1 : -1;
                if (sign != 0 && s != sign) {
                    return false;
                }
                sign = s;
            }
        }
        return true;
    }

    /** Evenly spread directions over a full sphere. */
    private static Vector3f[] rays(int n) {
        Vector3f[] out = new Vector3f[n];
        double golden = Math.PI * (3 - Math.sqrt(5));
        for (int i = 0; i < n; i++) {
            double y = 1 - (i + 0.5) * 2 / n, r = Math.sqrt(1 - y * y), a = golden * i;
            out[i] = new Vector3f((float) (Math.cos(a) * r), (float) y, (float) (Math.sin(a) * r));
        }
        return out;
    }
}
