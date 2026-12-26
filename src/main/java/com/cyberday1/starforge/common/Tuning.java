package com.cyberday1.starforge.common;

/** Every tunable number in one place. */
public final class Tuning {
    /** Per enchantment level added: XP points (160 is level 0 to 10) and diamonds. */
    public static final int XP_PER_LEVEL = 160;
    public static final int DIAMONDS_PER_LEVEL = 1;

    /** Stars above the table. Ticks per turn of the orbit, the bob and each star's own spin; the rest in blocks. */
    public static final int STARS = 3;
    public static final int STAR_ORBIT = 320;
    public static final int STAR_BOB_PERIOD = 320;
    public static final int STAR_SPIN = 200;
    public static final double STAR_RADIUS = 0.3;
    /** Above the table top. */
    public static final double STAR_HEIGHT = 0.55;
    public static final double STAR_BOB = 0.05;
    public static final double STAR_SIZE = 0.32;
    /** Blocks from the camera at which stars show. */
    public static final int STAR_RANGE = 32;

    private Tuning() {}
}
