package com.cyberday1.starforge.client;

import com.cyberday1.starforge.adapter.Mc;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
//? if >=26 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
//?}

/** The few drawing calls the screen needs, the same on every version. Colours are ARGB. */
//? if >=26 {
/*record Gfx(GuiGraphicsExtractor g, Font font) {
    private static final Identifier SHEET = Mc.modId("textures/gui/enchanting_table.png");
*///?} else {
record Gfx(GuiGraphics g, Font font) {
    private static final ResourceLocation SHEET = Mc.modId("textures/gui/enchanting_table.png");
//?}

    void sheet(int x, int y, int u, int v, int w, int h) {
        //? if >=26.4 {
        /*g.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, SHEET, x, y, u, v, w, h, w, h, 512, 256);
        *///?} else if >=1.21.6 {
        /*g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, SHEET, x, y, u, v, w, h, w, h, 512, 256);
        *///?} else {
        g.blit(SHEET, x, y, w, h, u, v, w, h, 512, 256);
        //?}
    }

    void fill(int x, int y, int w, int h, int argb) {
        g.fill(x, y, x + w, y + h, argb);
    }

    /** A flat button: black edge, light top left, dark bottom right. */
    void button(int x, int y, int w, int h, int base, int light, int dark) {
        fill(x, y, w, h, 0xFF000000);
        fill(x + 1, y + 1, w - 2, h - 2, base);
        fill(x + 1, y + 1, w - 2, 1, light);
        fill(x + 1, y + 1, 1, h - 2, light);
        fill(x + 1, y + h - 2, w - 2, 1, dark);
        fill(x + w - 2, y + 1, 1, h - 2, dark);
    }

    void text(String s, int x, int y, int argb, boolean shadow) {
        //? if >=26 {
        /*g.text(font, s, x, y, argb, shadow);
        *///?} else {
        g.drawString(font, s, x, y, argb, shadow);
        //?}
    }

    void text(String s, int x, int y, int argb) {
        text(s, x, y, argb, false);
    }

    /** Preserve all digits even when a large balance exceeds the available width. */
    void fit(String s, int x, int y, int width, int argb) {
        int size = font.width(s);
        if (size <= width) {
            text(s, x, y, argb);
            return;
        }
        float scale = (float) width / size;
        //? if >=26 {
        /*g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, 1F);
        text(s, 0, 0, argb);
        g.pose().popMatrix();
        *///?} else {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, 1F, 1F);
        text(s, 0, 0, argb);
        g.pose().popPose();
        //?}
    }

    void text(FormattedCharSequence s, int x, int y, int argb) {
        //? if >=26 {
        /*g.text(font, s, x, y, argb, false);
        *///?} else {
        g.drawString(font, s, x, y, argb, false);
        //?}
    }

    /** Ends at {@code right}. */
    void textRight(String s, int right, int y, int argb) {
        text(s, right - font.width(s), y, argb);
    }

    void centered(String s, int middle, int y, int argb, boolean shadow) {
        text(s, middle - font.width(s) / 2, y, argb, shadow);
    }

    /** Keep long translations and modded names inside the panel. */
    void wrapped(Component c, int x, int y, int w, int height, int argb) {
        wrapped(font.split(c, w), x, y, height / 10, argb, false);
    }

    void wrapped(List<FormattedCharSequence> lines, int x, int y, int rows, int argb, boolean centered) {
        for (int i = 0; i < lines.size() && i < rows; i++) {
            if (i == rows - 1 && lines.size() > rows) {
                text("...", centered ? x - font.width("...") / 2 : x, y, argb);
                break;
            }
            var line = lines.get(i);
            text(line, centered ? x - font.width(line) / 2 : x, y, argb);
            y += 10;
        }
    }

    String clip(String s, int w) {
        return font.width(s) <= w ? s : font.plainSubstrByWidth(s, w - font.width("...")).stripTrailing() + "...";
    }

    void tooltip(List<Component> lines, int x, int y) {
        //? if >=1.21.6 {
        /*g.setComponentTooltipForNextFrame(font, lines, x, y);
        *///?} else {
        g.renderComponentTooltip(font, lines, x, y);
        //?}
    }
}
