package com.eyad.cleanmirror.mixin;

import com.eyad.cleanmirror.render.F3Sync;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.DebugHud;
import net.minecraft.client.gui.hud.debug.DebugHudProfile;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Vanilla only measures what the F3 charts show while F3 is open. When the clean window shows F3
 * on its own (F3Sync), keep measuring: the pie chart's profiler, the GPU timer, and the looked-at
 * chunk. None of these change what your own window draws.
 */
@Mixin(MinecraftClient.class)
public abstract class F3DataMixin {

    /** Pie chart (F3+1): profile the frame. */
    @WrapOperation(method = "run", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/hud/DebugHud;shouldShowRenderingChart()Z"), require = 0)
    private boolean cleanmirror$profileForPie(DebugHud hud, Operation<Boolean> original) {
        return original.call(hud) || F3Sync.wantsPieChart();
    }

    /** "GPU: n%" line: keep the GPU timer running. */
    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/hud/debug/DebugHudProfile;isEntryVisible(Lnet/minecraft/util/Identifier;)Z"), require = 0)
    private boolean cleanmirror$gpuTimer(DebugHudProfile profile, Identifier id, Operation<Boolean> original) {
        return original.call(profile, id) || F3Sync.wantsEntry(id);
    }

    /** Biome / light / heightmap lines: don't throw away the cached chunk every tick. */
    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/hud/DebugHud;shouldShowDebugHud()Z"), require = 0)
    private boolean cleanmirror$keepChunk(DebugHud hud, Operation<Boolean> original) {
        return original.call(hud) || F3Sync.collecting();
    }
}
