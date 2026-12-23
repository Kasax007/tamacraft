package net.kasax.tamacraft.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.kasax.tamacraft.client.model.PetModel;
import net.kasax.tamacraft.client.model.PetModels;
import net.kasax.tamacraft.pet.PetAction;
import net.kasax.tamacraft.pet.PetSpecies;
import net.kasax.tamacraft.pet.TamaPet;
import net.minecraft.client.model.geom.builders.LayerDefinition;

/** Every pet in every pose the animator can bring it into: some thousand moments per pet. */
final class PetPoses {
    /** Moments per kind of pose; walking, looking around and breathing are spread evenly over them. More with -PallPoses. */
    private static final int MOMENTS = Integer.getInteger("zfight.moments", 16);
    private static final int ACTION_STEPS = MOMENTS / 2;
    /** The bones of a model are moved around, so every thread has its own. */
    private static final ThreadLocal<Map<PetSpecies, PetModel>> MODELS = ThreadLocal.withInitial(() -> new EnumMap<>(PetSpecies.class));

    private PetPoses() {
    }

    static LayerDefinition layer(PetSpecies s) {
        return switch (s) {
            case DESERT_DRAGON -> PetModels.createDesertDragon();
            case JUNGLE_DRAGON -> PetModels.createJungleDragon();
            case TIDE_DRAGON -> PetModels.createTideDragon();
            case FROST_PENGUIN -> PetModels.createFrostPenguin();
            case EMBER_PUP -> PetModels.createEmberPup();
            case SCULK_WISP -> PetModels.createSculkWisp();
            case VOID_KITTEN -> PetModels.createVoidKitten();
            case PEBBLE_GOLEM -> PetModels.createPebbleGolem();
            case HEX_TOAD -> PetModels.createHexToad();
            case MIMIC -> PetModels.createMimic();
        };
    }

    static PetModel model(PetSpecies s) {
        return MODELS.get().computeIfAbsent(s, k -> new PetModel(layer(k).bakeRoot(), k));
    }

    static Pixels texture(PetSpecies s, String expression) {
        return Pixels.load("assets/tamacraft/" + TamaPet.texture(s, expression).getPath());
    }

    /** The pet at the size it has in the world, feet on y = 0. */
    static List<Face> faces(PetSpecies s, PetRenderState pose) {
        return faces(s, pose, "normal");
    }

    static List<Face> faces(PetSpecies s, PetRenderState pose, String expression) {
        PetModel model = model(s);
        model.setupAnim(pose);
        List<Face> out = new ArrayList<>();
        boolean bothSides = !model.renderType(TamaPet.texture(s, expression)).pipeline().isCull();
        Recorder.add(out, "", model.root(), place(), texture(s, expression), bothSides, -1);
        return out;
    }

    /** Where the renderer puts the model: upside down, at the size of a pet. */
    static PoseStack place() {
        PoseStack p = new PoseStack();
        p.scale(-1, -1, 1);
        p.scale(PetRenderer.MODEL_SCALE, PetRenderer.MODEL_SCALE, PetRenderer.MODEL_SCALE);
        p.translate(0, -1.501F, 0);
        return p;
    }

    /** A pet that does nothing in particular. */
    static PetRenderState standing(PetSpecies s, int flags) {
        PetRenderState p = pose(s, 0);
        p.flags = flags;
        return p;
    }

    /** Calls {@code each} with every pose and its name. */
    static void all(PetSpecies s, BiConsumer<String, PetRenderState> each) {
        Map<String, Consumer<PetRenderState>> states = new LinkedHashMap<>();
        states.put("standing", p -> { });
        states.put("walking", p -> p.walkAnimationSpeed = 0.3F + 0.7F * share(p.ageInTicks * 0.37F));
        states.put("sitting", p -> p.sitting = true);
        states.put("asleep", p -> p.flags |= TamaPet.F_SLEEPING);
        states.put("running in the wheel", p -> p.flags |= TamaPet.F_RUNNING);
        states.put("bathing", p -> p.flags |= TamaPet.F_BATHING);
        states.put("begging", p -> p.flags |= TamaPet.F_BEGGING);
        states.put("begging on the way to its owner", p -> {
            p.flags |= TamaPet.F_BEGGING;
            p.walkAnimationSpeed = 0.3F + 0.7F * share(p.ageInTicks * 0.37F);
        });
        states.put("warming up", p -> p.flags |= TamaPet.F_WARMING);
        states.put("warming up, moving closer", p -> {
            p.flags |= TamaPet.F_WARMING;
            p.walkAnimationSpeed = 0.3F + 0.7F * share(p.ageInTicks * 0.37F);
        });
        states.put("dancing", p -> p.flags |= TamaPet.F_DANCING);
        states.put("dancing while sitting", p -> {
            p.flags |= TamaPet.F_DANCING;
            p.sitting = true;
        });
        states.put("scared", p -> p.flags |= TamaPet.F_SCARED);
        states.put("scared, running away", p -> {
            p.flags |= TamaPet.F_SCARED;
            p.walkAnimationSpeed = 0.3F + 0.7F * share(p.ageInTicks * 0.37F);
        });
        states.put("scared while sitting", p -> {
            p.flags |= TamaPet.F_SCARED;
            p.sitting = true;
        });
        states.put("chasing", p -> {
            p.flags |= TamaPet.F_CHASING;
            p.walkAnimationSpeed = 0.3F + 0.7F * share(p.ageInTicks * 0.37F);
        });
        states.put("fighting", p -> {
            p.flags |= TamaPet.F_AGGRESSIVE;
            p.walkAnimationSpeed = Math.max(0, share(p.ageInTicks * 0.37F) - 0.3F);
        });
        if (s.winged()) {
            states.put("flying", p -> p.flags |= TamaPet.F_FLYING);
        }
        if (s == PetSpecies.FROST_PENGUIN) {
            states.put("sliding", p -> p.flags |= TamaPet.F_SLIDING);
        }
        if (s.gait() == PetSpecies.Gait.SWIM) {
            states.put("swimming", p -> {
                p.swimming = true;
                p.walkAnimationSpeed = 1;
            });
        }
        for (int backpack : new int[]{0, TamaPet.F_BACKPACK}) {
            String with = backpack != 0 ? " with backpack" : "";
            states.forEach((name, change) -> {
                for (int i = 0; i < MOMENTS; i++) {
                    PetRenderState p = pose(s, i);
                    p.flags = backpack;
                    change.accept(p);
                    look(p, i);
                    each.accept(name + with, p);
                }
            });
            for (PetAction a : PetAction.values()) {
                if (!plays(s, a)) {
                    continue;
                }
                for (int i = 0; i <= ACTION_STEPS; i++) {
                    for (int kind = 0; kind < 4; kind++) {      // standing and sitting, looking straight ahead and somewhere else
                        PetRenderState p = pose(s, i * 7 + a.ordinal() * 31);
                        p.flags = backpack;
                        p.sitting = kind % 2 == 1;
                        p.action = a;
                        p.actionT = i / (float) ACTION_STEPS;
                        look(p, kind / 2 * (i * 7 + a.ordinal() * 31 + 1));
                        each.accept((p.sitting ? "sitting, " : "") + a.name().toLowerCase(Locale.ROOT) + with, p);
                    }
                }
            }
        }
    }

    /** Who plays which one-shot animation (see Talents): each kind has its own attack and talent. */
    private static boolean plays(PetSpecies s, PetAction a) {
        return switch (a) {
            case COUGH -> s == PetSpecies.MIMIC;
            case BREATH -> s == PetSpecies.DESERT_DRAGON || s == PetSpecies.TIDE_DRAGON || s == PetSpecies.SCULK_WISP;
            case ATTACK -> !plays(s, PetAction.BREATH);
            case TALENT -> s == PetSpecies.JUNGLE_DRAGON || s == PetSpecies.TIDE_DRAGON || s == PetSpecies.EMBER_PUP
                    || s == PetSpecies.SCULK_WISP || s == PetSpecies.VOID_KITTEN || s == PetSpecies.HEX_TOAD;
            default -> true;
        };
    }

    /** The same pet some ticks later (or earlier). */
    static PetRenderState later(PetRenderState p, float ticks) {
        PetRenderState q = new PetRenderState();
        q.species = p.species;
        q.tame = p.tame;
        q.mood = p.mood;
        q.flags = p.flags;
        q.sitting = p.sitting;
        q.swimming = p.swimming;
        q.xRot = p.xRot;
        q.yRot = p.yRot;
        q.ageInTicks = p.ageInTicks + ticks;
        q.walkAnimationSpeed = p.walkAnimationSpeed;
        q.walkAnimationPos = p.walkAnimationPos + p.walkAnimationSpeed * ticks;
        q.action = p.action;
        q.actionT = p.action == null ? p.actionT : Math.clamp(p.actionT + ticks / p.action.length, 0F, 1F);
        return q;
    }

    /** Moment {@code i}: time and step spread evenly (golden-ratio steps). */
    private static PetRenderState pose(PetSpecies s, int i) {
        PetRenderState p = new PetRenderState();
        p.species = s;
        p.tame = true;
        p.mood = 100 * share(i * 0.7548777F);
        p.ageInTicks = 400 * share(i * 0.5698403F);
        p.walkAnimationPos = 20 * share(i * 0.6180340F);
        return p;
    }

    /** Every fourth one looks straight ahead, the others somewhere else, as far as the pet can turn its head. */
    private static void look(PetRenderState p, int i) {
        float up = p.sitting || p.has(TamaPet.F_SLEEPING) ? 20 : 40;    // TamaPet.getMaxHeadXRot
        p.xRot = i % 4 == 0 ? 0 : up * (2 * share(i * 0.8191725F) - 1);
        p.yRot = i % 4 == 0 ? 0 : 50 * (2 * share(i * 0.6710436F) - 1);
    }

    private static float share(float f) {
        return f - (float) Math.floor(f);
    }
}
