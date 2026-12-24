package net.kasax.tamacraft.client.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import java.io.PrintStream;
import java.util.List;
import net.kasax.tamacraft.pet.PetSpecies;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Plushies as items: head up wherever they are drawn, the face to the front, and in the middle of slots and item frames. */
class PlushItemTest {
    private static final String FIT = ": PLUSH_FIT in tools/data/gen_data.py does not suit it";

    @BeforeAll
    static void start() {
        PrintStream out = System.out, err = System.err;     // the game puts its own streams there
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        System.setOut(out);
        System.setErr(err);
    }

    /** They stood on their heads once, in every place. */
    @ParameterizedTest
    @EnumSource(PetSpecies.class)
    void headUp(PetSpecies s) {
        for (ItemDisplayContext place : ItemDisplayContext.values()) {
            PoseStack p = new PoseStack();
            int front = switch (place) {    // 1: looks south, -1: looks north
                case GUI, FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND, ON_SHELF -> 1;       // at the player
                case FIXED -> -1;       // at the player too, item frames show the north side
                case HEAD, THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> -1;       // where the player looks
                case NONE, GROUND -> 0;
            };
            if (place == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || place == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) {
                p.scale(-1, -1, 1);     // in a player's model y points down
                Scenes.toHand(p, place.leftHand(), false, 0.1F * Mth.PI);       // who holds an item lifts the arm a little
            }
            Scenes.toPlush(p, s, place);
            Matrix4f to = p.last().pose();
            Vector3f feet = to.transformPosition(new Vector3f(0, 1.5F, 0)), head = to.transformPosition(new Vector3f(0, 1.5F - PlushRenderer.HEIGHT, 0));
            float up = (head.y - feet.y) / head.distance(feet), ahead = to.transformDirection(new Vector3f(0, 0, -1)).normalize().z;
            String where = s.id() + " plush, " + place.getSerializedName();
            assertTrue(up > 0.85F, where + ": its head is not above its feet but at " + up + " (1 = upright, -1 = upside down)");
            assertTrue(front == 0 || ahead * front > 0.6F, where + ": its face looks away, " + ahead * front + " (1 = straight ahead)");
        }
    }

    /** A slot is 16 pixels wide and cuts off what sticks out. */
    @ParameterizedTest
    @EnumSource(PetSpecies.class)
    void wholeInItsSlot(PetSpecies s) {
        float[] ends = ends(item(s, ItemDisplayContext.GUI), Float.MAX_VALUE);
        assertEquals(0, ends[0] + ends[1], 0.2F, s.id() + " left and right" + FIT);
        assertEquals(0, ends[2] + ends[3], 0.2F, s.id() + " above and below" + FIT);
        float size = Math.max(ends[1] - ends[0], ends[3] - ends[2]);
        assertTrue(size > 11 && size < 15, s.id() + " is " + size + " pixels big" + FIT);
    }

    /** Also when the frame is turned. Half of the plush is in the wall, so this is about the part in front of the leather. */
    @ParameterizedTest
    @EnumSource(PetSpecies.class)
    void inTheMiddleOfAnItemFrame(PetSpecies s) {
        float[] ends = ends(Scenes.inFrame(item(s, ItemDisplayContext.FIXED), 0, false), 7.5F);
        assertEquals(0, ends[0] + ends[1], 1.5F, s.id() + " left and right, the tag is only on one side" + FIT);
        assertEquals(0, ends[2] + ends[3], 0.2F, s.id() + " above and below" + FIT);
    }

    private static List<Face> item(PetSpecies s, ItemDisplayContext place) {
        return Scenes.item(s.id() + "_plush", place).values().iterator().next();
    }

    /** Where the painted parts north of {@code z} end: left, right, bottom and top, in pixels from the middle. */
    private static float[] ends(List<Face> faces, float z) {
        float[] ends = {99, -99, 99, -99};
        for (Face f : faces) {
            Vector3f across = new Vector3f(f.v[1]).sub(f.v[0]), down = new Vector3f(f.v[3]).sub(f.v[0]);
            for (int i = 0; i < 64 * 64; i++) {
                float a = (i % 64 + 0.5F) / 64, b = (i / 64 + 0.5F) / 64;
                Vector3f p = new Vector3f(f.v[0]).fma(a, across).fma(b, down);
                if (p.z < z && (f.colour(a, b) >>> 24) > 25) {
                    ends[0] = Math.min(ends[0], p.x);
                    ends[1] = Math.max(ends[1], p.x);
                    ends[2] = Math.min(ends[2], p.y);
                    ends[3] = Math.max(ends[3], p.y);
                }
            }
        }
        return ends;
    }
}
