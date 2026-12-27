package com.cyberday1.starforge.test;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.fml.ModList;

/** Registers the selected GameTest profile for both NeoForge test runners. */
public final class StarforgeTests {
    public static final Map<String, Consumer<GameTestHelper>> ALL = new LinkedHashMap<>();
    public static final String TEMPLATE = "empty";
    private static final String PREFIX = System.getenv().getOrDefault("STARFORGE_TESTS", "");

    private static void reg(String name, Consumer<GameTestHelper> body) {
        if (!name.startsWith(PREFIX)) {
            return;
        }
        ALL.put(name, body);
    }

    /** Filter at registration, so the GameTest runner counts only cases that actually run. */
    public static void register(boolean neoVeinminer) {
        if (!neoVeinminer && System.getenv("STARFORGE_WITH_NVM") != null) {
            throw new IllegalStateException("STARFORGE_WITH_NVM requires NeoVeinminer");
        }
        if ("1".equals(System.getenv("STARFORGE_TEST_UNLOCKS"))) {
            reg("unlocks_validation", AccessTests::unlockValidation);
            reg("unlocks_general", AccessTests::unlockGeneral);
            reg("unlocks_efficiency", AccessTests::unlockEfficiency);
            if (neoVeinminer) {
                reg("unlocks_neoveinminer", AccessTests::unlockNeoVeinminer);
            }
        } else if ("1".equals(System.getenv("STARFORGE_TEST_KUBEJS"))) {
            if (!ModList.get().isLoaded("kubejs")) {
                throw new IllegalStateException("STARFORGE_TEST_KUBEJS requires KubeJS");
            }
            reg("kubejs_efficiency", AccessTests::kubejsEfficiency);
            if (neoVeinminer) {
                reg("kubejs_neoveinminer", AccessTests::kubejsNeoVeinminer);
            }
        } else if ("1".equals(System.getenv("STARFORGE_TEST_POLICY"))) {
            reg("policy_access", AccessTests::policyAccess);
            reg("policy_purchase", AccessTests::policyPurchase);
            reg("policy_revocation", AccessTests::policyRevocation);
            if (neoVeinminer) {
                reg("policy_neoveinminer", AccessTests::policyNeoVeinminer);
            }
        } else {
            registerDefaults(neoVeinminer);
        }
        if (ALL.isEmpty()) {
            throw new IllegalArgumentException("No Starforge GameTests match STARFORGE_TESTS=" + PREFIX);
        }
    }

    private static void registerDefaults(boolean neoVeinminer) {
        reg("registration", TableBlockTests::registration);
        reg("recipe", TableBlockTests::recipe);
        reg("shape", TableBlockTests::shape);
        reg("open", MenuLifecycleTests::open);
        reg("client_menu", MenuLifecycleTests::clientMenu);
        reg("large_unlocks", AccessTests::largeUnlocks);
        reg("selection", EnchantmentTests::selection);
        reg("search", EnchantmentTests::search);
        if (neoVeinminer) {
            reg("search_neoveinminer", EnchantmentTests::searchNeoVeinminer);
        }
        reg("offered", EnchantmentTests::offered);
        reg("item_support", EnchantmentTests::itemSupport);
        reg("item_hooks", EnchantmentTests::itemHooks);
        if (neoVeinminer) {
            reg("neoveinminer_offered", EnchantmentTests::neoVeinminerOffered);
        }
        reg("conflicts", EnchantmentTests::conflicts);
        reg("price", PricingTests::price);
        reg("price_boundary", PricingTests::priceBoundary);
        reg("pricing", PricingTests::upgradeCosts);
        reg("pricing_bounds", PricingTests::pricingBounds);
        reg("shortage", PricingTests::shortage);
        reg("xp_math", PricingTests::xpMath);
        reg("xp_extreme", PricingTests::xpExtreme);
        reg("offhand_payment", DiamondTests::offhandPayment);
        reg("offhand_sync", DiamondTests::offhandSync);
        reg("diamond_slot", DiamondTests::diamondSlot);
        reg("diamond_payment", DiamondTests::diamondPayment);
        reg("diamond_sharing", DiamondTests::diamondSharing);
        reg("payment_change", DiamondTests::paymentChange);
        reg("payment_feedback", PurchaseTests::paymentFeedback);
        reg("diamond_drops", DiamondTests::diamondDrops);
        reg("books", PurchaseTests::books);
        reg("input_clicks", PurchaseTests::inputClicks);
        reg("packet", PurchaseTests::packet);
        reg("hostile_requests", PurchaseTests::hostileRequests);
        reg("input_revision", PurchaseTests::inputRevision);
        reg("close", MenuLifecycleTests::close);
        reg("shutdown", MenuLifecycleTests::shutdown);
        reg("autosave", MenuLifecycleTests::autosave);
        reg("autosave_overflow", MenuLifecycleTests::autosaveOverflow);
        reg("disconnect", MenuLifecycleTests::disconnect);
        reg("death", MenuLifecycleTests::death);
        reg("death_keep_inventory", MenuLifecycleTests::deathKeepInventory);
        reg("vanishing", MenuLifecycleTests::vanishing);
        reg("input_swap", MenuLifecycleTests::inputSwap);
        reg("broken_while_open", MenuLifecycleTests::brokenWhileOpen);
        reg("two_players", MenuLifecycleTests::twoPlayers);
        reg("mining", TableBlockTests::mining);
        reg("explosions", TableBlockTests::explosions);
        reg("custom_name", TableBlockTests::customName);
        reg("stars", TableBlockTests::stars);
        reg("star_setting", TableBlockTests::starSetting);
    }

    private StarforgeTests() {}
}
