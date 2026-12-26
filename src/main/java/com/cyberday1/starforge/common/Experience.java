package com.cyberday1.starforge.common;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** XP in points, from level + progress. {@code totalExperience} is a lifetime counter and drifts. */
public final class Experience {
    /** Absorbs float error in the progress bar, so 54.9999 counts as 55. */
    private static final double SLACK = 0.01;
    /** Last level whose starting XP fits in a signed long. */
    private static final int MAX_LEVEL = 1_431_655_783;

    private Experience() {}

    /** Points from {@code level} to the next. Same numbers as Player.getXpNeededForNextLevel. */
    public static long toNext(long level) {
        if (level <= 0) {
            return 7;
        }
        if (level > (Long.MAX_VALUE - 112) / 9 + 30) {
            return Long.MAX_VALUE;
        }
        return level >= 30 ? 112 + (level - 30) * 9 : level >= 15 ? 37 + (level - 15) * 5 : 7 + level * 2;
    }

    /** Points from nothing to the start of {@code level}, saturating at Long.MAX_VALUE. */
    public static long atLevel(long level) {
        if (level <= 0) {
            return 0;
        }
        if (level > MAX_LEVEL) {
            return Long.MAX_VALUE;
        }
        if (level <= 15) {
            return level * (level + 6);
        }
        if (level <= 30) {
            return 315 + (level - 15) * 37 + (level - 15) * (level - 16) / 2 * 5;
        }
        return 1395 + (level - 30) * 112 + (level - 30) * (level - 31) / 2 * 9;
    }

    private static double bar(Player p) {
        return (double) Math.clamp(p.experienceProgress, 0F, 1F) * toNext(p.experienceLevel);
    }

    private static long whole(double bar) {
        return (long) Math.floor(bar + SLACK);
    }

    /** Whole points the player can spend. */
    public static long points(Player p) {
        long base = atLevel(p.experienceLevel);
        return base + Math.min(whole(bar(p)), Long.MAX_VALUE - base);
    }

    public static int levelAt(long points) {
        if (points <= 0) {
            return 0;
        }
        // Even the first level costs seven points. Both bounds fit in an int.
        int lo = 0;
        int hi = (int) Math.min(points / 7 + 1, MAX_LEVEL + 1L);
        while (hi - lo > 1) {
            int mid = lo + (hi - lo) / 2;
            if (atLevel(mid) <= points) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        return lo;
    }

    /** The game stores a float progress bar and uses an int for the points per level. */
    private static float progress(long left, int level, double part) {
        long next = toNext(level);
        if (next > Integer.MAX_VALUE) {
            return -1;
        }
        long wanted = left - atLevel(level);
        float value = (float) ((wanted + part) / next);
        // At very high levels the nearest float may fall across a whole point boundary.
        long actual = whole((double) value * next);
        if (actual < wanted) {
            value = Math.nextUp(value);
        } else if (actual > wanted) {
            value = Math.nextDown(value);
        }
        return value < 1 && whole((double) value * next) == wanted ? value : -1;
    }

    static boolean canPayExactly(long have, long amount) {
        if (amount < 0 || amount > have || have == Long.MAX_VALUE) {
            return false;
        }
        long left = have - amount;
        // Through vanilla's int total XP range, even the longest bar has fewer than 200,000 points.
        return left <= Integer.MAX_VALUE || progress(left, levelAt(left), 0) >= 0;
    }

    /** Refuse before charging if the remaining balance would overflow or lose whole points to rounding. */
    public static boolean take(ServerPlayer p, long amount) {
        long have = points(p);
        if (amount < 0 || have < amount || have == Long.MAX_VALUE) {
            return false;
        }
        double bar = bar(p);
        double part = bar - whole(bar);
        long left = have - amount;
        int level = levelAt(left);
        float remaining = progress(left, level, part > SLACK ? part : 0);
        if (remaining < 0) {
            return false;
        }
        p.setExperienceLevels(level);
        // Use the game's setters to trigger synchronization, then preserve the fractional point.
        p.setExperiencePoints((int) (left - atLevel(level)));
        p.experienceProgress = remaining;
        return true;
    }
}
