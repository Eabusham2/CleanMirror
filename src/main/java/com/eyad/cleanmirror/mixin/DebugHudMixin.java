package com.eyad.cleanmirror.mixin;

import com.eyad.cleanmirror.render.F3Sync;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.DebugHud;
import net.minecraft.client.gui.hud.debug.chart.PieChart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * While the clean window shows F3 on its own, the pie chart's profiler keeps running for it. Your
 * window then still draws the pie chart only when vanilla would (F3 open and F3+1 on).
 */
@Mixin(DebugHud.class)
public abstract class DebugHudMixin {

    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/hud/debug/chart/PieChart;render(Lnet/minecraft/client/gui/DrawContext;)V"),
            require = 0)
    private void cleanmirror$pieOnlyWhereVanillaWould(PieChart pie, DrawContext ctx, Operation<Void> original) {
        if (!F3Sync.forcing && F3Sync.enabled() && !((DebugHud) (Object) this).shouldShowRenderingChart()) return;
        original.call(pie, ctx);
    }
}
