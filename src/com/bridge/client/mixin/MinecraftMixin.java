package com.bridge.client.mixin;

import com.bridge.client.BridgeModClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Runs the mod at the end of every client tick, so Fabric API is not needed. */
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Inject(method = "tick()V", at = @At("RETURN"))
    private void bridgeMod$endTick(CallbackInfo info) {
        BridgeModClient.onClientTick((Minecraft) (Object) this);
    }
}
