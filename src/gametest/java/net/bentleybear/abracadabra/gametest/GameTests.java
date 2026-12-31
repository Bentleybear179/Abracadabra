package net.bentleybear.abracadabra.gametest;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import com.mojang.authlib.GameProfile;

import io.netty.channel.embedded.EmbeddedChannel;

import net.bentleybear.abracadabra.Abracadabra;
import net.bentleybear.abracadabra.ability.Ability;
import net.bentleybear.abracadabra.ability.ModAbilities;
import net.bentleybear.abracadabra.registry.ModEquipment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Registers the tests, and helpers they share. Each runs in its own 24x10x24 room with a stone floor. */
@EventBusSubscriber(modid = Abracadabra.MODID)
public final class GameTests {

    private GameTests() {
    }

    private static final Map<String, Consumer<GameTestHelper>> TESTS = new LinkedHashMap<>();
    private static final int MAX_TICKS = 200;

    static void add(String name, Consumer<GameTestHelper> test) {
        TESTS.put(name, test);
    }

    static {
        UpgradeTests.register();
        GadgetTests.register();
        SpawnerTests.register();
        MachineTests.register();
        FoundryTests.register();
        FurnaceTests.register();
        WrenchTests.register();
        OreTests.register();
        BuildingGadgetTests.register();
    }

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath(Abracadabra.MODID, name);
    }

    @SubscribeEvent
    static void registerFunctions(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, helper -> TESTS.forEach((name, test) -> helper.register(id(name), test)));
    }

    @SubscribeEvent
    static void registerTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> environment = event.registerEnvironment(id("default"));
        for (String name : TESTS.keySet()) {
            event.registerTest(id(name), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(name)),
                    new TestData<>(environment, id("gametest_room"), MAX_TICKS, 0, true)));
        }
    }

    /** A survival player standing at a position in the room, looking along +X. */
    static ServerPlayer player(GameTestHelper helper, double x, double y, double z) {
        var server = helper.getLevel().getServer();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "test-player"), false);
        ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation()) {
            @Override
            public boolean isClientAuthoritative() {
                return false;
            }
        };
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        Vec3 at = helper.absoluteVec(new Vec3(x, y, z));
        player.snapTo(at.x, at.y, at.z, -90, 0);
        player.setYHeadRot(-90);
        helper.runBeforeTestEnd(() -> server.getPlayerList().remove(player));
        return player;
    }

    static ItemStack gear(String name, Ability... abilities) {
        ItemStack stack = new ItemStack(ModEquipment.EQUIPMENT.get(name).get());
        for (Ability ability : abilities) {
            stack = ModAbilities.install(stack, ability);
            if (stack.isEmpty()) throw new IllegalStateException(ability + " does not fit " + name);
        }
        return stack;
    }

    /** Right-clicks a block with an item in the main hand, the way the game does it. */
    static InteractionResult useOn(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos pos, Direction face) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos at = helper.absolutePos(pos);
        return player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at).relative(face, 0.5), face, at, false));
    }
}
