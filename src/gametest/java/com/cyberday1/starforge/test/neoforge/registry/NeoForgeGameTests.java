package com.cyberday1.starforge.test.neoforge.registry;

import com.cyberday1.starforge.test.StarforgeTests;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registry-driven GameTests (1.21.5+): test functions + test instances. */
public final class NeoForgeGameTests {
    private static final String NS = "starforge_enchanting_test";
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
        DeferredRegister.create(Registries.TEST_FUNCTION, NS);

    private NeoForgeGameTests() {}

    public static void register(IEventBus modBus) {
        StarforgeTests.ALL.forEach((name, fn) -> FUNCTIONS.register(name, () -> fn));
        FUNCTIONS.register(modBus);
        modBus.addListener(NeoForgeGameTests::onRegisterTests);
    }

    private static Identifier testId(String path) {
        return Identifier.fromNamespaceAndPath(NS, path);
    }

    private static void onRegisterTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> env =
            event.registerEnvironment(testId("default"), new TestEnvironmentDefinition.AllOf(List.of()));
        Identifier template = testId(StarforgeTests.TEMPLATE);
        for (String name : StarforgeTests.ALL.keySet()) {
            Identifier id = testId(name);
            event.registerTest(id, new FunctionGameTestInstance(
                ResourceKey.create(Registries.TEST_FUNCTION, id),
                new TestData<>(env, template, 100, 0, true)));
        }
    }
}
