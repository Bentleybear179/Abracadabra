package net.bentleybear.abracadabra.gadget;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.bentleybear.abracadabra.Abracadabra;

import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;

import org.jspecify.annotations.Nullable;

/**
 * Where each portal gun's two portals are, so that one can send things to the other while that one
 * isn't loaded. A portal that is no longer listed here closes the next time it ticks.
 */
public final class PortalLinks extends SavedData {

    /** One placed portal. {@code along} is the direction a floor or ceiling portal's long side runs. */
    public record End(UUID portal, ResourceKey<Level> level, Vec3 pos, Direction facing, Direction.Axis along) {
        static final Codec<End> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                UUIDUtil.CODEC.fieldOf("portal").forGetter(End::portal),
                Level.RESOURCE_KEY_CODEC.fieldOf("level").forGetter(End::level),
                Vec3.CODEC.fieldOf("pos").forGetter(End::pos),
                Direction.CODEC.fieldOf("facing").forGetter(End::facing),
                Direction.Axis.CODEC.fieldOf("along").forGetter(End::along)).apply(instance, End::new));
    }

    private static final Codec<Map<UUID, End>> ENDS = Codec.unboundedMap(UUIDUtil.STRING_CODEC, End.CODEC);
    private static final Codec<PortalLinks> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ENDS.fieldOf("blue").forGetter(links -> links.blue),
            ENDS.fieldOf("orange").forGetter(links -> links.orange)).apply(instance, PortalLinks::new));
    private static final SavedDataType<PortalLinks> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(Abracadabra.MODID, "portal_links"), () -> new PortalLinks(Map.of(), Map.of()), CODEC);

    /** By portal gun id. */
    private final Map<UUID, End> blue;
    private final Map<UUID, End> orange;

    private PortalLinks(Map<UUID, End> blue, Map<UUID, End> orange) {
        this.blue = new HashMap<>(blue);
        this.orange = new HashMap<>(orange);
    }

    public static PortalLinks get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public @Nullable End end(UUID gun, boolean orange) {
        return (orange ? this.orange : blue).get(gun);
    }

    void set(UUID gun, boolean orange, End end) {
        (orange ? this.orange : blue).put(gun, end);
        setDirty();
    }

    /** Forgets both portals of a gun; they close by themselves. */
    void close(UUID gun) {
        blue.remove(gun);
        orange.remove(gun);
        setDirty();
    }
}
