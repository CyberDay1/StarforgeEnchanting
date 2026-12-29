package com.cyberday1.starforge.test;

import static com.cyberday1.starforge.common.PaymentPreview.Action.BUY;
import static com.cyberday1.starforge.common.PaymentPreview.Action.REVIEW;
import static com.cyberday1.starforge.common.PaymentPreview.Action.WAIT;
import static com.cyberday1.starforge.test.GameTestSupport.eq;

import com.cyberday1.starforge.common.PaymentPreview;
import com.cyberday1.starforge.common.Rules;
import net.minecraft.gametest.framework.GameTestHelper;

final class PaymentPreviewTests {
    private PaymentPreviewTests() {}

    static void paymentPreview(GameTestHelper h) {
        var price = new Rules.Quote(320, 2, 480, 5, false);
        var preview = new PaymentPreview(price, 2);
        eq(h, preview.confirm(price, 2), WAIT, "no price on screen yet");
        h.assertTrue(!preview.show(price, 2), "announced an unchanged split");
        eq(h, preview.confirm(price, 2), BUY, "same personal charge");
        eq(h, preview.confirm(price, 1), WAIT, "withdrawal before redraw");
        h.assertTrue(preview.show(price, 1) && preview.needsReview(), "withdrawal after redraw");
        h.assertTrue(!preview.show(price, 1) && preview.needsReview(), "redraw repeated or cleared review");
        eq(h, preview.confirm(price, 0), WAIT, "second withdrawal before review");
        h.assertTrue(preview.show(price, 0), "missed second withdrawal");
        eq(h, preview.confirm(price, 0), REVIEW, "a single press bought the upgrade");
        eq(h, preview.confirm(price, 0), WAIT, "repeat press before Enchant was drawn");
        preview.show(price, 0);
        eq(h, preview.confirm(price, 0), BUY, "reviewed personal charge");

        eq(h, preview.confirm(price, 2), BUY, "deposit before redraw");
        preview.show(price, 2);
        eq(h, preview.confirm(price, 2), BUY, "deposit after redraw");
        var shortfall = new Rules.Quote(320, 2, 480, 1, false);
        preview.show(shortfall, 0);
        eq(h, preview.confirm(price, 0), WAIT, "disabled button accepted a price");
        preview.show(price, 0);
        h.assertTrue(preview.needsReview(), "shortfall forgot the better split");
        preview.show(price, 2);
        eq(h, preview.confirm(price, 2), BUY, "restored deposit still required review");

        var free = new Rules.Quote(320, 2, 480, 5, true);
        preview.show(free, 0);
        eq(h, preview.confirm(price, 2), WAIT, "Creative became a paid XP purchase before redraw");
        preview.show(price, 2);
        eq(h, preview.confirm(price, 2), REVIEW, "Creative became a paid XP purchase after redraw");
        h.succeed();
    }
}
