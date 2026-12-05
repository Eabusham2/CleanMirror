package com.eyad.cleanmirror.mixin;

import net.minecraft.client.gui.hud.DebugHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Which F3 charts you have toggled on (F3+1 / F3+2 / F3+3), regardless of whether F3 is open. */
@Mixin(DebugHud.class)
public interface DebugHudAccessor {
    @Accessor("renderingChartVisible") boolean cleanmirror$renderingChartVisible();
    @Accessor("renderingAndTickChartsVisible") boolean cleanmirror$renderingAndTickChartsVisible();
    @Accessor("packetSizeAndPingChartsVisible") boolean cleanmirror$packetSizeAndPingChartsVisible();
}
