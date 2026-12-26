package me.myogoo.appliedterminalmodules.mixin.client;

import appeng.client.gui.AEBaseScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** AE2 15 keeps this protected. Use its own parent slot save/restore when opening the rename screen. */
@Mixin(value = AEBaseScreen.class, remap = false)
public interface AEBaseScreenInvoker {
    @Invoker("switchToScreen")
    void appliedterminalmodules$switchToScreen(AEBaseScreen<?> screen);
}
