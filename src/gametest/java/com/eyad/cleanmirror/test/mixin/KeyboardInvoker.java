package com.eyad.cleanmirror.test.mixin;

import net.minecraft.client.Keyboard;
import net.minecraft.client.input.KeyInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Test only: feed key presses through the game's real key handler, exactly as GLFW would. */
@Mixin(Keyboard.class)
public interface KeyboardInvoker {
    @Invoker("onKey") void autopilot$onKey(long window, int action, KeyInput input);
}
