package com.eyad.cleanmirror.mixin;

import com.eyad.cleanmirror.render.F3Sync;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.hud.DebugHud;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Ping chart (F3+3): keep measuring ping while the clean window shows F3 on its own. */
@Mixin(ClientPlayNetworkHandler.class)
public abstract class F3NetworkDataMixin {

    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/hud/DebugHud;shouldShowPacketSizeAndPingCharts()Z"), require = 0)
    private boolean cleanmirror$ping(DebugHud hud, Operation<Boolean> original) {
        return original.call(hud) || F3Sync.wantsNetworkCharts();
    }
}
