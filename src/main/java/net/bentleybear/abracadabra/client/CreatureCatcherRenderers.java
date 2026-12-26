package net.bentleybear.abracadabra.client;

import java.time.Duration;
import java.util.Optional;
import java.util.function.Consumer;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.serialization.MapCodec;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.gadget.CreatureCatcherItem;
import net.bentleybear.abracadabra.gadget.Gadgets;
import net.bentleybear.abracadabra.gadget.ThrownCreatureCatcher;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/** Shows the mob in a Creature Catcher, and how it goes in and comes out. */
public final class CreatureCatcherRenderers {

    private CreatureCatcherRenderers() {
    }

    /** A mob standing still, ready to draw, and its size. */
    private record Creature(Level level, EntityRenderState state, float size) {}

    /** By the item's data, which stays the same object while the item doesn't change. */
    private static final Cache<Object, Optional<Creature>> CREATURES =
            CacheBuilder.newBuilder().weakKeys().expireAfterAccess(Duration.ofMinutes(1)).build();

    private static @Nullable Creature creature(ItemStack catcher) {
        Minecraft minecraft = Minecraft.getInstance();
        Object data = catcher.get(DataComponents.ENTITY_DATA);
        if (data == null || minecraft.level == null) return null;
        Optional<Creature> known = CREATURES.getIfPresent(data);
        if (known == null || known.isPresent() && known.get().level != minecraft.level) {
            try {
                known = Optional.ofNullable(create(minecraft, catcher));
            } catch (RuntimeException exception) {
                // Better an empty-looking catcher than a crash for as long as somebody carries it.
                Abracadabra.LOGGER.warn("Can't show the creature in a Creature Catcher", exception);
                known = Optional.empty();
            }
            CREATURES.put(data, known);
        }
        return known.orElse(null);
    }

    private static @Nullable Creature create(Minecraft minecraft, ItemStack catcher) {
        Entity entity = CreatureCatcherItem.creature(catcher, minecraft.level);
        if (entity == null) return null;
        // It is never in the world, so it has no number of its own. Mob spawners do the same.
        entity.setId(-1);
        entity.snapTo(0, 0, 0, 0, 0);
        entity.setYBodyRot(0);
        entity.setYHeadRot(0);
        entity.setOldPosAndRot();
        if (entity instanceof net.minecraft.world.entity.LivingEntity living) {
            living.yBodyRotO = 0;
            living.yHeadRotO = 0;
        }
        EntityRenderState state = minecraft.getEntityRenderDispatcher().extractEntity(entity, 1);
        // Only the mob itself.
        state.nameTag = null;
        state.scoreText = null;
        state.leashStates = null;
        state.displayFireAnimation = false;
        state.outlineColor = 0;
        state.shadowPieces.clear();
        return new Creature(minecraft.level, state, Math.max(entity.getBbWidth(), entity.getBbHeight()));
    }

    private static void submit(Creature creature, PoseStack pose, SubmitNodeCollector collector, int light, CameraRenderState camera) {
        creature.state.lightCoords = light;
        Minecraft.getInstance().getEntityRenderDispatcher().submit(creature.state, camera, 0, 0, 0, pose, collector);
    }

    /** The mob inside the item. */
    public static class Inside implements SpecialModelRenderer<Creature> {
        private static final CameraRenderState CAMERA = new CameraRenderState();

        @Override
        public @Nullable Creature extractArgument(ItemStack stack) {
            return creature(stack);
        }

        @Override
        public void submit(@Nullable Creature creature, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
            if (creature == null) return;
            pose.pushPose();
            // Standing on the base, turned a little, and small enough to fit whatever its size.
            pose.translate(0.5F, 0.125F, 0.5F);
            float scale = creature.size <= 0 ? 0.5F : 0.5F / creature.size;
            pose.scale(scale, scale, scale);
            pose.rotateDegrees(Axis.YP, -30);
            CreatureCatcherRenderers.submit(creature, pose, collector, light, CAMERA);
            pose.popPose();
        }

        /** The catcher around it is bigger. */
        @Override
        public void getExtents(Consumer<Vector3fc> output) {
        }

        public record Unbaked() implements SpecialModelRenderer.Unbaked<Creature> {
            public static final MapCodec<Unbaked> MAP_CODEC = MapCodec.unit(new Unbaked());

            @Override
            public SpecialModelRenderer<Creature> bake(SpecialModelRenderer.BakingContext context) {
                return new Inside();
            }

            @Override
            public MapCodec<Unbaked> type() {
                return MAP_CODEC;
            }
        }
    }

    public static class ThrownState extends EntityRenderState {
        final ItemStackRenderState item = new ItemStackRenderState();
        private @Nullable Creature creature;
        private Vec3 offset = Vec3.ZERO;
        private float scale;
        private float yRot;
        private float spin;
    }

    /** The catcher in flight, and the mob shrinking into it or growing out of it. */
    public static class Thrown extends EntityRenderer<ThrownCreatureCatcher, ThrownState> {
        private final ItemModelResolver items;

        public Thrown(EntityRendererProvider.Context context) {
            super(context);
            items = context.getItemModelResolver();
        }

        @Override
        public ThrownState createRenderState() {
            return new ThrownState();
        }

        /** The mob is much bigger than the catcher. */
        @Override
        protected boolean affectedByCulling(ThrownCreatureCatcher entity) {
            return entity.creature().isEmpty();
        }

        @Override
        public void extractRenderState(ThrownCreatureCatcher entity, ThrownState state, float partialTicks) {
            super.extractRenderState(entity, state, partialTicks);
            ItemStack inside = entity.creature();
            state.creature = inside.isEmpty() ? null : creature(inside);
            items.updateForNonLiving(state.item, inside.isEmpty() ? entity.getItem() : new ItemStack(Gadgets.CREATURE_CATCHER.get()),
                    ItemDisplayContext.GROUND, entity);
            state.spin = 0;
            if (inside.isEmpty()) return;
            float time = entity.animation() == 0 ? 0 : entity.animation() - 1 + partialTicks;
            state.spin = 10 * time;
            float progress = Math.min(time / ThrownCreatureCatcher.ANIMATION_TICKS, 1);
            // How much of the mob is out, slow at the start and the end.
            state.scale = 0.5F - 0.5F * Mth.cos(Mth.PI * (entity.isCatching() ? 1 - progress : progress));
            Vec3 middle = new Vec3(0, entity.getBbHeight() / 2, 0);
            state.offset = middle.lerp(entity.creaturePosition().subtract(state.x, state.y, state.z), state.scale);
            state.yRot = CreatureCatcherItem.yRot(inside);
        }

        @Override
        public void submit(ThrownState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            pose.pushPose();
            pose.rotate(camera.orientation);
            pose.rotateDegrees(Axis.YP, 180 + state.spin);
            state.item.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
            pose.popPose();
            if (state.creature != null && state.scale > 0.001F) {
                pose.pushPose();
                pose.translate(state.offset.x, state.offset.y, state.offset.z);
                pose.scale(state.scale, state.scale, state.scale);
                pose.rotateDegrees(Axis.YP, -state.yRot);
                CreatureCatcherRenderers.submit(state.creature, pose, collector, state.lightCoords, camera);
                pose.popPose();
            }
            super.submit(state, pose, collector, camera);
        }
    }
}
