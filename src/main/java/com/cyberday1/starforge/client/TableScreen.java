package com.cyberday1.starforge.client;

import static com.cyberday1.starforge.client.TableLayout.*;

import com.cyberday1.starforge.common.BuyPayload;
import com.cyberday1.starforge.common.Pricing;
import com.cyberday1.starforge.common.Rules;
import com.cyberday1.starforge.common.TableMenu;
import com.cyberday1.starforge.common.TableSelection;
import java.util.List;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
//? if >=26 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;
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
    private int level;
    private int top;
    private boolean dragging;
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
        search.setMaxLength(128);
        search.setValue(selection.query());
        search.setVisible(!selection.shown().isEmpty());
        search.setResponder(this::filter);
    }

    private void filter(String query) {
        // Older edit boxes also notify on cursor movement.
        if (query.equals(selection.query())) {
            return;
        }
        selection.search(query);
        top = 0;
        dragging = false;
        if (selection.picked() == null) {
            level = 0;
        } else {
            top = Math.max(0, selection.offers().indexOf(selection.picked()) - ROWS + 1);
        }
    }

    /** Preserve the scroll position while upgrading, but never arm another purchase. */
    private void refresh() {
        ItemStack before = selection.shown();
        ItemStack now = menu.item();
        if (!selection.refresh(player.level(), now, menu.inputRevision())) {
            return;
        }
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

    private boolean canBuy() {
        return selection.picked() != null && menu.ruledOut(selection.shown(), selection.picked()) == null
            && level > currentLevel() && quote(level).affordable();
    }

    // ---------------------------------------------------------------- drawing

    /** {@code ox}, {@code oy}: the panel's corner. */
    private void draw(Gfx g, int ox, int oy, int mouseX, int mouseY) {
        refresh();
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
            layout.drawPrompt(g, x, oy);
            return;
        }
        Component ruledOut = menu.ruledOut(shown, picked);
        layout.drawEnchantmentName(g, x, oy, level, ruledOut == null);
        if (ruledOut != null) {
            g.wrapped(ruledOut, x, oy + LEVEL_Y + 2, SIDE_W, RED);
        } else {
            drawLevels(g, ox, oy, mx, my);
            layout.drawPrice(g, x, oy, quote(level), player.experienceLevel);
        }
        layout.drawBuy(g, x, oy + BUY_Y, in(mx, my, SIDE_X, BUY_Y, SIDE_W, BUY_H), canBuy());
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
        List<Component> lines = layout.tooltip(g.font(), mouseX - leftPos, mouseY - topPos, top, search.isVisible());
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

    private boolean click(double x, double y, int button) {
        refresh();
        if (selection.shown().isEmpty()) {
            return false;
        }
        if (in(x, y, LIST_X, SEARCH_Y, SEARCH_W, ROW) && (button == 0 || button == 1)) {
            if (button == 1 || x >= CLEAR_X) {
                search.setValue("");
            }
            setFocused(search);
            return true;
        }
        if (search.isFocused()) {
            clearFocus();
        }
        if (button != 0) {
            return false;
        }
        int row = layout.rowAt(x, y, top);
        if (row >= 0) {
            selection.pick(selection.offers().get(row));
            level = suggested();
            return clicked();
        }
        if (layout.maxTop() > 0 && in(x, y, BAR_X, LIST_Y, BAR_W, ROW * ROWS)) {
            dragging = true;
            scrollTo(y);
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
            level = target;
            return clicked();
        }
        if (in(x, y, SIDE_X, BUY_Y, SIDE_W, BUY_H) && canBuy()) {
            minecraft.getConnection().send(new BuyPayload(menu.containerId, Rules.id(picked), currentLevel(), level,
                menu.inputRevision(), menu.fromTable(quote(level))));
            selection.pick(null);
            return clicked();
        }
        return false;
    }

    private void scrollTo(double y) {
        top = Math.clamp((int) Math.round((y - LIST_Y - THUMB_H / 2.0) * layout.maxTop() / (ROW * ROWS - THUMB_H)), 0, layout.maxTop());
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
        //? if >=26.4 {
        /*return search.capturesInput();
        *///?} else {
        return search.canConsumeInput();
        //?}
    }

    // Keep inventory, drop and hotbar bindings out of the text field.
    //? if >=1.21.9 {
    /*@Override
    public boolean keyPressed(KeyEvent e) {
        if (!editing() || e.isCycleFocus()) {
            return super.keyPressed(e);
        }
        if (e.isEscape() || e.isConfirmation()) {
            clearFocus();
        } else {
            search.keyPressed(e);
        }
        return true;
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
        if (!editing() || key == GLFW.GLFW_KEY_TAB) {
            return super.keyPressed(key, scan, modifiers);
        }
        if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            clearFocus();
        } else {
            search.keyPressed(key, scan, modifiers);
        }
        return true;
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
