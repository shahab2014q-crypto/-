package mh;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.function.BooleanSupplier;

public class Card {
    public final String title;
    public final String subtitle;
    public final String category; // HUD, PVP, FPS, VISUAL
    public final BooleanSupplier getter;
    public final Runnable toggle;

    public int x, y, width, height;

    public Card(String title, String subtitle, String category, BooleanSupplier getter, Runnable toggle) {
        this.title = title;
        this.subtitle = subtitle;
        this.category = category;
        this.getter = getter;
        this.toggle = toggle;
        this.width = 172;
        this.height = 42;
    }

    public void render(DrawContext ctx, TextRenderer tr, int mouseX, int mouseY) {
        boolean hovered = isHovered(mouseX, mouseY);
        boolean active = getter.getAsBoolean();

        int bg = active ? 0xE82A1442 : Theme.PANEL_BG;
        if (hovered) {
            bg = active ? 0xF2361A54 : 0xF2221134;
        }

        ctx.fill(x, y, x + width, y + height, bg);
        int borderColor = active ? Theme.ACCENT_BRIGHT : Theme.BORDER;
        ctx.fill(x, y, x + width, y + 1, borderColor);
        ctx.fill(x, y + height - 1, x + width, y + height, borderColor);
        ctx.fill(x, y, x + 1, y + height, borderColor);
        ctx.fill(x + width - 1, y, x + width, y + height, borderColor);

        ctx.drawTextWithShadow(tr, title, x + 10, y + 9, Theme.TEXT_PRIMARY);
        ctx.drawTextWithShadow(tr, subtitle, x + 10, y + 23, Theme.TEXT_SECONDARY);

        String status = active ? "ON" : "OFF";
        int pillColor = active ? Theme.ACCENT : 0xFF3A264C;
        int pillW = 28;
        int pillX = x + width - pillW - 8;
        int pillY = y + 14;
        ctx.fill(pillX, pillY, pillX + pillW, pillY + 14, pillColor);
        ctx.drawCenteredTextWithShadow(tr, status, pillX + pillW / 2, pillY + 3, 0xFFFFFFFF);
    }

    public boolean isHovered(double mouseX, double mouseY) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }
}
