package net.bentleybear.abracadabra.ability;

import java.util.Set;

import com.mojang.serialization.Codec;

import io.netty.buffer.ByteBuf;

import net.bentleybear.abracadabra.item.GemToolItem;

import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

import static net.bentleybear.abracadabra.ability.GearKind.AXE;
import static net.bentleybear.abracadabra.ability.GearKind.BOOTS;
import static net.bentleybear.abracadabra.ability.GearKind.BOW;
import static net.bentleybear.abracadabra.ability.GearKind.CHESTPLATE;
import static net.bentleybear.abracadabra.ability.GearKind.HELMET;
import static net.bentleybear.abracadabra.ability.GearKind.HOE;
import static net.bentleybear.abracadabra.ability.GearKind.LEGGINGS;
import static net.bentleybear.abracadabra.ability.GearKind.PICKAXE;
import static net.bentleybear.abracadabra.ability.GearKind.SHOVEL;
import static net.bentleybear.abracadabra.ability.GearKind.SWORD;

/**
 * Abilities that upgrades add to tools and armor, from Just Dire Things.
 *
 * Each one fits some kinds of gear from a minimum tier up ({@link GearKind#tier}).
 * {@code settings} is how many "on" settings it has: 1 for a plain on/off switch,
 * more for abilities like the hammer whose size can be chosen. A stored setting of
 * 0 is off.
 */
public enum Ability implements StringRepresentable {
    HAMMER("hammer", 2, 3, PICKAXE, SHOVEL, HOE),
    ORE_MINER("oreminer", 1, 1, PICKAXE),
    TREE_FELLER("treefeller", 1, 1, AXE),
    LEAF_BREAKER("leafbreaker", 1, 1, AXE),
    LAWNMOWER("lawnmower", 1, 1, SHOVEL),
    SKY_SWEEPER("skysweeper", 1, 1, SHOVEL),
    SMELTER("smelter", 2, 1, PICKAXE, AXE, SHOVEL),
    DROP_TELEPORT("dropteleport", 3, 1, PICKAXE, AXE, SHOVEL, HOE, SWORD),
    INSTANT_BREAK("instabreak", 4, 1, PICKAXE, AXE, SHOVEL),
    FORTUNE("fortune", 1, 10, PICKAXE, AXE, SHOVEL, HOE),
    EFFICIENCY("efficiency", 1, 5, PICKAXE, AXE, SHOVEL, HOE),
    SILK_TOUCH("silktouch", 1, 1, PICKAXE, AXE, SHOVEL, HOE),
    // Armor (ArmorAbilities)
    NIGHT_VISION("nightvision", 3, 1, HELMET),
    WATER_BREATHING("waterbreathing", 3, 1, HELMET),
    FLIGHT("flight", 4, 1, CHESTPLATE),
    ELYTRA("elytra", 3, 1, CHESTPLATE),
    LAVA_IMMUNITY("lavaimmunity", 4, 1, CHESTPLATE),
    WALK_SPEED("walkspeed", 1, 3, LEGGINGS),
    RUN_SPEED("runspeed", 1, 3, LEGGINGS),
    SWIM_SPEED("swimspeed", 2, 3, LEGGINGS),
    STEP_HEIGHT("stepheight", 1, 1, BOOTS),
    JUMP_BOOST("jumpboost", 1, 3, BOOTS),
    NEGATE_FALL_DAMAGE("negatefalldamage", 3, 1, BOOTS),
    VIBRATION_DAMPENING("vibrationdampening", 2, 1, BOOTS),
    STEADY_ICE("steadyice", 2, 1, BOOTS),
    // Active: used with their key, then on cooldown (ActiveAbilities)
    DEBUFF_REMOVER("debuffremover", 4, 1, HELMET),
    INVULNERABILITY("invulnerability", 1, 1, CHESTPLATE),
    EXTINGUISH("extinguish", 2, 1, CHESTPLATE),
    DEATH_PROTECTION("deathprotection", 4, 1, CHESTPLATE),
    DECOY("decoy", 3, 1, LEGGINGS),
    GROUND_STOMP("groundstomp", 2, 1, BOOTS),
    EARTHQUAKE("earthquake", 4, 1, BOOTS),
    CAUTERIZE_WOUNDS("cauterizewounds", 2, 1, SWORD),
    ORE_SCANNER("orescanner", 1, 1, PICKAXE),
    ORE_XRAY("orexray", 4, 1, PICKAXE), // switched on and off, not timed
    MOB_SCANNER("mobscanner", 1, 1, SWORD),
    GLOWING("glowing", 4, 1, SWORD),
    STUPEFY("stupefy", 2, 1, HELMET),
    NO_AI("noai", 4, 1, HELMET),
    // Passive
    FE_POWER("fepower", 1, 1, PICKAXE, AXE, SHOVEL, HOE, SWORD), // only on tools that can break (GemToolItem)
    SMOKER("smoker", 2, 1, SWORD),
    MIND_FOG("mindfog", 1, 1, HELMET),
    TIME_PROTECTION("timeprotection", 4, 1, CHESTPLATE),
    PHASE("phase", 4, 1, LEGGINGS, BOW),
    // Bows and crossbows (BowAbilities)
    POTION_ARROW("potionarrow", 1, 1, BOW),
    SPLASH("splash", 2, 1, BOW),
    LINGERING("lingering", 3, 1, BOW),
    HOMING("homing", 3, 2, BOW),
    EPIC_ARROW("epicarrow", 4, 1, BOW), // its key readies the next shot
    // Built into the wands (WandItem), with no upgrade items
    LAVA_REPAIR("lavarepair", 0, 1),
    AIR_BURST("airburst", 0, 8),
    VOID_SHIFT("voidshift", 0, 60),
    ECLIPSE_GATE("eclipsegate", 0, 20);

    public static final Codec<Ability> CODEC = StringRepresentable.fromEnum(Ability::values);
    public static final StreamCodec<ByteBuf, Ability> STREAM_CODEC =
            ByteBufCodecs.idMapper(id -> values()[id], Ability::ordinal);

    private final String id;
    private final int minTier;
    private final int settings;
    private final Set<GearKind> kinds;

    Ability(String id, int minTier, int settings, GearKind... kinds) {
        this.id = id;
        this.minTier = minTier;
        this.settings = settings;
        this.kinds = Set.of(kinds);
    }

    public String id() {
        return id;
    }

    public int settings() {
        return settings;
    }

    public Set<GearKind> kinds() {
        return kinds;
    }

    public int minTier() {
        return minTier;
    }

    /** Whether this ability can be installed on {@code stack}. */
    public boolean fits(ItemStack stack) {
        if (this == FE_POWER && !(stack.getItem() instanceof GemToolItem && stack.isDamageableItem())) return false;
        return GearKind.tier(stack) >= minTier && GearKind.of(stack).stream().anyMatch(kinds::contains);
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public Component displayName() {
        return Component.translatable("ability.abracadabra." + id);
    }

    /** What it does. Efficiency also names the highest level {@code gear} can reach, or every limit if that is empty. */
    public Component description(ItemStack gear) {
        String key = "ability.abracadabra." + id + ".desc";
        if (this != EFFICIENCY) return Component.translatable(key);
        return Component.translatable(key, gear.isEmpty() ? Component.translatable("ability.abracadabra.efficiency.limits") : settingName(maxUpgrades(gear)));
    }

    /** Whether it comes with a wand, so there is no upgrade for it. */
    public boolean isWandAbility() {
        return kinds.isEmpty();
    }

    /** Whether its level is picked on a slider. It is remembered, as a negative number, while the ability is off. */
    public boolean hasSlider() {
        return switch (this) {
            case FORTUNE, EFFICIENCY, WALK_SPEED, RUN_SPEED, SWIM_SPEED, JUMP_BOOST -> true;
            default -> isWandAbility() && settings > 1;
        };
    }

    /** Whether each extra upgrade of this kind adds a level (Fortune and Efficiency). */
    public boolean isLayered() {
        return this == FORTUNE || this == EFFICIENCY;
    }

    /** How many of this upgrade {@code gear} can take: one, or one per level. Gem tools stop at Efficiency III. */
    public int maxUpgrades(ItemStack gear) {
        if (this == EFFICIENCY && GearKind.tier(gear) == 1) return 3;
        return isLayered() ? settings : 1;
    }

    /** Seconds before an active ability can be used again; 0 for the others. */
    public int cooldownSeconds() {
        return switch (this) {
            case DEBUFF_REMOVER, INVULNERABILITY, CAUTERIZE_WOUNDS -> 60;
            case EXTINGUISH, GROUND_STOMP -> 10;
            case DECOY, EARTHQUAKE, STUPEFY, GLOWING -> 30;
            case ORE_SCANNER, MOB_SCANNER -> 20;
            case NO_AI, EPIC_ARROW -> 120;
            case DEATH_PROTECTION -> 300;
            default -> 0;
        };
    }

    /** Whether its key uses the ability instead of switching it on and off. Death Protection works by itself. */
    public boolean usedWithKey() {
        return cooldownSeconds() > 0 && this != DEATH_PROTECTION || isWandAbility() && this != LAVA_REPAIR;
    }

    /**
     * Whether a right-click (unless set otherwise) or a left-click can use it as well as a key. Armor isn't held,
     * and a right-click draws a bow.
     */
    public boolean usedWithClick() {
        return usedWithKey() && (isWandAbility() || kinds.stream().anyMatch(GearKind::isTool));
    }

    /** Whether it goes on something held instead of worn, so its key can work from anywhere in the inventory. */
    public boolean isHeld() {
        return isWandAbility() || kinds.contains(GearKind.BOW) || kinds.stream().anyMatch(GearKind::isTool);
    }

    /** The ability this one is an upgraded version of, and replaces when installed (Ore X-ray replaces Ore Scanner). */
    public Ability upgradeOf() {
        return this == ORE_XRAY ? ORE_SCANNER : null;
    }

    /** The ability that is switched off when this one is switched on. */
    public Ability rival() {
        return switch (this) {
            case FORTUNE -> SILK_TOUCH;
            case SILK_TOUCH -> FORTUNE;
            default -> null;
        };
    }

    /** "On", "Off", a number, or a named setting such as "5x5". */
    public Component settingName(int setting) {
        if (setting <= 0) return Component.translatable("ability.abracadabra.off");
        if (isWandAbility() && settings > 1) return Component.literal(Integer.toString(setting));
        if (settings == 1) return Component.translatable("ability.abracadabra.on");
        return Component.translatable("ability.abracadabra." + id + "." + setting);
    }
}
