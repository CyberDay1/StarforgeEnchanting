package com.cyberday1.starforge.test.neoforge.legacy;

import com.cyberday1.starforge.test.StarforgeTests;
import java.util.List;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.TestFunction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.gametest.GameTestHolder;

/** Use the same selected cases as the registry-driven runner. */
@GameTestHolder("starforge_enchanting_test")
public final class NeoForgeGameTests {
    private NeoForgeGameTests() {}

    public static void register(IEventBus modBus) {
        // This loader discovers the generator through @GameTestHolder.
    }

    @GameTestGenerator
    public static List<TestFunction> tests() {
        return StarforgeTests.ALL.entrySet().stream().map(entry -> new TestFunction(
            "defaultBatch", entry.getKey(), "starforge_enchanting_test:" + StarforgeTests.TEMPLATE,
            100, 0, true, entry.getValue())).toList();
    }
}
