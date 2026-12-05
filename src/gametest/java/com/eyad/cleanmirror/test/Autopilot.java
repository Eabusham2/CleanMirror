package com.eyad.cleanmirror.test;

import com.eyad.cleanmirror.config.CleanMirrorConfig;
import com.eyad.cleanmirror.config.CleanMirrorConfig.MirrorMode;
import com.eyad.cleanmirror.config.CleanMirrorConfig.NametagMode;
import com.eyad.cleanmirror.render.HudFilter;
import com.eyad.cleanmirror.window.MirrorWindow;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.toast.SystemToast;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

/**
 * Drives the in-world scenario on a normal game launch (no test-framework lockstep), when run with
 * -Dcleanmirror.autopilot. Captures, per scene:
 *   NN_name_clean.png   the clean canvas read back from the GPU
 *   NN_name_screen.png  the whole virtual display: your window on top, the clean window below
 */
public final class Autopilot {

    private static final Path OUT = Path.of("cleanmirror-test-out");
    private static int worldTicks = -1;

    private Autopilot() {}

    public static void install() {
        ClientTickEvents.END_CLIENT_TICK.register(Autopilot::tick);
    }

    private static int menuTicks = 0;
    private static int reloadAt = -1, afterReloadAt = -1;
    private static boolean createRequested = false, createPressed = false, onboardingClosed = false;

    private static void tick(MinecraftClient c) {
        if (c.world == null || c.player == null) {
            createWorld(c);
            return;
        }
        worldTicks++;
        CleanMirrorConfig cfg = CleanMirrorConfig.get();

        switch (worldTicks) {
            case 0 -> {
                try { Files.createDirectories(OUT); } catch (IOException e) { throw new UncheckedIOException(e); }
                cfg.fpsCap = 0;
                cfg.mode = MirrorMode.REUSE;
                cfg.nametags = NametagMode.VANILLA;
                cfg.allowedMods = new LinkedHashSet<>(List.of("voicechat"));
                log("in world");
            }
            case 60 -> {
                double x = c.player.getX(), y = c.player.getY(), z = c.player.getZ();
                command(c, "tp @a " + f(x) + " " + f(y) + " " + f(z) + " 0 0");
                command(c, "summon husk " + f(x) + " " + f(y) + " " + f(z + 3.5)
                        + " {CustomName:\"Bob\",CustomNameVisible:1b,NoAI:1b,PersistenceRequired:1b,Silent:1b,Rotation:[180f,0f]}");
                command(c, "time set noon");
                command(c, "gamerule doDaylightCycle false");
                openAndPlaceWindows(c);
            }
            case 110 -> {
                SystemToast.add(c.getToastManager(), SystemToast.Type.WORLD_BACKUP,
                        Text.literal("Vanilla toast"), Text.literal("should show"));
                c.getToastManager().add(new FakeModToast());
            }
            case 125 -> c.world.getEntitiesByClass(net.minecraft.entity.mob.HuskEntity.class,
                    c.player.getBoundingBox().expand(8), z -> true).forEach(z -> log("mob:"
                    + " customName=" + z.getCustomName()
                    + " nameVisible=" + z.isCustomNameVisible()
                    + " shouldRenderName=" + z.shouldRenderName()
                    + " targeted=" + (c.getEntityRenderDispatcher().targetedEntity == z)
                    + " clientTargeted=" + (c.targetedEntity == z)
                    + " cameraKnown=" + (c.getEntityRenderDispatcher().camera != null)
                    + " invisible=" + z.isInvisibleTo(c.player)
                    + " team=" + z.getScoreboardTeam()
                    + " passengers=" + z.hasPassengers()
                    + " hudEnabled=" + MinecraftClient.isHudEnabled()
                    + " isCamera=" + (z == c.getCameraEntity())));
            case 130 -> capture(c, "02_reuse");
            case 140 -> cfg.mode = MirrorMode.REDRAW;
            case 160 -> capture(c, "03_redraw");
            case 170 -> FakeMods.freecam = true;
            case 190 -> capture(c, "04_redraw_freecam");
            case 195 -> FakeMods.freecamShiftX = 20.0;
            case 205 -> capture(c, "04b_redraw_freecam_moved");
            case 207 -> { FakeMods.freecam = false; FakeMods.freecamShiftX = 0.0; }
            case 210 -> {
                c.debugHudEntryList.setF3Enabled(true);
                c.getDebugHud().toggleRenderingChart();
            }
            case 250 -> capture(c, "05_f3_pie");
            case 260 -> {
                c.getDebugHud().toggleRenderingChart();
                c.debugHudEntryList.setF3Enabled(false);
                c.setScreen(new GameMenuScreen(true));
            }
            case 280 -> capture(c, "06_pause");
            case 290 -> c.setScreen(null);
            case 300 -> cfg.nametags = NametagMode.AS_IS;
            case 320 -> capture(c, "07_redraw_tags_asis");
            case 330 -> {
                cfg.nametags = NametagMode.VANILLA;
                log("HUD pieces seen: " + new TreeSet<>(HudFilter.discovered()));
                // ---- vanilla F3 key combos, pressed through the real key handler ----
                f3Combo(c, GLFW.GLFW_KEY_B);   // hitboxes
                f3Combo(c, GLFW.GLFW_KEY_G);   // chunk borders
                log("hitboxes=" + c.debugHudEntryList.isEntryVisible(net.minecraft.client.gui.hud.debug.DebugHudEntries.ENTITY_HITBOXES)
                        + " borders=" + c.debugHudEntryList.isEntryVisible(net.minecraft.client.gui.hud.debug.DebugHudEntries.CHUNK_BORDERS)
                        + " f3open=" + c.debugHudEntryList.isF3Enabled());
            }
            case 350 -> capture(c, "08_redraw_hitboxes_borders");
            case 355 -> cfg.mode = MirrorMode.REUSE;
            case 370 -> capture(c, "08b_reuse_hitboxes_borders");
            case 375 -> { cfg.mode = MirrorMode.REDRAW; f3Combo(c, GLFW.GLFW_KEY_A); log("F3+A pressed (reload chunks)"); }
            case 378 -> capture(c, "09_redraw_right_after_f3a");
            case 410 -> capture(c, "09b_redraw_after_f3a");
            case 415 -> {
                f3Combo(c, GLFW.GLFW_KEY_B);
                f3Combo(c, GLFW.GLFW_KEY_G);
                // ---- charts: vanilla F3+1 / F3+2 also open F3, so this shows F3 open on both ----
                cfg.alwaysShowDebugScreen = true;
                f3Combo(c, GLFW.GLFW_KEY_1);   // pie chart
                f3Combo(c, GLFW.GLFW_KEY_2);   // FPS + TPS charts
                log("always-on: f3open=" + c.debugHudEntryList.isF3Enabled()
                        + " pie=" + c.getDebugHud().shouldShowRenderingChart());
            }
            case 460 -> capture(c, "10_redraw_f3_open_charts");
            case 465 -> cfg.mode = MirrorMode.REUSE;
            case 500 -> capture(c, "10b_reuse_f3_open_charts");
            case 505 -> { f3Tap(c); log("F3 tapped closed on main: f3open=" + c.debugHudEntryList.isF3Enabled() + " (F3 always on keeps it on the clean window)"); }
            case 540 -> capture(c, "11_reuse_f3_always_charts");
            case 545 -> cfg.mode = MirrorMode.REDRAW;
            case 580 -> capture(c, "11b_redraw_f3_always_charts");
            case 585 -> {
                f3Tap(c);
                f3Combo(c, GLFW.GLFW_KEY_1);
                f3Combo(c, GLFW.GLFW_KEY_2);
                cfg.alwaysShowDebugScreen = false;
                f3Combo(c, GLFW.GLFW_KEY_T);   // reload resource packs
                reloadAt = worldTicks;
                log("F3+T pressed (reload resources)");
            }
            default -> {
                if (reloadAt > 0 && worldTicks > reloadAt + 40 && c.getOverlay() == null && afterReloadAt < 0) {
                    afterReloadAt = worldTicks;
                    capture(c, "12_redraw_after_f3t");
                }
                if (afterReloadAt < 0) break;
                var dbg = c.debugHudEntryList;
                var fps = net.minecraft.client.gui.hud.debug.DebugHudEntries.FPS;
                int t = worldTicks - afterReloadAt;
                switch (t) {
                    case 5 -> {
                        f3Tap(c);   // close F3 on your window
                        cfg.alwaysShowDebugScreen = true;
                        log("always-on, no charts: f3open=" + dbg.isF3Enabled());
                    }
                    case 40 -> capture(c, "13_redraw_f3_always_nocharts");
                    case 45 -> cfg.mode = MirrorMode.REUSE;
                    case 80 -> capture(c, "13b_reuse_f3_always_nocharts");
                    case 85 -> {
                        // One F3 line pinned "always" on your window, pie chart toggled on, F3 closed.
                        dbg.setEntryVisibility(fps, net.minecraft.client.gui.hud.debug.DebugHudEntryVisibility.ALWAYS_ON);
                        f3Combo(c, GLFW.GLFW_KEY_1);   // vanilla: also opens F3
                        f3Tap(c);                      // close it again
                        log("pinned fps: f3open=" + dbg.isF3Enabled() + " pieFlag="
                                + ((com.eyad.cleanmirror.mixin.DebugHudAccessor) c.getDebugHud()).cleanmirror$renderingChartVisible());
                    }
                    case 125 -> capture(c, "14_reuse_pinned_line_pie");
                    case 130 -> {
                        dbg.setEntryVisibility(fps, net.minecraft.client.gui.hud.debug.DebugHudEntryVisibility.IN_OVERLAY);
                        cfg.alwaysShowDebugScreen = false;
                    }
                    // ---- chart data while only the clean window shows F3 ----
                    case 140 -> {
                        cfg.alwaysShowDebugScreen = true;
                        f3Combo(c, GLFW.GLFW_KEY_3);   // ping chart (vanilla: also opens F3)
                        f3Tap(c);                      // close F3 on your window
                        c.getDebugHud().clear();
                        log("ping test start: f3open=" + dbg.isF3Enabled());
                    }
                    case 200 -> {
                        log("ping samples after 3s, F3 closed, always on: " + c.getDebugHud().getPingLog().getLength());
                        capture(c, "15_reuse_f3_always_ping");
                    }
                    case 205 -> {
                        f3Combo(c, GLFW.GLFW_KEY_2);   // FPS + TPS charts (also opens F3)
                        f3Tap(c);
                        c.getDebugHud().clear();
                    }
                    case 265 -> {
                        log("TPS samples after 3s, F3 closed, always on: " + c.getDebugHud().getTickNanosLog().getLength()
                                + " gpu%=" + c.getGpuUtilizationPercentage());
                        capture(c, "16_reuse_f3_always_tps");
                    }
                    case 270 -> { cfg.alwaysShowDebugScreen = false; }
                    case 275 -> c.getDebugHud().clear();
                    case 335 -> log("CONTROL (always on OFF, F3 closed) TPS samples after 3s: "
                            + c.getDebugHud().getTickNanosLog().getLength() + " gpu%=" + c.getGpuUtilizationPercentage());
                    // ---- more vanilla F3 combos ----
                    case 340 -> { f3Combo(c, GLFW.GLFW_KEY_D); log("F3+D pressed (clear chat)"); }
                    case 350 -> capture(c, "17_reuse_f3d_clear_chat");
                    case 355 -> { f3Combo(c, GLFW.GLFW_KEY_F6); log("F3+F6 -> " + (c.currentScreen == null ? "no screen" : c.currentScreen.getClass().getSimpleName())); }
                    case 385 -> capture(c, "18_reuse_f3f6_debug_options");
                    case 390 -> c.setScreen(null);
                    // ---- the settings tickbox, through the real Cloth Config screen (only if Cloth is installed) ----
                    case 395 -> openSettingsHudTab(c);
                    case 425 -> {
                        if (c.currentScreen != null) {
                            capture(c, "19_settings_vanilla_hud_tab");
                            tickAlwaysOnBoxAndSave(c);
                        }
                    }
                    case 430 -> c.setScreen(null);
                    case 440 -> {
                        cfg.alwaysShowDebugScreen = false;
                        log("done");
                        MirrorWindow.close();
                        c.scheduleStop();
                    }
                    default -> { }
                }
            }
        }
    }

    /** From the title screen: open Create World, pick Superflat, press create. */
    private static void createWorld(MinecraftClient c) {
        if (c.getOverlay() != null) return;   // still on the Mojang loading screen
        // A fresh game directory opens the one-time Accessibility screen before the title screen.
        // close() is what Escape does there: it fades out for about a second, marks the screen as
        // seen in options.txt, then goes to the title screen. Calling it again while fading is a no-op.
        if (c.currentScreen instanceof net.minecraft.client.gui.screen.AccessibilityOnboardingScreen onboarding) {
            if (!onboardingClosed) {
                onboardingClosed = true;
                log("closing first-launch Accessibility screen");
                onboarding.close();
            }
            return;
        }
        if (c.currentScreen instanceof net.minecraft.client.gui.screen.TitleScreen && menuTicks == 10) {
            try { Files.createDirectories(OUT); } catch (IOException e) { throw new UncheckedIOException(e); }
            CleanMirrorConfig.get().fpsCap = 0;
            openAndPlaceWindows(c);
        }
        if (c.currentScreen instanceof net.minecraft.client.gui.screen.TitleScreen && menuTicks == 40) capture(c, "01_title");
        if (c.currentScreen instanceof net.minecraft.client.gui.screen.TitleScreen && !createRequested && ++menuTicks > 50) {
            createRequested = true;
            log("opening Create World");
            net.minecraft.client.gui.screen.world.CreateWorldScreen.show(c, () -> c.setScreen(new net.minecraft.client.gui.screen.TitleScreen()));
        } else if (c.currentScreen instanceof net.minecraft.client.gui.screen.world.CreateWorldScreen screen && !createPressed) {
            createPressed = true;
            var creator = screen.getWorldCreator();
            creator.setWorldName("Autopilot");
            creator.getNormalWorldTypes().stream()
                    .filter(t -> t.preset().matchesKey(net.minecraft.world.gen.WorldPresets.FLAT))
                    .findFirst().ifPresent(creator::setWorldType);
            log("creating superflat world");
            ((com.eyad.cleanmirror.test.mixin.CreateWorldScreenInvoker) screen).autopilot$createLevel();
        }
    }

    private static void command(MinecraftClient c, String cmd) {
        IntegratedServer server = c.getServer();
        if (server == null) return;
        server.execute(() -> server.getCommandManager().parseAndExecute(server.getCommandSource(), cmd));
    }

    /**
     * Your window top-left, the clean window under it (854x480 each, as on the test display).
     * If the screen is too short for that (a 1440x900 MacBook), the clean window goes beside yours
     * instead, sized to fit, so the screen captures show both windows whole.
     */
    private static void openAndPlaceWindows(MinecraftClient c) {
        CleanMirrorConfig cfg = CleanMirrorConfig.get();
        int[] ax = new int[1], ay = new int[1], aw = new int[1], ah = new int[1];
        GLFW.glfwGetMonitorWorkarea(GLFW.glfwGetPrimaryMonitor(), ax, ay, aw, ah);
        int mainW = 854, cleanX, cleanY;
        if (ah[0] <= 0 || ay[0] + ah[0] >= 560 + 480) {
            cfg.windowWidth = 854;
            cfg.windowHeight = 480;
            cleanX = 0;
            cleanY = 560;
            GLFW.glfwSetWindowPos(c.getWindow().getHandle(), 0, 0);
        } else {
            int top = ay[0] + 30;   // below the menu bar, with room for the title bar
            cfg.windowWidth = Math.max(320, Math.min(854, aw[0] - mainW - 10));
            cfg.windowHeight = Math.max(240, cfg.windowWidth * 9 / 16);
            cleanX = ax[0] + mainW + 10;
            cleanY = top;
            GLFW.glfwSetWindowPos(c.getWindow().getHandle(), ax[0], top);
        }
        MirrorWindow.open();
        if (MirrorWindow.isOpen()) GLFW.glfwSetWindowPos(MirrorWindow.handle(), cleanX, cleanY);
        log("work area " + aw[0] + "x" + ah[0] + ", clean window " + cfg.windowWidth + "x" + cfg.windowHeight
                + " at " + cleanX + "," + cleanY);
    }

    private static void capture(MinecraftClient c, String name) {
        log("capture " + name + " fps=" + c.getCurrentFps());
        if (MirrorWindow.framebuffer() != null && MirrorWindow.framebuffer().get() != null) {
            ScreenshotRecorder.takeScreenshot(MirrorWindow.framebuffer().get(), img -> {
                try (img) { img.writeTo(OUT.resolve(name + "_clean.png")); }
                catch (IOException e) { throw new UncheckedIOException(e); }
            });
        }
        try {
            String file = OUT.resolve(name + "_screen.png").toString();
            boolean mac = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac");
            // macOS has no X11 "import"; screencapture grabs the main display, where both windows sit.
            List<String> cmd = mac ? List.of("screencapture", "-x", "-m", file)
                                   : List.of("import", "-window", "root", file);
            new ProcessBuilder(cmd).inheritIO().start().waitFor();
        } catch (Exception e) {
            log("screen capture failed: " + e);
        }
    }

    /** Opens CleanMirror's settings (Cloth Config) on the Vanilla HUD tab. Skipped when Cloth isn't installed. */
    private static void openSettingsHudTab(MinecraftClient c) {
        if (!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("cloth-config")) {
            log("settings screen: Cloth Config not installed, skipped");
            return;
        }
        try {
            var create = Class.forName("com.eyad.cleanmirror.config.ClothConfigScreen")
                    .getDeclaredMethod("create", net.minecraft.client.gui.screen.Screen.class);
            create.setAccessible(true);
            var screen = (net.minecraft.client.gui.screen.Screen) create.invoke(null, (Object) null);
            // Tabs: Mode, Window, Nametags, Vanilla HUD, Mods, Menus
            screen.getClass().getField("selectedCategoryIndex").setInt(screen, 3);
            c.setScreen(screen);
            log("settings screen opened: " + screen.getClass().getName());
        } catch (Throwable t) {
            log("settings screen failed: " + t);
        }
    }

    /** Ticks "F3 always on (clean window)" in the open settings screen and presses save, like a player would. */
    private static void tickAlwaysOnBoxAndSave(MinecraftClient c) {
        try {
            Object screen = c.currentScreen;
            String wanted = net.minecraft.text.Text.translatable("cleanmirror.o.debugalways").getString();
            var entries = (java.util.Map<?, ?>) screen.getClass().getMethod("getCategorizedEntries").invoke(screen);
            boolean found = false;
            for (Object list : entries.values()) {
                for (Object entry : (List<?>) list) {
                    var name = (net.minecraft.text.Text) entry.getClass().getMethod("getFieldName").invoke(entry);
                    if (!wanted.equals(name.getString())) continue;
                    found = true;
                    java.lang.reflect.Field f = null;   // Cloth builds the entry as a subclass
                    for (Class<?> k = entry.getClass(); k != null && f == null; k = k.getSuperclass()) {
                        try { f = k.getDeclaredField("bool"); } catch (NoSuchFieldException ignored) { }
                    }
                    if (f == null) throw new NoSuchFieldException("bool");
                    f.setAccessible(true);
                    ((java.util.concurrent.atomic.AtomicBoolean) f.get(entry)).set(true);
                }
            }
            CleanMirrorConfig.get().alwaysShowDebugScreen = false;
            screen.getClass().getMethod("saveAll", boolean.class).invoke(screen, false);
            log("settings tickbox found=" + found + " -> after save alwaysShowDebugScreen=" + CleanMirrorConfig.get().alwaysShowDebugScreen);
        } catch (Throwable t) {
            log("settings tickbox test failed: " + t);
        }
    }

    private static void key(MinecraftClient c, int key, int action) {
        ((com.eyad.cleanmirror.test.mixin.KeyboardInvoker) c.keyboard)
                .autopilot$onKey(c.getWindow().getHandle(), action, new net.minecraft.client.input.KeyInput(key, 0, 0));
    }

    /** Hold F3, press and release a key, release F3 - the way a player does F3+B. */
    private static void f3Combo(MinecraftClient c, int k) {
        key(c, GLFW.GLFW_KEY_F3, GLFW.GLFW_PRESS);
        key(c, k, GLFW.GLFW_PRESS);
        key(c, k, GLFW.GLFW_RELEASE);
        key(c, GLFW.GLFW_KEY_F3, GLFW.GLFW_RELEASE);
    }

    /** Tap F3 on its own: opens / closes the F3 screen. */
    private static void f3Tap(MinecraftClient c) {
        key(c, GLFW.GLFW_KEY_F3, GLFW.GLFW_PRESS);
        key(c, GLFW.GLFW_KEY_F3, GLFW.GLFW_RELEASE);
    }

    private static String f(double d) { return String.format(Locale.ROOT, "%.2f", d); }

    private static void log(String s) { System.out.println("[CleanMirrorAutopilot] " + s); }
}
