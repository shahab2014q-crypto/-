package mh;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Properties;

public class Client implements ClientModInitializer {
    // Toggles
    public static boolean showHudStats    = true;
    public static boolean showKeystrokes  = true;
    public static boolean showPing        = true;
    public static boolean showCoords      = true;
    public static boolean showDirection   = true;
    public static boolean showArmor       = true;
    public static boolean behindOverlay   = true;

    public static boolean toggleSprint    = true;
    public static boolean customCrosshair = true;
    public static boolean zoomEnabled     = true;
    public static boolean showSpeed       = true;

    public static boolean fpsBoost        = true;
    public static boolean lowOverhead     = false;

    public static boolean jumpCircle      = true;
    public static boolean fullbright      = false;
    public static boolean showSplash      = true;

    private static KeyBinding menuKey;
    private static KeyBinding zoomKey;

    private static long splashStartTime = System.currentTimeMillis();
    private static final long SPLASH_DURATION_MS = 2800L;

    // CPS Tracking
    private static final Deque<Long> leftClicks = new ArrayDeque<>();
    private static final Deque<Long> rightClicks = new ArrayDeque<>();
    private static boolean prevLeftDown = false;
    private static boolean prevRightDown = false;

    // Jump Circle
    private static boolean wasOnGround = true;
    private static final List<JumpRing> rings = new ArrayList<>();

    // Zoom state
    private static int savedFov = -1;

    private static class JumpRing {
        final long startTime;
        final float durationMs = 620f;
        JumpRing(long startTime) { this.startTime = startTime; }
    }

    private static Path getConfigPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("rayclient.properties");
    }

    public static void loadConfig() {
        Path path = getConfigPath();
        if (!Files.exists(path)) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            p.load(in);
            showHudStats    = Boolean.parseBoolean(p.getProperty("showHudStats", "true"));
            showKeystrokes  = Boolean.parseBoolean(p.getProperty("showKeystrokes", "true"));
            showPing        = Boolean.parseBoolean(p.getProperty("showPing", "true"));
            showCoords      = Boolean.parseBoolean(p.getProperty("showCoords", "true"));
            showDirection   = Boolean.parseBoolean(p.getProperty("showDirection", "true"));
            showArmor       = Boolean.parseBoolean(p.getProperty("showArmor", "true"));
            behindOverlay   = Boolean.parseBoolean(p.getProperty("behindOverlay", "true"));
            toggleSprint    = Boolean.parseBoolean(p.getProperty("toggleSprint", "true"));
            customCrosshair = Boolean.parseBoolean(p.getProperty("customCrosshair", "true"));
            zoomEnabled     = Boolean.parseBoolean(p.getProperty("zoomEnabled", "true"));
            showSpeed       = Boolean.parseBoolean(p.getProperty("showSpeed", "true"));
            fpsBoost        = Boolean.parseBoolean(p.getProperty("fpsBoost", "true"));
            lowOverhead     = Boolean.parseBoolean(p.getProperty("lowOverhead", "false"));
            jumpCircle      = Boolean.parseBoolean(p.getProperty("jumpCircle", "true"));
            fullbright      = Boolean.parseBoolean(p.getProperty("fullbright", "false"));
            showSplash      = Boolean.parseBoolean(p.getProperty("showSplash", "true"));
        } catch (IOException ignored) {}
    }

    public static void saveConfig() {
        Path path = getConfigPath();
        Properties p = new Properties();
        p.setProperty("showHudStats", String.valueOf(showHudStats));
        p.setProperty("showKeystrokes", String.valueOf(showKeystrokes));
        p.setProperty("showPing", String.valueOf(showPing));
        p.setProperty("showCoords", String.valueOf(showCoords));
        p.setProperty("showDirection", String.valueOf(showDirection));
        p.setProperty("showArmor", String.valueOf(showArmor));
        p.setProperty("behindOverlay", String.valueOf(behindOverlay));
        p.setProperty("toggleSprint", String.valueOf(toggleSprint));
        p.setProperty("customCrosshair", String.valueOf(customCrosshair));
        p.setProperty("zoomEnabled", String.valueOf(zoomEnabled));
        p.setProperty("showSpeed", String.valueOf(showSpeed));
        p.setProperty("fpsBoost", String.valueOf(fpsBoost));
        p.setProperty("lowOverhead", String.valueOf(lowOverhead));
        p.setProperty("jumpCircle", String.valueOf(jumpCircle));
        p.setProperty("fullbright", String.valueOf(fullbright));
        p.setProperty("showSplash", String.valueOf(showSplash));
        try (OutputStream out = Files.newOutputStream(path)) {
            p.store(out, "Ray Client v2.5 Settings");
        } catch (IOException ignored) {}
    }

    @Override
    public void onInitializeClient() {
        loadConfig();

        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.rayclient.menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_8,
                "category.rayclient.main"
        ));

        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.rayclient.zoom",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_C,
                "category.rayclient.main"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
        HudRenderCallback.EVENT.register(this::onHudRender);
    }

    private void onTick(MinecraftClient mc) {
        if (mc.player == null) return;

        while (menuKey.wasPressed()) {
            if (mc.currentScreen == null) {
                mc.setScreen(new Menu());
            }
        }

        // Toggle Sprint
        if (toggleSprint && mc.options.forwardKey.isPressed() && !mc.player.isSneaking() && !mc.player.horizontalCollision) {
            mc.player.setSprinting(true);
        }

        // Fullbright
        if (fullbright) {
            mc.options.getGamma().setValue(1.0);
        }

        // FPS Booster
        if (fpsBoost) {
            mc.options.getBobView().setValue(false);
        }

        // Smooth Zoom on C
        if (zoomEnabled && zoomKey.isPressed() && mc.currentScreen == null) {
            if (savedFov == -1) savedFov = mc.options.getFov().getValue();
            mc.options.getFov().setValue(Math.max(30, savedFov / 3));
        } else if (savedFov != -1) {
            mc.options.getFov().setValue(savedFov);
            savedFov = -1;
        }

        // Jump Circle trigger
        boolean onGround = mc.player.isOnGround();
        if (jumpCircle && wasOnGround != onGround) {
            rings.add(new JumpRing(System.currentTimeMillis()));
        }
        wasOnGround = onGround;

        // CPS polling
        long now = System.currentTimeMillis();
        boolean leftDown = mc.options.attackKey.isPressed();
        boolean rightDown = mc.options.useKey.isPressed();
        if (leftDown && !prevLeftDown) leftClicks.addLast(now);
        if (rightDown && !prevRightDown) rightClicks.addLast(now);
        prevLeftDown = leftDown;
        prevRightDown = rightDown;

        while (!leftClicks.isEmpty() && now - leftClicks.peekFirst() > 1000L) leftClicks.pollFirst();
        while (!rightClicks.isEmpty() && now - rightClicks.peekFirst() > 1000L) rightClicks.pollFirst();
    }

    private void onHudRender(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.options.hudHidden) return;
        TextRenderer tr = mc.textRenderer;
        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();
        long now = System.currentTimeMillis();

        // 1) Startup Splash: "RAY CLIENT"
        if (showSplash) {
            long elapsed = now - splashStartTime;
            if (elapsed < SPLASH_DURATION_MS) {
                float progress = elapsed / (float) SPLASH_DURATION_MS;
                float alphaF = progress < 0.25f ? (progress / 0.25f) : (1f - (progress - 0.25f) / 0.75f);
                alphaF = Math.max(0f, Math.min(1f, alphaF));
                int alpha = (int) (alphaF * 255);
                int color = (alpha << 24) | 0x9D4EDD;
                int bgAlpha = (int) (alphaF * 185);
                ctx.fill(w / 2 - 84, h / 2 - 22, w / 2 + 84, h / 2 + 12, (bgAlpha << 24) | 0x12081C);
                ctx.drawCenteredTextWithShadow(tr, "RAY CLIENT", w / 2, h / 2 - 10, color);
            }
        }

        // 2) Green fading Jump Circle
        if (jumpCircle && !rings.isEmpty()) {
            Iterator<JumpRing> it = rings.iterator();
            while (it.hasNext()) {
                JumpRing r = it.next();
                float p = (now - r.startTime) / r.durationMs;
                if (p >= 1f) {
                    it.remove();
                    continue;
                }
                int radius = (int) (18 + p * 72);
                int alpha = (int) ((1f - p) * 210);
                int ringColor = (alpha << 24) | Theme.JUMP_GREEN_BASE;
                drawCircleOutline(ctx, w / 2, h / 2 + 40, radius, ringColor);
            }
        }

        // 3) Top-Left PvP Stats Box
        if (showHudStats) {
            List<String> lines = new ArrayList<>();
            lines.add("FPS: " + mc.getCurrentFps());
            lines.add("CPS: " + leftClicks.size() + " | " + rightClicks.size());
            if (!lowOverhead && showPing && mc.player != null && mc.getNetworkHandler() != null) {
                PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
                int ping = entry != null ? entry.getLatency() : 0;
                lines.add("PING: " + ping + " ms");
            }
            if (!lowOverhead && showSpeed && mc.player != null) {
                double dx = mc.player.getX() - mc.player.prevX;
                double dz = mc.player.getZ() - mc.player.prevZ;
                double bps = Math.sqrt(dx * dx + dz * dz) * 20.0;
                lines.add(String.format("BPS: %.1f", bps));
            }
            if (showCoords && mc.player != null) {
                lines.add(String.format("XYZ: %d %d %d", (int) mc.player.getX(), (int) mc.player.getY(), (int) mc.player.getZ()));
            }
            if (!lowOverhead && showDirection && mc.player != null) {
                lines.add("DIR: " + getDirection(mc.player.getYaw()));
            }

            int boxH = lines.size() * 10 + 4;
            int x = 8;
            int y = 8;
            ctx.fill(x - 3, y - 2, x + 106, y + boxH, Theme.KEY_IDLE);
            ctx.fill(x - 3, y - 2, x - 1, y + boxH, Theme.ACCENT);
            for (int i = 0; i < lines.size(); i++) {
                int c = (i == 0) ? Theme.TEXT_PRIMARY : Theme.TEXT_SECONDARY;
                ctx.drawTextWithShadow(tr, lines.get(i), x + 3, y + i * 10, c);
            }
        }

        // 4) Side Keystrokes (Keyboard + Mouse)
        if (showKeystrokes) {
            int baseX = w - 82;
            int baseY = 12;
            int size = 22;
            int gap = 3;

            drawKeyBox(ctx, tr, baseX + size + gap, baseY, size, size, "W", mc.options.forwardKey.isPressed());
            drawKeyBox(ctx, tr, baseX, baseY + size + gap, size, size, "A", mc.options.leftKey.isPressed());
            drawKeyBox(ctx, tr, baseX + size + gap, baseY + size + gap, size, size, "S", mc.options.backKey.isPressed());
            drawKeyBox(ctx, tr, baseX + (size + gap) * 2, baseY + size + gap, size, size, "D", mc.options.rightKey.isPressed());

            int mouseY = baseY + (size + gap) * 2;
            int halfW = (size * 3 + gap * 2 - gap) / 2;
            drawKeyBox(ctx, tr, baseX, mouseY, halfW, 20, "LMB " + leftClicks.size(), mc.options.attackKey.isPressed());
            drawKeyBox(ctx, tr, baseX + halfW + gap, mouseY, halfW, 20, "RMB " + rightClicks.size(), mc.options.useKey.isPressed());

            int spaceY = mouseY + 20 + gap;
            drawKeyBox(ctx, tr, baseX, spaceY, size * 3 + gap * 2, 14, "SPACE", mc.options.jumpKey.isPressed());
        }

        // 5) Armor Durability HUD (Bottom-Right)
        if (!lowOverhead && showArmor && mc.player != null) {
            int ax = w - 26;
            int ay = h - 78;
            for (int i = 3; i >= 0; i--) {
                ItemStack stack = mc.player.getInventory().getArmorStack(i);
                if (!stack.isEmpty()) {
                    ctx.drawItem(stack, ax, ay);
                    if (stack.isDamageable()) {
                        int rem = stack.getMaxDamage() - stack.getDamage();
                        ctx.drawTextWithShadow(tr, String.valueOf(rem), ax - 24, ay + 4, Theme.TEXT_SECONDARY);
                    }
                    ay += 18;
                }
            }
        }

        // 6) PvP Crosshair Purple Dot Cue
        if (customCrosshair && mc.player != null) {
            ctx.fill(w / 2 - 1, h / 2 - 1, w / 2 + 1, h / 2 + 1, Theme.ACCENT_BRIGHT);
        }
    }

    private String getDirection(float yaw) {
        yaw = ((yaw % 360) + 360) % 360;
        if (yaw >= 337.5 || yaw < 22.5) return "S";
        if (yaw < 67.5) return "SW";
        if (yaw < 112.5) return "W";
        if (yaw < 157.5) return "NW";
        if (yaw < 202.5) return "N";
        if (yaw < 247.5) return "NE";
        if (yaw < 292.5) return "E";
        return "SE";
    }

    private void drawKeyBox(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h, String label, boolean pressed) {
        int bg = pressed ? Theme.KEY_ACTIVE : Theme.KEY_IDLE;
        int border = pressed ? Theme.ACCENT_BRIGHT : Theme.BORDER;
        ctx.fill(x, y, x + w, y + h, bg);
        ctx.fill(x, y, x + w, y + 1, border);
        ctx.fill(x, y + h - 1, x + w, y + h, border);
        ctx.fill(x, y, x + 1, y + h, border);
        ctx.fill(x + w - 1, y, x + w, y + h, border);
        ctx.drawCenteredTextWithShadow(tr, label, x + w / 2, y + (h - 8) / 2, Theme.TEXT_PRIMARY);
    }

    private void drawCircleOutline(DrawContext ctx, int cx, int cy, int r, int color) {
        int segments = 42;
        for (int i = 0; i < segments; i++) {
            double angle = (2.0 * Math.PI * i) / segments;
            int px = cx + (int) Math.round(Math.cos(angle) * r);
            int py = cy + (int) Math.round(Math.sin(angle) * r);
            ctx.fill(px - 1, py - 1, px + 1, py + 1, color);
        }
    }
}
