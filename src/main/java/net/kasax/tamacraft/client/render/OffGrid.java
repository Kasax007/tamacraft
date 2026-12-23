package net.kasax.tamacraft.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.BlockPos;

/**
 * Running wheels and plushies are bigger than their block, so two of them next to each other reach into each other. Their faces
 * would lie in the same planes and flicker (z-fighting). So each of them stands a hair off its place, about a fifth of a pixel,
 * and never like the ones beside it and corner to corner with it.
 * <p>
 * The amounts are the best ones found by trying out every two plushies in all of their sixteen turns, every two wheels, plushies
 * next to wheels, and both next to every piece of furniture. {@code ZFightTest} checks them.
 */
@Environment(EnvType.CLIENT)
final class OffGrid {
    private OffGrid() {
    }

    /** This way or that way in all three directions, so also not the same for wheels on top of each other. */
    static void wheel(PoseStack poseStack, BlockPos pos) {
        float shift = (odd(pos.getX() + pos.getY() + pos.getZ()) ? 0.198F : -0.198F) + (odd(pos.getZ()) ? 0.012F : -0.012F);
        move(poseStack, shift, shift, shift);
    }

    /** Only ever down, a plush must not float above the ground. */
    static void plush(PoseStack poseStack, BlockPos pos) {
        boolean odd = odd(pos.getX() + pos.getZ());
        move(poseStack, odd(pos.getZ()) ? 0.204F : 0, odd ? -0.07F : -0.04F, odd ? 0.204F : 0);
    }

    /** In pixels. */
    private static void move(PoseStack poseStack, float x, float y, float z) {
        poseStack.translate(x / 16F, y / 16F, z / 16F);
    }

    private static boolean odd(int n) {
        return (n & 1) != 0;
    }
}
