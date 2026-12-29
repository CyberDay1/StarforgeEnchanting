package com.cyberday1.starforge.test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.fml.ModList;

/** Registers the selected GameTest profile for both NeoForge test runners. */
public final class StarforgeTests {
    public static final Map<String, Consumer<GameTestHelper>> ALL = new LinkedHashMap<>();
    public static final String TEMPLATE = "empty";
    private static final String PREFIX = System.getenv().getOrDefault("STARFORGE_TESTS", "");
    // NeoVeinminer 1.0.0 and its successor NeoEnchants register the same fixtures under different IDs.
    static final String VEIN_NAMESPACE = ModList.get().isLoaded("neoveinminer") ? "neoveinminer" : "neoenchants";

    private static void reg(String name, Consumer<GameTestHelper> body) {
        if (!name.startsWith(PREFIX)) {
            return;
        }
        ALL.put(name, body);
    }

    /** Filter at registration, so the GameTest runner counts only cases that actually run. */
    public static void register() {
        ModList mods = ModList.get();
        if (!mods.isLoaded("neoenchants") && System.getenv("STARFORGE_WITH_NEOENCHANTS") != null) {
            throw new IllegalStateException("STARFORGE_WITH_NEOENCHANTS requires NeoEnchants");
        }
        if (!mods.isLoaded("neoveinminer") && System.getenv("STARFORGE_WITH_NVM") != null) {
            throw new IllegalStateException("STARFORGE_WITH_NVM requires NeoVeinminer");
        }
        boolean veinMine = mods.isLoaded(VEIN_NAMESPACE);
        if (PREFIX.equals("claim_access") && mods.isLoaded("openpartiesandclaims")) {
            reg("claim_access", ClaimTests::claimAccess);
        } else if (PREFIX.equals("apothic_levels") && mods.isLoaded("apothic_enchanting")) {
            reg("apothic_levels", ApothicTests::apothicLevels);
        } else if ("1".equals(System.getenv("STARFORGE_TEST_UNLOCKS"))) {
            reg("unlocks_validation", AccessTests::unlockValidation);
            reg("unlocks_general", AccessTests::unlockGeneral);
            reg("unlocks_efficiency", AccessTests::unlockEfficiency);
            reg("unlocks_conversion", AccessTests::unlockConversion);
            if (veinMine) {
                reg("unlocks_" + VEIN_NAMESPACE, AccessTests::unlockNeoEnchants);
            }
        } else if ("1".equals(System.getenv("STARFORGE_TEST_KUBEJS"))) {
            if (!ModList.get().isLoaded("kubejs")) {
                throw new IllegalStateException("STARFORGE_TEST_KUBEJS requires KubeJS");
            }
            if (PREFIX.equals("kubejs_mastery")) {
                reg("kubejs_mastery", AccessTests::kubejsMastery);
            }
            reg("kubejs_efficiency", AccessTests::kubejsEfficiency);
            if (veinMine) {
                reg("kubejs_" + VEIN_NAMESPACE, AccessTests::kubejsNeoEnchants);
            }
        } else if ("1".equals(System.getenv("STARFORGE_TEST_POLICY"))) {
            reg("policy_access", AccessTests::policyAccess);
            reg("policy_purchase", AccessTests::policyPurchase);
            reg("policy_revocation", AccessTests::policyRevocation);
            if (veinMine) {
                reg("policy_" + VEIN_NAMESPACE, AccessTests::policyNeoEnchants);
            }
        } else {
            registerDefaults(List.of("neoveinminer", "neoenchants").stream().filter(mods::isLoaded).toList());
        }
        if (ALL.isEmpty()) {
            throw new IllegalArgumentException("No Starforge GameTests match STARFORGE_TESTS=" + PREFIX);
        }
    }

    private static void registerDefaults(List<String> companions) {
        reg("registration", TableBlockTests::registration);
        reg("creative_tabs", TableBlockTests::creativeTabs);
        reg("recipe", TableBlockTests::recipe);
        reg("shape", TableBlockTests::shape);
        reg("open", MenuLifecycleTests::open);
        reg("client_menu", MenuLifecycleTests::clientMenu);
        reg("large_unlocks", AccessTests::largeUnlocks);
        reg("selection", EnchantmentTests::selection);
        reg("search", EnchantmentTests::search);
        if (!companions.isEmpty()) {
            reg("search_" + VEIN_NAMESPACE, h -> EnchantmentTests.searchNeoEnchants(h, companions));
        }
        reg("offered", EnchantmentTests::offered);
        reg("item_support", EnchantmentTests::itemSupport);
        reg("item_hooks", EnchantmentTests::itemHooks);
        reg("transformed_output", EnchantmentTests::transformedOutput);
        for (String namespace : companions) {
            reg(namespace + "_offered", h -> EnchantmentTests.neoEnchantsOffered(h, namespace));
        }
        if (!companions.isEmpty()) {
            reg("overenchanting_modded", AccessTests::moddedLimits);
        }
        reg("conflicts", EnchantmentTests::conflicts);
        reg("price", PricingTests::price);
        reg("price_boundary", PricingTests::priceBoundary);
        reg("pricing", PricingTests::upgradeCosts);
        reg("pricing_bounds", PricingTests::pricingBounds);
        reg("overenchanting_limits", AccessTests::vanillaLimits);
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
        reg("payment_preview", PaymentPreviewTests::paymentPreview);
        reg("payment_quick_close", PurchaseTests::paymentQuickClose);
        reg("forced_close_sync", PurchaseTests::forcedCloseSync);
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
        reg("overflow_pickup", MenuLifecycleTests::overflowPickup);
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
