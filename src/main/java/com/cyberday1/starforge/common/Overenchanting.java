package com.cyberday1.starforge.common;

/** Absolute limits for vanilla enchantments that benefit from higher levels. */
final class Overenchanting {
    private Overenchanting() {}

    static int vanillaLimit(String id, int normalMax) {
        int limit = switch (id) {
            case "minecraft:bane_of_arthropods", "minecraft:density", "minecraft:efficiency",
                 "minecraft:impaling", "minecraft:power", "minecraft:sharpness", "minecraft:smite" -> 7;
            case "minecraft:blast_protection", "minecraft:breach", "minecraft:feather_falling",
                 "minecraft:fire_protection", "minecraft:piercing", "minecraft:projectile_protection" -> 6;
            // Four Protection V pieces reach the shared cap of 20. Lure VI prevents bites.
            case "minecraft:fortune", "minecraft:looting", "minecraft:loyalty", "minecraft:luck_of_the_sea",
                 "minecraft:lunge", "minecraft:lure", "minecraft:protection", "minecraft:respiration",
                 "minecraft:riptide", "minecraft:sweeping_edge", "minecraft:thorns", "minecraft:unbreaking" -> 5;
            // Quick Charge V would reduce the charge time to zero.
            case "minecraft:fire_aspect", "minecraft:knockback", "minecraft:punch", "minecraft:quick_charge" -> 4;
            default -> normalMax;
        };
        // A pack can raise the enchantment's own maximum beyond the vanilla limit.
        return Math.max(normalMax, limit);
    }
}
