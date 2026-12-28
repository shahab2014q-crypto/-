package mh;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public class Menu extends Screen {
    private static final String[] TABS = {"ALL", "HUD", "PVP", "FPS", "VISUAL"};
    private int activeTab = 0;
    private final List<Card> allCards = new ArrayList<>();
    private final List<Card> visibleCards = new ArrayList<>();

    public Menu() {
        super(Text.literal("Ray Client"));

        // HUD
        allCards.add(new Card("FPS & CPS HUD", "Live FPS + LMB/RMB CPS", "HUD", () -> Client.showHudStats, () -> Client.showHudStats = !Client.showHudStats));
        allCards.add(new Card("Keystrokes", "WASD + Mouse side HUD", "HUD", () -> Client.showKeystrokes, () -> Client.showKeystrokes = !Client.showKeystrokes));
        allCards.add(new Card("Ping Display", "Live server latency (ms)", "HUD", () -> Client.showPing, () -> Client.showPing = !Client.showPing));
        allCards.add(new Card("Coordinates", "Shows XYZ position", "HUD", () -> Client.showCoords, () -> Client.showCoords = !Client.showCoords));
        allCards.add(new Card("Direction HUD", "Compass facing (N/S/E/W)", "HUD", () -> Client.showDirection, () -> Client.showDirection = !Client.showDirection));
        allCards.add(new Card("Armor HUD", "Equipped armor durability", "HUD", () -> Client.showArmor, () -> Client.showArmor = !Client.showArmor));
        allCards.add(new Card("Behind Overlay", "Clean non-blocking HUD", "HUD", () -> Client.behindOverlay, () -> Client.behindOverlay = !Client.behindOverlay));

        // PVP
        allCards.add(new Card("Toggle Sprint", "Auto sprint for combos", "PVP", () -> Client.toggleSprint, () -> Client.toggleSprint = !Client.toggleSprint));
        allCards.add(new Card("Reach & Hit Hint", "Crosshair PvP color cue", "PVP", () -> Client.customCrosshair, () -> Client.customCrosshair = !Client.customCrosshair));
        allCards.add(new Card("Zoom (Key C)", "Smooth tactical zoom", "PVP", () -> Client.zoomEnabled, () -> Client.zoomEnabled = !Client.zoomEnabled));
        allCards.add(new Card("Speedometer", "Shows live BPS speed", "PVP", () -> Client.showSpeed, () -> Client.showSpeed = !Client.showSpeed));

        // FPS
        allCards.add(new Card("FPS Booster", "Lean render / no bobbing", "FPS", () -> Client.fpsBoost, () -> Client.fpsBoost = !Client.fpsBoost));
        allCards.add(new Card("Low Overhead", "Disables heavy HUD extras", "FPS", () -> Client.lowOverhead, () -> Client.lowOverhead = !Client.lowOverhead));

        // VISUAL
        allCards.add(new Card("Jump Circle", "Green fading ring on land", "VISUAL", () -> Client.jumpCircle, () -> Client.jumpCircle = !Client.jumpCircle));
        allCards.add(new Card("Fullbright", "Max cave visibility", "VISUAL", () -> Client.fullbright, () -> Client.fullbright = !Client.fullbright));
        allCards.add(new Card("Splash Screen", "Show Ray Client on start", "VISUAL", () -> Client.showSplash, () -> Client.showSplash = !Client.showSplash));
    }

    @Override
    protected void init() {
        layoutCards();
    }

    private void layoutCards() {
        visibleCards.clear();
        String tab = TABS[activeTab];
        for (Card c : allCards) {
            if (tab.equals("ALL") || c.category.equals(tab)) {
                visibleCards.add(c);
            }
        }

        int cols = 2;
        int gapX = 12;
        int gapY = 8;
        int cardW = 172;
        int totalW = cols * cardW + gapX;
        int startX = (this.width - totalW) / 2;
        int startY = this.height / 2 - 86;

        int maxShown = Math.min(visibleCards.size(), 8);
        for (int i = 0; i < maxShown; i++) {
            Card c = visibleCards.get(i);
            int col = i % cols;
            int row = i / cols;
            c.x = startX + col * (cardW + gapX);
            c.y = startY + row * (c.height + gapY);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, this.width, this.height, Theme.BG_OVERLAY);

        int panelW = 392;
        int panelH = 290;
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2;

        // Main panel
        ctx.fill(px, py, px + panelW, py + panelH, 0xCC11081B);
        ctx.fill(px, py, px + panelW, py + 32, Theme.PANEL_HEADER);
        ctx.fill(px, py + 32, px + panelW, py + 33, Theme.ACCENT);

        // Header
        ctx.drawCenteredTextWithShadow(this.textRenderer, "RAY CLIENT v2.5  •  PvP & FPS Ultimate", this.width / 2, py + 11, Theme.TEXT_PRIMARY);

        // Category Tabs
        int tabW = 68;
        int tabGap = 6;
        int tabsTotalW = TABS.length * tabW + (TABS.length - 1) * tabGap;
        int tx = (this.width - tabsTotalW) / 2;
        int ty = py + 40;
        for (int i = 0; i < TABS.length; i++) {
            boolean active = (i == activeTab);
            int bg = active ? Theme.ACCENT : 0xCC241236;
            ctx.fill(tx, ty, tx + tabW, ty + 18, bg);
            ctx.drawCenteredTextWithShadow(this.textRenderer, TABS[i], tx + tabW / 2, ty + 5, Theme.TEXT_PRIMARY);
            tx += tabW + tabGap;
        }

        // Visible Cards (up to 8 per tab view cleanly)
        int maxShown = Math.min(visibleCards.size(), 8);
        for (int i = 0; i < maxShown; i++) {
            visibleCards.get(i).render(ctx, this.textRenderer, mouseX, mouseY);
        }

        // Footer
        ctx.drawCenteredTextWithShadow(this.textRenderer, "[8] / [ESC] Close  •  [C] Zoom  •  Royal Dark Purple", this.width / 2, py + panelH - 16, Theme.TEXT_SECONDARY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int panelH = 290;
            int py = (this.height - panelH) / 2;
            int tabW = 68;
            int tabGap = 6;
            int tabsTotalW = TABS.length * tabW + (TABS.length - 1) * tabGap;
            int tx = (this.width - tabsTotalW) / 2;
            int ty = py + 40;

            for (int i = 0; i < TABS.length; i++) {
                if (mouseX >= tx && mouseX <= tx + tabW && mouseY >= ty && mouseY <= ty + 18) {
                    activeTab = i;
                    layoutCards();
                    return true;
                }
                tx += tabW + tabGap;
            }

            int maxShown = Math.min(visibleCards.size(), 8);
            for (int i = 0; i < maxShown; i++) {
                Card c = visibleCards.get(i);
                if (c.isHovered(mouseX, mouseY)) {
                    c.toggle.run();
                    Client.saveConfig();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_8) {
            this.close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
