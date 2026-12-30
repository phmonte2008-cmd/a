package dev.kzn.sound.client;

import dev.kzn.sound.Look;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.particle.ParticleTypes;
import org.lwjgl.glfw.GLFW;

public class KznClient implements ClientModInitializer {
    private static KeyBinding key(String id, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding("key.kznsound." + id,
                InputUtil.Type.KEYSYM, code, "category.kznsound"));
    }

    @Override
    public void onInitializeClient() {
        KeyBinding menu = key("menu", GLFW.GLFW_KEY_RIGHT_SHIFT), hud = key("hud", GLFW.GLFW_KEY_H),
                play = key("play", GLFW.GLFW_KEY_UNKNOWN), next = key("next", GLFW.GLFW_KEY_UNKNOWN),
                prev = key("prev", GLFW.GLFW_KEY_UNKNOWN);

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menu.wasPressed()) mc.setScreen(new MenuScreen());
            while (hud.wasPressed()) mc.setScreen(new HudEditor());
            while (play.wasPressed()) Music.command("toggle");
            while (next.wasPressed()) Music.command("next");
            while (prev.wasPressed()) Music.command("prev");
            snow(mc);
        });
        HudRenderCallback.EVENT.register((g, tick) -> {
            if (!(MinecraftClient.getInstance().currentScreen instanceof HudEditor)) Hud.render(g, false);
        });
        WorldRenderEvents.AFTER_ENTITIES.register(Wearables::render);

        ClientPlayNetworking.registerGlobalReceiver(Look.ID, (look, context) -> Wearables.LOOKS.put(look.uuid(), look));
        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> mc.execute(KznClient::sync));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> Wearables.LOOKS.clear());

        ClientLifecycleEvents.CLIENT_STARTED.register(mc -> Music.start());
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> { Music.stop(); Config.save(); });
    }

    public static void sync() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null && ClientPlayNetworking.canSend(Look.ID))
            ClientPlayNetworking.send(new Look(mc.player.getUuid(), Config.I.pet, Config.I.cosmetics));
    }

    private static void snow(MinecraftClient mc) {
        if (!Config.I.enabled || !Config.I.snow || mc.world == null || mc.player == null || mc.isPaused()) return;
        var r = mc.world.random;
        for (int i = 0; i < 4 * (Config.I.quality + 1); i++)
            mc.world.addParticle(ParticleTypes.SNOWFLAKE, mc.player.getX() + r.nextDouble() * 24 - 12,
                    mc.player.getY() + 4 + r.nextDouble() * 6, mc.player.getZ() + r.nextDouble() * 24 - 12,
                    0, -.08, 0);
    }
}
