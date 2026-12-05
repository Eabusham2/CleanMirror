package com.eyad.cleanmirror.render;

import com.eyad.cleanmirror.config.CleanMirrorConfig;
import com.eyad.cleanmirror.mixin.DebugHudAccessor;
import com.eyad.cleanmirror.window.MirrorWindow;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.debug.DebugHudEntries;
import net.minecraft.util.Identifier;

/**
 * ===================== "F3 ALWAYS ON" FOR THE CLEAN WINDOW =====================
 *
 * In 1.21.11 the F3 screen is a list of entries, each set (F3+F6) to "always", "only while F3 is
 * open" or "never". When the setting is on, the clean window draws F3 as if it were open: every
 * entry you set to "always" or "only while F3 is open", in your own layout. Nothing is copied, so
 * your F3 options, your chart toggles (F3+1 / F3+2 / F3+3) and the pie chart's selected slice are
 * the very same ones your window uses. Change them anywhere and both windows follow.
 *
 * Charts need data that vanilla only collects while F3 is open (the pie chart's profiler, the TPS
 * and ping samples, the GPU timer). While the clean window is showing F3 on its own, those are
 * collected too. Your own window still only draws what it would without this mod.
 *
 * It only changes what the clean window DRAWS. F3+B hitboxes, F3+G chunk borders and the other
 * world overlays keep following your F3 options, on both windows.
 */
public final class F3Sync {

    private F3Sync() {}

    /** True only while the clean GUI is being drawn with F3 forced on. Render thread only. */
    public static boolean forcing = false;

    /** The setting is on and the clean window is open. */
    public static boolean enabled() {
        return CleanMirrorConfig.get().alwaysShowDebugScreen && MirrorWindow.isOpen();
    }

    /** F3 is closed on your window but the clean window shows it: keep collecting what F3 shows. */
    public static boolean collecting() {
        if (forcing || !enabled()) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc != null && !mc.debugHudEntryList.isF3Enabled();
    }

    public static boolean wantsPieChart() {
        return collecting() && hud().cleanmirror$renderingChartVisible();
    }

    public static boolean wantsTickCharts() {
        return collecting() && hud().cleanmirror$renderingAndTickChartsVisible();
    }

    public static boolean wantsNetworkCharts() {
        return collecting() && hud().cleanmirror$packetSizeAndPingChartsVisible();
    }

    public static boolean wantsEntry(Identifier id) {
        return collecting() && profile().cleanmirror$visibleWithF3(id);
    }

    /**
     * Whether the clean window needs the 3D F3 crosshair drawn by us: shown when F3 is open, but
     * your window (F3 closed) didn't draw it. Same conditions as vanilla otherwise.
     */
    public static boolean needsOwnCrosshair(MinecraftClient mc) {
        if (!collecting()) return false;
        return profile().cleanmirror$visibleWithF3(DebugHudEntries.THREE_DIMENSIONAL_CROSSHAIR)
                && !mc.debugHudEntryList.isEntryVisible(DebugHudEntries.THREE_DIMENSIONAL_CROSSHAIR)
                && mc.options.getPerspective().isFirstPerson()
                && !mc.options.hudHidden;
    }

    private static DebugHudAccessor hud() {
        return (DebugHudAccessor) MinecraftClient.getInstance().getDebugHud();
    }

    private static Profile profile() {
        return (Profile) MinecraftClient.getInstance().debugHudEntryList;
    }

    /** Added to the game's F3 entry list by DebugHudProfileMixin. */
    public interface Profile {
        /** Would this entry show if F3 were open? */
        boolean cleanmirror$visibleWithF3(Identifier id);
    }
}
