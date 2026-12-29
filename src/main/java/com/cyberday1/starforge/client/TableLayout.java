package com.cyberday1.starforge.client;

import com.cyberday1.starforge.common.Pricing;
import com.cyberday1.starforge.common.Rules;
import com.cyberday1.starforge.common.TableMenu;
import com.cyberday1.starforge.common.TableSelection;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import org.jetbrains.annotations.Nullable;

/** Panel artwork and the geometry shared by drawing and input. Coordinates are relative to the panel. */
final class TableLayout {
    static final int GW = 288;
    static final int GH = 226;
    private static final int HEAD_X = 33;
    private static final int HEADER_STARS_END = 207;
    private static final int PAYMENT_RIGHT = TableMenu.DIAMOND_X - 9;

    static final int LIST_X = 8;
    static final int SEARCH_Y = 43;
    static final int LIST_W = 134;
    static final int ROW = 12;
    static final int ROWS = 6;
    static final int LIST_Y = SEARCH_Y + ROW;
    static final int BAR_X = LIST_X + LIST_W + 1;
    static final int BAR_W = 6;
    static final int THUMB_H = 15;
    static final int SEARCH_W = BAR_X + BAR_W - LIST_X;
    static final int CLEAR_X = LIST_X + SEARCH_W - 12;
    private static final int EMPTY_HINT_Y = SEARCH_Y + 51;
    private static final int EMPTY_HINT_W = LIST_W - 20;
    private static final int EMPTY_HINT_ROWS = 3;

    static final int SIDE_X = 156;
    static final int SIDE_Y = 43;
    static final int SIDE_W = 124;
    static final int LEVEL_Y = 54;
    static final int LEVEL_W = 24;
    static final int LEVEL_H = 14;
    static final int LEVEL_STEP = LEVEL_W + 1;
    static final int LEVELS = 5;
    private static final int PRICE_Y = 71;
    private static final int PRICE_STEP = 10;
    private static final int NOTE_Y = 92;
    private static final int NOTE_STEP = 9;
    static final int BUY_Y = 111;
    static final int BUY_H = 16;

    static final int TEXT = 0xFFF4ECFF;
    static final int RED = 0xFFFF929F;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int DIM = 0xFFC8B6DF;
    private static final int OFF_TEXT = 0xFFB4A7C6;
    private static final int MINT = 0xFFA8F5E8;
    private static final int POOR = 0xFFFFB6AF;
    private static final int LIST_BG = 0xFF191326;
    private static final int LIST_ALT = 0xFF211931;
    private static final int LIST_DIM = 0xFFACA0C3;

    private final TableMenu menu;
    private final TableSelection selection;
    private final MenuStars stars = new MenuStars();
    private int paymentLabelX = HEADER_STARS_END;

    TableLayout(TableMenu menu, TableSelection selection) {
        this.menu = menu;
        this.selection = selection;
    }

    int maxTop() {
        return Math.max(0, selection.offers().size() - ROWS);
    }

    int thumbY(int top) {
        return LIST_Y + Math.round((float) (ROW * ROWS - THUMB_H) * top / maxTop());
    }

    static boolean in(double x, double y, int bx, int by, int w, int h) {
        return x >= bx && x < bx + w && y >= by && y < by + h;
    }

    /** Index into the offers under a panel position, or -1. */
    int rowAt(double x, double y, int top) {
        if (!in(x, y, LIST_X, LIST_Y, LIST_W, ROW * ROWS)) {
            return -1;
        }
        int i = top + (int) (y - LIST_Y) / ROW;
        return i < selection.offers().size() ? i : -1;
    }

    /** The level button under a panel position, or 0. */
    static int levelAt(double x, double y, int limit) {
        if (limit > LEVELS || !in(x, y, SIDE_X, LEVEL_Y, limit * LEVEL_STEP, LEVEL_H)) {
            return 0;
        }
        int d = (int) x - SIDE_X;
        return d % LEVEL_STEP < LEVEL_W ? d / LEVEL_STEP + 1 : 0;
    }

    /** -1 or 1 on the stepper's arrows, else 0. */
    static int stepAt(double x, double y, int limit) {
        if (limit <= LEVELS) {
            return 0;
        }
        if (in(x, y, SIDE_X, LEVEL_Y, LEVEL_W, LEVEL_H)) {
            return -1;
        }
        return in(x, y, SIDE_X + LEVEL_STEP * (LEVELS - 1), LEVEL_Y, LEVEL_W, LEVEL_H) ? 1 : 0;
    }

    void drawFrame(Gfx g, int ox, int oy, String title, String inventory, double screenEffects) {
        g.sheet(ox, oy, 0, 0, GW, GH);
        stars.beginFrame(screenEffects);
        stars.shine(g, ox + 33, oy + 173, 13, 0);
        stars.shine(g, ox + GW - 34, oy + 173, 13, Math.PI);
        g.centered(g.clip(title, 126), ox + GW / 2, oy + 6, WHITE, true);
        g.fit(inventory, ox + (GW - Math.min(60, g.font().width(inventory))) / 2, oy + TableMenu.INVENTORY_Y - 11, 60, TEXT);
    }

    void drawEmpty(Gfx g, int ox, int oy) {
        g.sheet(ox + TableMenu.INPUT_X, oy + TableMenu.INPUT_Y, 0, 228, 16, 16);
        drawHeader(g, ox, oy, tr("empty"), tr("empty_hint"));
        int center = ox + LIST_X + LIST_W / 2;
        g.sheet(center - 47, oy + SEARCH_Y + 10, GW, 48, 95, 35);
        stars.shine(g, center, oy + SEARCH_Y + 27, 16, 1.5);
        stars.orbit(g, center, oy + SEARCH_Y + 27);
        var hint = Component.translatable("starforge_enchanting.empty_list");
        g.wrapped(g.font().split(hint, EMPTY_HINT_W), center, oy + EMPTY_HINT_Y, EMPTY_HINT_ROWS, DIM, true);
        Pricing rates = menu.pricing();
        if (!menu.access().enchanting()) {
            g.wrapped(Component.translatable("starforge_enchanting.enchanting_locked"), ox + SIDE_X + 8, oy + SIDE_Y + 29,
                SIDE_W - 16, BUY_Y + BUY_H - SIDE_Y - 29, DIM);
            return;
        }
        int x = ox + SIDE_X + 12;
        int y = oy + SIDE_Y + (rates.extraLevels() == 0 ? 22 : 14);
        g.fit(tr(rates.extraLevels() == 0 ? "each_level" : "base_price"), x, y, SIDE_W - 16, MINT);
        g.sheet(x, y + 15, 16, 228, 8, 8);
        g.fit(tr("xp_points", rates.xpPerLevel()), x + 12, y + 15, SIDE_W - 28, TEXT);
        drawDiamond(g, x, y + 28);
        g.fit(formatDiamonds(rates.diamondsPerLevel()), x + 12, y + 28, SIDE_W - 28, TEXT);
        if (rates.extraLevels() > 0) {
            String detail = menu.access().overenchanting() ? tr("extra_price", rates.extraLevels(), multiplier()) : tr("extra_locked");
            g.fit(detail, x, y + 44, SIDE_W - 16, DIM);
        }
    }

    private String multiplier() {
        return BigDecimal.valueOf(menu.pricing().extraLevelMultiplier()).stripTrailingZeros().toPlainString();
    }

    private void drawHeader(Gfx g, int ox, int oy, String name, String detail) {
        String shared = tr("shared");
        String supply = tr("supply");
        int labelWidth = Math.max(g.font().width(shared), g.font().width(supply));
        // Give long translations the stars' space before fitting text into the right column.
        paymentLabelX = Math.clamp(PAYMENT_RIGHT - labelWidth, SIDE_X, HEADER_STARS_END);
        int width = paymentLabelX - HEAD_X - 6;
        g.text(g.clip(name, width), ox + HEAD_X, oy + TableMenu.INPUT_Y - 1, TEXT);
        g.text(g.clip(detail, width), ox + HEAD_X, oy + TableMenu.INPUT_Y + 9, DIM);
        // A long custom name takes precedence over the three decorative stars.
        if (paymentLabelX == HEADER_STARS_END && Math.max(g.font().width(name), g.font().width(detail)) <= width - 58) {
            g.sheet(ox + 150, oy + 19, GW + 38, 151, 52, 18);
            stars.shine(g, ox + 159, oy + 30, 6, 4.2);
            stars.shine(g, ox + 178, oy + 28, 9, 2.1);
            stars.shine(g, ox + 196, oy + 26, 6, 0);
        }
        // Repeat the input frame on the right so the diamond stack has a real slot at every GUI scale.
        int x = ox + TableMenu.DIAMOND_X;
        int y = oy + TableMenu.DIAMOND_Y;
        g.sheet(x - 4, y - 3, TableMenu.INPUT_X - 4, TableMenu.INPUT_Y - 3, 24, 23);
        if (menu.diamonds().isEmpty()) {
            drawDiamond(g, x + 4, y + 4);
        }
        drawPaymentLabel(g, ox, y - 1, shared, MINT);
        drawPaymentLabel(g, ox, y + 9, supply, TEXT);
    }

    private void drawPaymentLabel(Gfx g, int ox, int y, String label, int color) {
        int width = PAYMENT_RIGHT - paymentLabelX;
        g.fit(label, ox + PAYMENT_RIGHT - Math.min(width, g.font().width(label)), y, width, color);
    }

    /** The price diamond has seven visible rows in its 8×8 cell. */
    private static void drawDiamond(Gfx g, int x, int y) {
        g.sheet(x, y, 24, 228, 8, 7);
    }

    void drawItemHeader(Gfx g, int ox, int oy) {
        int count = selection.offers().size();
        String detail = selection.query().isBlank() ? (count == 1 ? tr("one_fits") : tr("fit", count))
            : tr("matches", count, selection.totalOffers());
        drawHeader(g, ox, oy, selection.shown().getHoverName().getString(), detail);
    }

    void drawSearch(Gfx g, int ox, int oy, int mx, int my, EditBox search) {
        int x = ox + LIST_X;
        int y = oy + SEARCH_Y;
        boolean focus = search.isFocused();
        int accent = focus ? MINT : in(mx, my, LIST_X, SEARCH_Y, SEARCH_W, ROW) ? WHITE : DIM;
        g.fill(x, y, SEARCH_W, ROW, focus ? 0xFF2D2344 : 0xFF241B36);
        g.fill(x, y + ROW - 1, SEARCH_W, 1, focus ? MINT : 0xFF806598);
        // Pixel magnifier, inset from the native text cursor.
        g.fill(x + 4, y + 2, 3, 1, accent);
        g.fill(x + 3, y + 3, 1, 3, accent);
        g.fill(x + 7, y + 3, 1, 3, accent);
        g.fill(x + 4, y + 6, 3, 1, accent);
        g.fill(x + 7, y + 6, 2, 2, accent);
        g.fill(x + 9, y + 8, 1, 1, accent);
        if (search.getValue().isEmpty()) {
            if (!focus) {
                g.text(g.clip(tr("search"), search.getWidth()), x + 13, y + 2, DIM);
            }
        } else {
            boolean over = in(mx, my, CLEAR_X, SEARCH_Y, 12, ROW);
            if (over) {
                g.fill(ox + CLEAR_X, y, 12, ROW - 1, 0xFF5B3A86);
            }
            for (int i = 0; i < 5; i++) {
                g.fill(ox + CLEAR_X + 3 + i, y + 3 + i, 1, 1, over ? WHITE : DIM);
                g.fill(ox + CLEAR_X + 7 - i, y + 3 + i, 1, 1, over ? WHITE : DIM);
            }
        }
    }

    void drawList(Gfx g, int ox, int oy, int top, int mx, int my) {
        int hovered = rowAt(mx, my, top);
        ItemStack shown = selection.shown();
        List<Holder<Enchantment>> offers = selection.offers();
        if (offers.isEmpty()) {
            String key = selection.totalOffers() == 0 ? "no_offers" : "no_matches";
            g.centered(g.clip(tr(key), LIST_W), ox + LIST_X + LIST_W / 2, oy + LIST_Y + 32, DIM, false);
        }
        for (int i = top; i < Math.min(top + ROWS, offers.size()); i++) {
            Holder<Enchantment> ench = offers.get(i);
            int x = ox + LIST_X;
            int y = oy + LIST_Y + (i - top) * ROW;
            int limit = menu.maxLevel(ench);
            boolean conflict = limit > 0 && Rules.conflict(shown, ench) != null;
            int current = Rules.levelOn(shown, ench);
            boolean max = current >= limit;
            boolean open = !conflict && !max;
            boolean selected = ench.equals(selection.picked());
            int muted = selected ? TEXT : hovered == i ? DIM : LIST_DIM;
            if (selected || hovered == i) {
                g.sheet(x, y, GW, selected ? 112 : 124, LIST_W, ROW);
            } else {
                g.fill(x, y, LIST_W, ROW, i % 2 == 1 ? LIST_ALT : LIST_BG);
            }
            int right = x + LIST_W - 3;
            if (conflict) {
                right -= 7;
                g.sheet(right, y + 2, 32, 228, 8, 8);
            } else {
                String s = limit == 0 ? tr("locked") : max ? tr("max") : current > 0 ? Rules.numeral(current).getString() : "";
                s = g.clip(s, LIST_W / 2);
                g.textRight(s, right, y + 2, open ? MINT : muted);
                right -= g.font().width(s);
            }
            String source = selection.sourceLabel(ench);
            if (!source.isEmpty()) {
                // Reserve the level or lock first. Keep distinguishing letters and numbers intact.
                int width = Math.min(g.font().width(source), (right - x - 6) / 2);
                right -= width + 4;
                g.fit(source, right, y + 2, width, selected ? TEXT : DIM);
            }
            g.text(g.clip(Rules.name(ench).getString(), right - x - 6), x + 3, y + 2, open ? WHITE : muted);
        }
        if (maxTop() > 0) {
            g.sheet(ox + BAR_X, oy + thumbY(top), GW, 136, BAR_W, THUMB_H);
        }
    }

    void drawPrompt(Gfx g, int x, int oy, TableMenu.Rejection notice) {
        int center = x + SIDE_W / 2;
        if (notice == TableMenu.Rejection.NONE) {
            promptStars(g, center, oy + SIDE_Y + 19);
            String hint = selection.totalOffers() == 0 ? "no_offers_hint" : selection.offers().isEmpty() ? "search_hint" : "choose";
            var lines = g.font().split(Component.translatable("starforge_enchanting." + hint), SIDE_W);
            g.wrapped(lines, center, oy + SIDE_Y + 48, 3, DIM, true);
            return;
        }
        var hint = g.font().split(Component.translatable("starforge_enchanting." + notice.key + "_hint"), SIDE_W);
        int y = oy + SIDE_Y;
        if (hint.size() <= 3) {
            promptStars(g, center, y);
            y += 26;
        }
        String heading = tr(notice.key);
        String result = tr("nothing_spent");
        g.fit(heading, x + Math.max(0, SIDE_W - g.font().width(heading)) / 2, y, SIDE_W, RED);
        g.fit(result, x + Math.max(0, SIDE_W - g.font().width(result)) / 2, y + 12, SIDE_W, MINT);
        y += 27;
        for (FormattedCharSequence line : hint) {
            if (y + 9 > oy + BUY_Y + BUY_H) {
                break;
            }
            g.text(line, center - g.font().width(line) / 2, y, TEXT);
            y += 10;
        }
    }

    private void promptStars(Gfx g, int center, int y) {
        g.sheet(center - 32, y, GW, 84, 65, 23);
        stars.shine(g, center, y + 11, 10, 1.5);
    }

    void drawEnchantmentName(Gfx g, int x, int oy, int level, boolean allowed) {
        Holder<Enchantment> picked = selection.picked();
        boolean premium = level > Pricing.normalMax(picked);
        String note = "";
        if (allowed && premium) {
            note = tr("multiplier", multiplier());
        } else if (allowed && !menu.access().overenchanting() && menu.configuredMax(picked) > menu.maxLevel(picked)) {
            note = tr("extra_lock_badge");
        }
        int width = SIDE_W;
        if (!note.isEmpty()) {
            int badge = Math.min(70, g.font().width(note));
            g.fit(note, x + SIDE_W - badge, oy + SIDE_Y, badge, 0xFFFFD68F);
            width -= badge + 4;
        }
        g.text(g.clip(Rules.name(picked).getString(), width), x, oy + SIDE_Y, MINT);
    }

    static void drawLevel(Gfx g, String s, int x, int y, int w, boolean open, boolean chosen, boolean affordable, boolean hover) {
        if (!open) {
            g.button(x, y, w, LEVEL_H, 0xFF332B43, 0xFF4C405F, 0xFF282036);
        } else if (chosen) {
            g.button(x, y, w, LEVEL_H, 0xFF5B3A86, MINT, 0xFF4FDCCB);
        } else if (hover) {
            g.button(x, y, w, LEVEL_H, 0xFF573C7C, 0xFFBD93E6, 0xFF8764AB);
        } else {
            g.button(x, y, w, LEVEL_H, 0xFF433258, 0xFF806598, 0xFF2E2040);
        }
        g.centered(s, x + (w + 1) / 2, y + 3, open ? affordable ? WHITE : POOR : OFF_TEXT, open);
    }

    private @Nullable String warningKey(int level) {
        Holder<Enchantment> picked = selection.picked();
        if (picked == null) {
            return null;
        }
        if (level > Byte.MAX_VALUE && picked.is(Enchantments.PIERCING)) {
            return "piercing_limit";
        }
        // Vanilla subtracts 100 ticks per level from a wait of at most 600 ticks.
        if (level > 5 && picked.is(Enchantments.LURE)) {
            return "lure_limit";
        }
        if (level <= Pricing.normalMax(picked)) {
            return null;
        }
        return Rules.isBook(selection.shown()) ? "book_limit" : "effect_limit";
    }

    @Nullable Component warning(int level) {
        String key = warningKey(level);
        return key == null ? null : Component.translatable("starforge_enchanting." + key);
    }

    void drawPrice(Gfx g, int x, int oy, Rules.Quote q, int shared, int playerLevel, int level, boolean review) {
        int y = oy + PRICE_Y;
        if (q.free()) {
            g.fit(tr("free"), x, y, SIDE_W, TEXT);
            drawNotes(g, x, oy + NOTE_Y, q, shared, playerLevel, level, review);
            return;
        }
        g.sheet(x, y, 16, 228, 8, 8);
        drawPriceLine(g, x, y, tr("xp", q.points()), q.points(), q.havePoints());
        y += PRICE_STEP;
        drawDiamond(g, x, y);
        drawPriceLine(g, x, y, formatDiamonds(q.diamonds()), q.diamonds(), q.haveDiamonds());
        if (q.affordable()) {
            drawNotes(g, x, oy + NOTE_Y, q, shared, playerLevel, level, review);
            return;
        }
        y = oy + NOTE_Y;
        List<Component> shortage = q.shortage();
        for (Component line : shortage) {
            g.fit(line.getString(), x, y, SIDE_W, RED);
            y += NOTE_STEP;
        }
        if (shortage.size() == 1 && (shared > 0 || review)) {
            g.fit(tr("payment", shared, q.diamonds() - shared), x, y, SIDE_W, MINT);
        }
    }

    /** The split always has a reserved line when the table contributes to a purchase. */
    private void drawNotes(Gfx g, int x, int y, Rules.Quote q, int shared, int playerLevel, int level, boolean review) {
        Component warning = warning(level);
        if (warning != null) {
            g.fit(warning.getString(), x, y, SIDE_W, 0xFFFFD68F);
        } else if (review) {
            g.fit(tr("payment_changed"), x, y, SIDE_W, 0xFFFFD68F);
        }
        if (q.free()) {
            return;
        }
        if (shared > 0 || review) {
            g.fit(tr("payment", shared, q.diamonds() - shared), x, y + NOTE_STEP, SIDE_W, MINT);
            if (warning != null || review) {
                return;
            }
        }
        int after = q.levelAfter();
        String preview = tr("level_after", playerLevel, after);
        if (shared == 0 && warning == null && g.font().width(preview) > SIDE_W) {
            g.fit(tr("level_now", playerLevel), x, y, SIDE_W, TEXT);
            g.fit(tr("level_then", after), x, y + NOTE_STEP, SIDE_W, TEXT);
        } else {
            g.fit(preview, x, warning == null ? y : y + NOTE_STEP, SIDE_W, TEXT);
        }
    }

    /** Drop labels before compressing digits. The row's icon always identifies the currency. */
    private void drawPriceLine(Gfx g, int x, int y, String price, long cost, long have) {
        int available = SIDE_W - 11 - 6; // icon and a gap between the columns
        String balance = tr("have", have);
        if (g.font().width(price) + g.font().width(balance) > available) {
            balance = String.valueOf(have);
        }
        if (g.font().width(price) + g.font().width(balance) > available) {
            price = String.valueOf(cost);
        }
        int priceWidth = Math.min(g.font().width(price), available - 12);
        int balanceWidth = Math.min(g.font().width(balance), available - priceWidth);
        g.fit(price, x + 11, y, priceWidth, have >= cost ? TEXT : RED);
        g.fit(balance, x + SIDE_W - balanceWidth, y, balanceWidth, DIM);
    }

    void drawBuy(Gfx g, int x, int y, boolean hover, boolean ok, boolean review) {
        g.sheet(x, y, GW, !ok ? 32 : hover ? 16 : 0, SIDE_W, BUY_H);
        if (ok) {
            stars.shine(g, x + 16, y + 7, 4, 1.5);
            stars.shine(g, x + SIDE_W - 17, y + 7, 4, 4.5);
        }
        g.centered(g.clip(tr(review ? "review_cost" : "enchant"), SIDE_W - 44), x + SIDE_W / 2, y + 4, ok ? WHITE : OFF_TEXT, ok);
    }

    /** Leave vanilla tooltips alone when the payment slot is occupied. */
    List<Component> tooltip(Font font, int x, int y, int top, boolean searchVisible, int level) {
        if (selection.shown().isEmpty() && in(x, y, LIST_X + (LIST_W - EMPTY_HINT_W) / 2, EMPTY_HINT_Y,
                EMPTY_HINT_W, EMPTY_HINT_ROWS * 10)) {
            Component hint = Component.translatable("starforge_enchanting.empty_list");
            if (font.split(hint, EMPTY_HINT_W).size() > EMPTY_HINT_ROWS) {
                return tooltipLines(font, hint);
            }
        }
        Holder<Enchantment> picked = selection.picked();
        if (picked != null && in(x, y, SIDE_X, SIDE_Y, SIDE_W, LEVEL_Y - SIDE_Y)) {
            List<Component> lines = enchantmentInfo(font, picked);
            if (menu.configuredMax(picked) > Pricing.normalMax(picked) && menu.ruledOut(selection.shown(), picked) == null) {
                addTooltip(lines, font, extraLevelHint(picked));
            }
            return lines;
        }
        if (picked != null && in(x, y, SIDE_X, LEVEL_Y, SIDE_W, BUY_Y - LEVEL_Y)
                && menu.ruledOut(selection.shown(), picked) != null) {
            return enchantmentInfo(font, picked);
        }
        if (picked != null && in(x, y, SIDE_X, NOTE_Y, SIDE_W, NOTE_STEP * 2)) {
            String warning = warningKey(level);
            int current = Rules.levelOn(selection.shown(), picked);
            if (level > current) {
                Rules.Quote price = menu.quote(picked, current, level);
                if (!price.affordable() && price.shortage().size() == 2) {
                    int shared = menu.fromTable(price);
                    return tooltipLines(font, Component.translatable("starforge_enchanting.payment", shared, price.diamonds() - shared));
                }
                if (warning != null && price.affordable() && y < NOTE_Y + NOTE_STEP) {
                    return tooltipLines(font, Component.translatable("starforge_enchanting." + warning + "_hint").withStyle(ChatFormatting.GOLD));
                }
            }
        }
        if (searchVisible && in(x, y, LIST_X, SEARCH_Y, 12, ROW)) {
            return tooltipLines(font, Component.translatable("starforge_enchanting.search_hint"),
                Component.translatable("starforge_enchanting.shortcuts").withStyle(ChatFormatting.GRAY));
        }
        int right = menu.diamonds().isEmpty() ? TableMenu.DIAMOND_X + 16 : TableMenu.DIAMOND_X - 4;
        if (in(x, y, paymentLabelX, TableMenu.DIAMOND_Y - 1, right - paymentLabelX, 18)) {
            return tooltipLines(font, Component.translatable("starforge_enchanting.storage").withStyle(ChatFormatting.AQUA),
                Component.translatable("starforge_enchanting.access"),
                Component.translatable("starforge_enchanting.priority"));
        }
        int i = rowAt(x, y, top);
        if (i < 0) {
            return List.of();
        }
        return enchantmentInfo(font, selection.offers().get(i));
    }

    private List<Component> enchantmentInfo(Font font, Holder<Enchantment> ench) {
        List<Component> lines = tooltipLines(font, Rules.name(ench), Component.literal(Rules.id(ench)).withStyle(ChatFormatting.GRAY));
        Component reason = menu.ruledOut(selection.shown(), ench);
        if (reason != null) {
            addTooltip(lines, font, reason.copy().withStyle(ChatFormatting.RED));
        }
        return lines;
    }

    private static List<Component> tooltipLines(Font font, Component... entries) {
        List<Component> lines = new ArrayList<>();
        for (Component entry : entries) {
            addTooltip(lines, font, entry);
        }
        return lines;
    }

    private static void addTooltip(List<Component> lines, Font font, Component text) {
        if (font.width(text) <= 200 && !text.getString().contains("\n")) {
            lines.add(text);
            return;
        }
        for (var part : font.getSplitter().splitLines(text, 200, Style.EMPTY)) {
            var line = Component.empty();
            //? if >=26.4 {
            /*part.visitWithoutResult((style, value) -> {
            *///?} else {
            part.visit((style, value) -> {
            //?}
                line.append(Component.literal(value).withStyle(style));
                return java.util.Optional.empty();
            }, Style.EMPTY);
            lines.add(line);
        }
    }

    private Component extraLevelHint(Holder<Enchantment> picked) {
        if (!menu.access().overenchanting()) {
            return Component.translatable("starforge_enchanting.extra_locked").withStyle(ChatFormatting.RED);
        }
        int normal = Pricing.normalMax(picked);
        Pricing.Cost extra = menu.pricing().cost(normal, normal, normal + 1);
        return Component.translatable("starforge_enchanting.extra_cost", Rules.numeral(normal), extra.points(), formatDiamonds(extra.diamonds()))
            .withStyle(ChatFormatting.GOLD);
    }

    private static String tr(String key, Object... args) {
        return Component.translatable("starforge_enchanting." + key, args).getString();
    }

    static String formatDiamonds(int n) {
        return tr(n == 1 ? "diamond" : "diamonds", n);
    }
}
