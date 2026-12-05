package com.eyad.cleanmirror.mixin;

import com.eyad.cleanmirror.render.F3Sync;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.debug.DebugHudEntries;
import net.minecraft.client.gui.hud.debug.DebugHudEntry;
import net.minecraft.client.gui.hud.debug.DebugHudEntryVisibility;
import net.minecraft.client.gui.hud.debug.DebugHudProfile;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Lets the clean window read your F3 options "as if F3 were open" (see F3Sync). Outside the clean
 * window's F3 drawing, every method returns exactly what vanilla returns.
 */
@Mixin(DebugHudProfile.class)
public abstract class DebugHudProfileMixin implements F3Sync.Profile {

    @Shadow private Map<Identifier, DebugHudEntryVisibility> visibilityMap;
    @Shadow private long version;

    @Unique private final List<Identifier> cleanmirror$withF3 = new ArrayList<>();
    @Unique private long cleanmirror$builtVersion = Long.MIN_VALUE;
    @Unique private boolean cleanmirror$builtReduced = false;

    /** Same rule as vanilla's updateVisibleEntries(), with F3 counted as open. Rebuilt when your options change. */
    @Unique
    private List<Identifier> cleanmirror$entriesWithF3() {
        MinecraftClient mc = MinecraftClient.getInstance();
        boolean reduced = mc != null && mc.hasReducedDebugInfo();
        if (this.version != this.cleanmirror$builtVersion || reduced != this.cleanmirror$builtReduced) {
            this.cleanmirror$builtVersion = this.version;
            this.cleanmirror$builtReduced = reduced;
            this.cleanmirror$withF3.clear();
            if (this.visibilityMap != null) {
                for (Map.Entry<Identifier, DebugHudEntryVisibility> e : this.visibilityMap.entrySet()) {
                    DebugHudEntryVisibility v = e.getValue();
                    if (v == DebugHudEntryVisibility.ALWAYS_ON || v == DebugHudEntryVisibility.IN_OVERLAY) {
                        DebugHudEntry entry = DebugHudEntries.get(e.getKey());
                        if (entry != null && entry.canShow(reduced)) this.cleanmirror$withF3.add(e.getKey());
                    }
                }
            }
            this.cleanmirror$withF3.sort(Identifier::compareTo);
        }
        return this.cleanmirror$withF3;
    }

    @Override
    public boolean cleanmirror$visibleWithF3(Identifier id) {
        return this.cleanmirror$entriesWithF3().contains(id);
    }

    @ModifyReturnValue(method = "isF3Enabled", at = @At("RETURN"))
    private boolean cleanmirror$f3(boolean original) {
        return original || F3Sync.forcing;
    }

    @ModifyReturnValue(method = "getVisibleEntries", at = @At("RETURN"))
    private Collection<Identifier> cleanmirror$entries(Collection<Identifier> original) {
        return F3Sync.forcing ? this.cleanmirror$entriesWithF3() : original;
    }

    @WrapMethod(method = "isEntryVisible")
    private boolean cleanmirror$visible(Identifier id, Operation<Boolean> original) {
        return F3Sync.forcing ? this.cleanmirror$entriesWithF3().contains(id) : original.call(id);
    }
}
