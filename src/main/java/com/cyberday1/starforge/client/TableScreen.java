package com.cyberday1.starforge.client;

import static com.cyberday1.starforge.client.TableLayout.*;

import com.mojang.blaze3d.platform.InputConstants;
import com.cyberday1.starforge.common.BuyPayload;
import com.cyberday1.starforge.common.PaymentPreview;
import com.cyberday1.starforge.common.Pricing;
import com.cyberday1.starforge.common.Rules;
import com.cyberday1.starforge.common.TableAccess;
import com.cyberday1.starforge.common.TableMenu;
import com.cyberday1.starforge.common.TableSelection;
import java.util.List;
import net.minecraft.client.gui.components.EditBox;
//? if >=26.4 {
/*import net.minecraft.client.gui.components.events.GuiEventListener;
*///?}
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.jetbrains.annotations.Nullable;
//? if >=26 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}
//? if >=1.21.9 {
/*import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
*///?}

/** Item slot, list of enchantments, then level, price and the Enchant button. Only asks; the server decides. */
public final class TableScreen extends AbstractContainerScreen<TableMenu> {
    private final Player player;
    private final TableSelection selection = new TableSelection();
    private final TableLayout layout;
    private EditBox search;
    private @Nullable PaymentPreview preview;
    private @Nullable BuyPayload.Payment displayedPayment;
    /** Only show a refusal that arrived after the current selection was submitted. */
    private @Nullable Integer rejectionAtClick;
    private int narratedStamp;
    private int level;
    private int top;
    private boolean dragging;
    private double grabOffset;
    private boolean confirmHeld;
    /** The press was ours, so the release is too. */
    private boolean pressed;

    public TableScreen(TableMenu menu, Inventory inventory, Component title) {
        //? if >=26 {
        /*super(menu, inventory, title, GW, GH);
        *///?} else {
        super(menu, inventory, title);
        imageWidth = GW;
        imageHeight = GH;
        //?}
        player = inventory.player;
        layout = new TableLayout(menu, selection);
    }

    // ---------------------------------------------------------------- state

    @Override
    protected void init() {
        super.init();
        search = addRenderableWidget(new EditBox(font, leftPos + LIST_X + 13, topPos + SEARCH_Y + 2,
            SEARCH_W - 30, ROW - 3, Component.translatable("starforge_enchanting.search")));
        search.setBordered(false);
        search.setTextShadow(false);
        search.setTextColor(TEXT);
        search.setMaxLength(TableAccess.MAX_ID_LENGTH);
        search.setValue(selection.query());
        search.setVisible(!selection.shown().isEmpty());
        search.setResponder(this::filter);
    }

    //? if >=26.4 {
    /*@Override
    public void setFocused(@Nullable GuiEventListener focused) {
        super.setFocused(focused);
        // Vanilla arrow navigation can highlight an EditBox without enabling typing.
        if (focused != null && focused == search) {
            search.setCanChangeValue(true);
        }
    }
    *///?}

    private void filter(String query) {
        // Older edit boxes also notify on cursor movement.
        if (query.equals(selection.query())) {
            return;
        }
        selection.search(query);
        displayedPayment = null;
        rejectionAtClick = null;
        top = 0;
        dragging = false;
        if (selection.picked() == null) {
            preview = null;
            level = 0;
        } else {
            top = Math.max(0, selection.offers().indexOf(selection.picked()) - ROWS + 1);
        }
    }

    /** Preserve the scroll position while upgrading, but never arm another purchase. */
    private void refresh() {
        ItemStack before = selection.shown();
        ItemStack now = menu.item();
        if (!selection.refresh(player.level(), now, menu.inputRevision(), menu.offersAvailable())) {
            return;
        }
        preview = null;
        displayedPayment = null;
        rejectionAtClick = null;
        level = 0;
        dragging = false;
        boolean sameList = TableSelection.sameList(before, now);
        top = sameList ? Math.min(top, layout.maxTop()) : 0;
        if (!sameList && search.isFocused()) {
            clearFocus();
        }
        search.setVisible(!now.isEmpty());
        if (!search.getValue().equals(selection.query())) {
            search.setValue(selection.query());
        }
        triggerImmediateNarration(true);
    }

    private int currentLevel() {
        return Rules.levelOn(selection.shown(), selection.picked());
    }

    private int selectedMaxLevel() {
        return menu.maxLevel(selection.picked());
    }

    private Rules.Quote quote(int to) {
        return menu.quote(selection.picked(), currentLevel(), to);
    }

    /** Never suggest a premium when a normal upgrade is still available. */
    private int suggested() {
        int limit = selectedMaxLevel();
        int next = Math.min(currentLevel() + 1, limit);
        for (int target = Math.min(limit, Pricing.normalMax(selection.picked())); target > next; target--) {
            if (quote(target).affordable()) {
                return target;
            }
        }
        return next;
    }

    private TableMenu.Rejection notice() {
        return rejectionAtClick != null && rejectionAtClick != menu.rejectionStamp()
            ? menu.rejection() : TableMenu.Rejection.NONE;
    }

    private boolean reviewing() {
        return preview != null && preview.needsReview();
    }

    // ---------------------------------------------------------------- narration

    @Override
    protected void updateNarrationState(NarrationElementOutput output) {
        super.updateNarrationState(output);
        if (getFocused() == null || search.isFocused() || reviewing()) {
            output.add(NarratedElementType.HINT, narration());
            if (selection.totalOffers() > 0 && !reviewing()) {
                output.add(NarratedElementType.USAGE, message("keyboard"));
            }
        }
    }

    private static MutableComponent message(String key, Object... args) {
        return Component.translatable("starforge_enchanting." + key, args);
    }

    private Component narration() {
        if (selection.shown().isEmpty()) {
            return message("empty");
        }
        if (selection.totalOffers() == 0) {
            return message("no_offers_hint");
        }
        TableMenu.Rejection reason = notice();
        if (reason != TableMenu.Rejection.NONE) {
            return message(reason.key).append(". ").append(message("nothing_spent")).append(" ").append(message(reason.key + "_hint"));
        }
        Holder<Enchantment> picked = selection.picked();
        int count = selection.offers().size();
        if (picked == null || editing() && !reviewing()) {
            Component matches = count == 0 ? message("no_matches") : message("matches", count, selection.totalOffers());
            return selection.shown().getHoverName().copy().append(". ").append(matches);
        }
        Component name = Rules.name(picked);
        if (!selection.sourceLabel(picked).isEmpty()) {
            name = name.copy().append(", ").append(Rules.id(picked));
        }
        MutableComponent text = message("narration_choice", name, selection.offers().indexOf(picked) + 1, count);
        Component blocked = menu.ruledOut(selection.shown(), picked);
        if (blocked != null) {
            return text.append(" ").append(blocked);
        }
        text.append(" ").append(message("narration_target", currentLevel(), level));
        Rules.Quote price = quote(level);
        int shared = menu.fromTable(price);
        if (reviewing()) {
            text.append(" ").append(message("payment_changed")).append(".");
        }
        text.append(" ").append(price.free() ? message("free")
            : message("narration_payment", price.points(), formatDiamonds(price.diamonds()),
                formatDiamonds(shared), formatDiamonds(price.diamonds() - shared)));
        Component warning = layout.warning(level);
        if (warning != null) {
            text.append(" ").append(warning);
        }
        if (price.affordable()) {
            text.append(" ").append(message(reviewing() ? "narration_review" : "narration_ready"));
        } else {
            for (Component line : price.shortage()) {
                text.append(" ").append(line);
            }
        }
        return text;
    }

    // ---------------------------------------------------------------- drawing

    /** {@code ox}, {@code oy}: the panel's corner. */
    private void draw(Gfx g, int ox, int oy, int mouseX, int mouseY) {
        refresh();
        displayedPayment = null;
        layout.drawFrame(g, ox, oy, title.getString(), playerInventoryTitle.getString(), minecraft.options.screenEffectScale().get());
        if (selection.shown().isEmpty()) {
            layout.drawEmpty(g, ox, oy);
        } else {
            drawItem(g, ox, oy, mouseX - ox, mouseY - oy);
        }
    }

    private void drawItem(Gfx g, int ox, int oy, int mx, int my) {
        ItemStack shown = selection.shown();
        Holder<Enchantment> picked = selection.picked();
        layout.drawItemHeader(g, ox, oy);
        layout.drawSearch(g, ox, oy, mx, my, search);
        layout.drawList(g, ox, oy, top, mx, my);

        int x = ox + SIDE_X;
        if (picked == null) {
            TableMenu.Rejection notice = notice();
            layout.drawPrompt(g, x, oy, notice);
            // The server can answer after the keyboard or mouse narration has already run.
            if (notice != TableMenu.Rejection.NONE && narratedStamp != menu.rejectionStamp()) {
                narratedStamp = menu.rejectionStamp();
                triggerImmediateNarration(false);
            }
            return;
        }
        Component ruledOut = menu.ruledOut(shown, picked);
        layout.drawEnchantmentName(g, x, oy, level, ruledOut == null);
        boolean enabled = false;
        if (ruledOut != null) {
            g.wrapped(ruledOut, x, oy + LEVEL_Y + 2, SIDE_W, BUY_Y - LEVEL_Y - 2, RED);
        } else {
            drawLevels(g, ox, oy, mx, my);
            Rules.Quote price = quote(level);
            int shared = menu.fromTable(price);
            if (preview.show(price, shared)) {
                triggerImmediateNarration(false);
            }
            layout.drawPrice(g, x, oy, price, shared, player.experienceLevel, level, reviewing());
            enabled = level > currentLevel() && price.affordable();
            if (enabled && !reviewing()) {
                displayedPayment = new BuyPayload.Payment(shared, price.free());
            }
        }
        layout.drawBuy(g, x, oy + BUY_Y, in(mx, my, SIDE_X, BUY_Y, SIDE_W, BUY_H), enabled, reviewing());
    }

    private void drawLevels(Gfx g, int ox, int oy, int mx, int my) {
        int x = ox + SIDE_X;
        int y = oy + LEVEL_Y;
        int limit = selectedMaxLevel();
        int current = currentLevel();
        if (limit > LEVELS) { // some mods go far past V: < VII >
            int step = stepAt(mx, my, limit);
            drawLevel(g, "<", x, y, LEVEL_W, level > current + 1, false, true, step < 0);
            drawLevel(g, Rules.numeral(level).getString(), x + LEVEL_STEP, y, LEVEL_STEP * (LEVELS - 2) - 1, true, true, quote(level).affordable(), false);
            drawLevel(g, ">", x + LEVEL_STEP * (LEVELS - 1), y, LEVEL_W, level < limit, false, true, step > 0);
            return;
        }
        int hovered = levelAt(mx, my, limit);
        for (int l = 1; l <= limit; l++) {
            boolean open = l > current;
            String label = Rules.numeral(l).getString() + (l > Pricing.normalMax(selection.picked()) ? "+" : "");
            drawLevel(g, label, x + (l - 1) * LEVEL_STEP, y, LEVEL_W, open, l == level, !open || quote(l).affordable(), hovered == l);
        }
    }

    private void drawHints(Gfx g, int mouseX, int mouseY) {
        if (dragging || !menu.getCarried().isEmpty()) {
            return;
        }
        List<Component> lines = layout.tooltip(g.font(), mouseX - leftPos, mouseY - topPos, top, search.isVisible(), level);
        if (!lines.isEmpty()) {
            g.tooltip(lines, mouseX, mouseY);
        }
    }

    //? if >=26.4 {
    /*@Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        draw(new Gfx(g, font), leftPos, topPos, g.mouseX(), g.mouseY());
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g) {
        // TableLayout draws the title and inventory labels as part of the frame.
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        drawHints(new Gfx(g, font), g.mouseX(), g.mouseY());
    }
    *///?} else if >=26 {
    /*@Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        super.extractBackground(g, mouseX, mouseY, partial);
        draw(new Gfx(g, font), leftPos, topPos, mouseX, mouseY);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        // TableLayout draws the title and inventory labels as part of the frame.
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        super.extractRenderState(g, mouseX, mouseY, partial);
        drawHints(new Gfx(g, font), mouseX, mouseY);
    }
    *///?} else {
    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        draw(new Gfx(g, font), leftPos, topPos, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        // TableLayout draws the title and inventory labels as part of the frame.
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
        drawHints(new Gfx(g, font), mouseX, mouseY);
    }
    //?}

    // ---------------------------------------------------------------- input

    private boolean pickRow(int row) {
        clearFocus();
        rejectionAtClick = null;
        selection.pick(selection.offers().get(row));
        top = Math.clamp(top, Math.max(0, row - ROWS + 1), row);
        return chooseLevel(suggested());
    }

    private boolean chooseLevel(int target) {
        displayedPayment = null;
        level = target;
        preview = null;
        if (level > currentLevel()) {
            Rules.Quote price = quote(level);
            preview = new PaymentPreview(price, menu.fromTable(price));
        }
        return clicked();
    }

    private boolean purchase() {
        Holder<Enchantment> picked = selection.picked();
        if (picked == null || preview == null || editing()) {
            return false;
        }
        Rules.Quote price = quote(level);
        PaymentPreview.Action action = preview.confirm(price, menu.fromTable(price));
        if (action == PaymentPreview.Action.REVIEW) {
            triggerImmediateNarration(false);
            return clicked();
        }
        if (action == PaymentPreview.Action.WAIT || displayedPayment == null) {
            return true;
        }
        // Slot updates may arrive between drawing and confirming. Send exactly the split the player saw.
        rejectionAtClick = menu.rejectionStamp();
        narratedStamp = 0;
        minecraft.getConnection().send(new BuyPayload(menu.containerId, Rules.id(picked), currentLevel(), level,
            menu.inputRevision(), displayedPayment));
        preview = null;
        displayedPayment = null;
        selection.pick(null);
        return clicked();
    }

    private boolean click(double x, double y, int button) {
        refresh();
        if (selection.shown().isEmpty()) {
            return false;
        }
        boolean left = button == InputConstants.MOUSE_BUTTON_LEFT;
        boolean right = button == InputConstants.MOUSE_BUTTON_RIGHT;
        if (in(x, y, LIST_X, SEARCH_Y, SEARCH_W, ROW) && (left || right)) {
            if (right || x >= CLEAR_X) {
                search.setValue("");
            }
            setFocused(search);
            return true;
        }
        if (search.isFocused()) {
            clearFocus();
        }
        if (!left) {
            return false;
        }
        int row = layout.rowAt(x, y, top);
        if (row >= 0) {
            return pickRow(row);
        }
        if (layout.maxTop() > 0 && in(x, y, BAR_X, LIST_Y, BAR_W, ROW * ROWS)) {
            dragging = true;
            if (in(x, y, BAR_X, layout.thumbY(top), BAR_W, THUMB_H)) {
                // Use the unrounded position so even a long list stays on the same row at rest.
                grabOffset = y - LIST_Y - (double) top * (ROW * ROWS - THUMB_H) / layout.maxTop();
            } else {
                grabOffset = THUMB_H / 2.0;
                scrollTo(y);
            }
            return true;
        }
        Holder<Enchantment> picked = selection.picked();
        if (picked == null || menu.ruledOut(selection.shown(), picked) != null) {
            return false;
        }
        int limit = selectedMaxLevel();
        int step = stepAt(x, y, limit);
        int target = step == 0 ? levelAt(x, y, limit) : level + step;
        if (target > currentLevel() && target <= limit) {
            return chooseLevel(target);
        }
        return in(x, y, SIDE_X, BUY_Y, SIDE_W, BUY_H) && purchase();
    }

    private void scrollTo(double y) {
        top = Math.clamp((int) Math.round((y - LIST_Y - grabOffset) * layout.maxTop() / (ROW * ROWS - THUMB_H)), 0, layout.maxTop());
    }

    private boolean clicked() {
        //? if >=26.4 {
        /*minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
        *///?} else {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
        //?}
        return true;
    }

    private boolean released() {
        boolean ours = pressed;
        dragging = false;
        pressed = false;
        return ours;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (layout.maxTop() == 0 || !in(x - leftPos, y - topPos, LIST_X, LIST_Y, LIST_W + 1 + BAR_W, ROW * ROWS)) {
            return super.mouseScrolled(x, y, dx, dy);
        }
        top = Math.clamp(top - (int) Math.signum(dy), 0, layout.maxTop());
        return true;
    }

    private boolean editing() {
        return search.isFocused();
    }

    private boolean moveSelection(int direction) {
        int size = selection.offers().size();
        if (size == 0) {
            return true;
        }
        int row = selection.picked() == null ? -1 : selection.offers().indexOf(selection.picked());
        if (row < 0 || editing()) {
            return pickRow(direction > 0 ? top : Math.min(top + ROWS, size) - 1);
        }
        int next = Math.clamp(row + direction, 0, size - 1);
        return next == row || pickRow(next);
    }

    private boolean adjustLevel(int key) {
        Holder<Enchantment> picked = selection.picked();
        if (picked == null || menu.ruledOut(selection.shown(), picked) != null) {
            return false;
        }
        int first = currentLevel() + 1;
        int last = selectedMaxLevel();
        int target = switch (key) {
            case InputConstants.KEY_LEFT -> level - 1;
            case InputConstants.KEY_RIGHT -> level + 1;
            case InputConstants.KEY_PAGEUP -> level + 10;
            case InputConstants.KEY_PAGEDOWN -> level - 10;
            case InputConstants.KEY_HOME -> first;
            case InputConstants.KEY_END -> last;
            default -> level;
        };
        target = Math.clamp(target, first, last);
        return target == level || chooseLevel(target);
    }

    private static boolean enter(int key) {
        return key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER;
    }

    private boolean releaseConfirm(int key) {
        if (!confirmHeld || !enter(key)) {
            return false;
        }
        confirmHeld = false;
        return true;
    }

    private boolean menuKey(int key, int modifiers) {
        if (confirmHeld && enter(key)) {
            return true;
        }
        boolean wasEditing = editing();
        refresh();
        if (wasEditing && !editing()) {
            return true;
        }
        if (selection.shown().isEmpty()) {
            return false;
        }
        boolean control = (modifiers & InputConstants.MOD_CONTROL) != 0;
        if (control && key == InputConstants.KEY_F) {
            clearFocus();
            setFocused(search);
            return true;
        }
        // Vanilla slot widgets own keyboard navigation when focused.
        if (getFocused() != null && !search.isFocused()) {
            return false;
        }
        if (key == InputConstants.KEY_UP || key == InputConstants.KEY_DOWN) {
            return moveSelection(key == InputConstants.KEY_DOWN ? 1 : -1);
        }
        if (editing()) {
            if (key == InputConstants.KEY_ESCAPE || enter(key)) {
                confirmHeld = enter(key);
                clearFocus();
                return true;
            }
            return false;
        }
        if (control && enter(key)) {
            confirmHeld = true;
            purchase();
            return true;
        }
        return switch (key) {
            case InputConstants.KEY_LEFT, InputConstants.KEY_RIGHT, InputConstants.KEY_PAGEUP,
                 InputConstants.KEY_PAGEDOWN, InputConstants.KEY_HOME, InputConstants.KEY_END -> adjustLevel(key);
            default -> false;
        };
    }

    // Keep inventory, drop and hotbar bindings out of the text field.
    //? if >=1.21.9 {
    /*@Override
    public boolean keyPressed(KeyEvent e) {
        if (menuKey(e.key(), e.modifiers())) {
            return true;
        }
        if (!editing() || e.isCycleFocus()) {
            return super.keyPressed(e);
        }
        search.keyPressed(e);
        return true;
    }

    @Override
    public boolean keyReleased(KeyEvent e) {
        return releaseConfirm(e.key()) || super.keyReleased(e);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        pressed = click(e.x() - leftPos, e.y() - topPos, e.button());
        if (pressed && search.isFocused()) {
            search.mouseClicked(e, twice);
        }
        return pressed || super.mouseClicked(e, twice);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (dragging) {
            scrollTo(e.y() - topPos);
        }
        if (pressed && search.isFocused()) {
            search.mouseDragged(e, dx, dy);
        }
        return pressed || super.mouseDragged(e, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        return released() || super.mouseReleased(e);
    }
    *///?} else {
    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (menuKey(key, modifiers)) {
            return true;
        }
        if (!editing() || key == InputConstants.KEY_TAB) {
            return super.keyPressed(key, scan, modifiers);
        }
        search.keyPressed(key, scan, modifiers);
        return true;
    }

    @Override
    public boolean keyReleased(int key, int scan, int modifiers) {
        return releaseConfirm(key) || super.keyReleased(key, scan, modifiers);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        pressed = click(x - leftPos, y - topPos, button);
        if (pressed && search.isFocused()) {
            search.mouseClicked(x, y, button);
        }
        return pressed || super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (dragging) {
            scrollTo(y - topPos);
        }
        if (pressed && search.isFocused()) {
            search.mouseDragged(x, y, button, dx, dy);
        }
        return pressed || super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        return released() || super.mouseReleased(x, y, button);
    }
    //?}
}
