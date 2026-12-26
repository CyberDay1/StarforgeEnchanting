package com.cyberday1.starforge.client;

/** Light over the fixed pixel art. One clock keeps the same rhythm through resizes and item changes. */
final class MenuStars {
    private static final long PERIOD_NS = 6_400_000_000L;
    private static final int PEARL = 0xFFFCE7;
    private static final int MINT = 0xA8F5E8;
    private final long start = System.nanoTime();
    private double angle;
    private double strength;

    void beginFrame(double screenEffects) {
        strength = screenEffects;
        angle = (System.nanoTime() - start) % PERIOD_NS * (2 * Math.PI / PERIOD_NS);
    }

    /** Stagger the highlights so only one star in a group shines at a time. */
    void shine(Gfx g, int x, int y, int radius, double offset) {
        double wave = (1 + Math.cos(angle + offset)) * 0.5;
        int alpha = (int) (strength * 154 * wave * wave * wave);
        if (alpha == 0) {
            return;
        }
        int ray = alpha << 24 | PEARL;
        int glow = (alpha / 3) << 24 | MINT;
        g.fill(x - radius, y, radius * 2 + 1, 1, ray);
        g.fill(x, y - radius, 1, radius * 2 + 1, ray);
        g.fill(x - radius / 2, y - 1, radius | 1, 3, glow);
        g.fill(x - 1, y - radius / 2, 3, radius | 1, glow);
    }

    /** Follow the tilted ring printed around the empty slot's star. */
    void orbit(Gfx g, int cx, int cy) {
        if (strength == 0) {
            return;
        }
        for (int i = 3; i >= 0; i--) {
            double a = angle - 0.055 * i;
            int x = (int) Math.round(40 * Math.cos(a));
            int y = (int) Math.round(7 * Math.sin(a) - 0.16 * x);
            int alpha = (int) (strength * (230 - 56 * i));
            if (i == 0) {
                int halo = (alpha / 3) << 24 | MINT;
                g.fill(cx + x - 1, cy + y, 3, 1, halo);
                g.fill(cx + x, cy + y - 1, 1, 3, halo);
            }
            g.fill(cx + x, cy + y, 1, 1, alpha << 24 | MINT);
        }
    }
}
