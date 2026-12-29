package com.cyberday1.starforge.common;

import org.jetbrains.annotations.Nullable;

/** One choice of enchantment and target level. A redraw can lower the buyer's limit, but never raise it. */
public final class PaymentPreview {
    public enum Action { WAIT, REVIEW, BUY }

    private Pricing.Cost accepted;
    private @Nullable Pricing.Cost shown;
    private boolean affordable;

    public PaymentPreview(Rules.Quote price, int shared) {
        accepted = personal(price, shared);
    }

    private static Pricing.Cost personal(Rules.Quote price, int shared) {
        return price.free() ? new Pricing.Cost(0, 0) : new Pricing.Cost(price.points(), price.diamonds() - shared);
    }

    private static boolean exceeds(Pricing.Cost cost, Pricing.Cost limit) {
        return cost.points() > limit.points() || cost.diamonds() > limit.diamonds();
    }

    /** Return true when a change to the review prompt needs immediate narration. */
    public boolean show(Rules.Quote price, int shared) {
        Pricing.Cost next = personal(price, shared);
        boolean higher = exceeds(next, accepted);
        boolean announce = (higher || needsReview()) && !next.equals(shown);
        if (!higher) {
            accepted = next;
        }
        shown = next;
        affordable = price.affordable();
        return announce;
    }

    public boolean needsReview() {
        return shown != null && !shown.equals(accepted);
    }

    /** A press can accept the displayed increase or buy, never both. Wait for a draw after acceptance. */
    public Action confirm(Rules.Quote price, int shared) {
        if (shown == null || !affordable || !price.affordable() || exceeds(personal(price, shared), shown)) {
            return Action.WAIT;
        }
        if (needsReview()) {
            accepted = shown;
            shown = null;
            return Action.REVIEW;
        }
        return Action.BUY;
    }
}
