package dev.sedahud;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import org.lwjgl.glfw.GLFW;

public class SedaHud implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Config.load();
        HitEffects.register();
        Draw.use(null);
        KeyBinding open = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Editar Seda HUD", GLFW.GLFW_KEY_RIGHT_SHIFT, "Seda HUD"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Pickups.tick(mc);
            while (open.wasPressed()) mc.setScreen(new EditScreen());
        });
        HudRenderCallback.EVENT.register((ctx, tick) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.options.hudHidden || mc.getDebugHud().shouldShowDebugHud()) return;
            if (mc.currentScreen instanceof EditScreen) return;
            Widgets.render(ctx);
        });
    }
}
