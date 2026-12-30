package dev.kzn.sound.mixin;

import dev.kzn.sound.client.Config;
import dev.kzn.sound.client.SkyDraw;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.world.World;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public class SkyMixin {
    @Inject(method = "renderSky", at = @At("HEAD"), cancellable = true)
    private void kzn$sky(Matrix4f matrix, Matrix4f projection, float delta, Camera camera,
                         boolean thickFog, Runnable fog, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Config.I.enabled || !Config.I.sky || thickFog || mc.world == null
                || mc.world.getRegistryKey() != World.OVERWORLD) return;
        SkyDraw.render(matrix);
        ci.cancel();
    }
}
