package net.bentleybear.abracadabra.client;

import java.util.ArrayList;
import java.util.List;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.ability.PhaseAbility;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ExtractBlockScreenEffectEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

/** Mob Scanner outlines the mobs around the player through walls for a while: red if hostile, green if not. */
@EventBusSubscriber(modid = Abracadabra.MODID, value = Dist.CLIENT)
public final class MobScanner {

    private MobScanner() {
    }

    private static final int RADIUS = 32;
    private static final int TICKS = 200;
    private static final int HOSTILE = 0xFFFF4040;
    private static final int FRIENDLY = 0xFF40FF70;

    private static final List<Mob> SCANNED = new ArrayList<>();
    private static int ticksLeft;

    public static void start(Player player) {
        SCANNED.clear();
        SCANNED.addAll(player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(RADIUS)));
        ticksLeft = TICKS;
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        if (ticksLeft > 0 && --ticksLeft == 0) SCANNED.clear();
        SCANNED.removeIf(mob -> mob.isRemoved() || !mob.isAlive() || mob.level() != Minecraft.getInstance().level);
    }

    @SubscribeEvent
    static void onSubmitGeometry(SubmitCustomGeometryEvent event) {
        if (SCANNED.isEmpty()) return;
        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        float partialTick = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        int alpha = Math.min(255, ticksLeft * 255 / 20);
        float width = OreScanner.lineWidth();
        List<Mob> mobs = List.copyOf(SCANNED);
        event.getSubmitNodeCollector().submitCustomGeometry(event.getPoseStack(), OreScanner.XRAY_LINES, (pose, lines) -> {
            for (Mob mob : mobs) {
                // Follow the mob smoothly between ticks.
                Vec3 at = mob.getPosition(partialTick);
                AABB box = mob.getBoundingBox().move(mob.position().scale(-1));
                OreScanner.lines(lines, pose, Shapes.create(box), at.x - camera.x, at.y - camera.y, at.z - camera.z,
                        ARGB.color(alpha, mob instanceof Enemy ? HOSTILE : FRIENDLY), width);
            }
        });
    }

    /** Phase leggings: see out while walking through a wall, instead of the block's texture. */
    @SubscribeEvent
    static void onBlockScreenEffect(ExtractBlockScreenEffectEvent event) {
        if (event.getOverlayType() == ExtractBlockScreenEffectEvent.OverlayType.BLOCK && PhaseAbility.isPhasing(event.getPlayer())) {
            event.setCanceled(true);
        }
    }
}
