package com.eyad.cleanmirror.mixin;

import com.eyad.cleanmirror.render.F3Sync;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.hud.DebugHud;
import net.minecraft.client.network.ClientDebugSubscriptionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** TPS chart (F3+2): keep receiving the server's tick times while the clean window shows F3 on its own. */
@Mixin(ClientDebugSubscriptionManager.class)
public abstract class F3TickDataMixin {

    @WrapOperation(method = "getRequestedSubscriptions", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/hud/DebugHud;shouldRenderTickCharts()Z"), require = 0)
    private boolean cleanmirror$tickTimes(DebugHud hud, Operation<Boolean> original) {
        return original.call(hud) || F3Sync.wantsTickCharts();
    }
}
