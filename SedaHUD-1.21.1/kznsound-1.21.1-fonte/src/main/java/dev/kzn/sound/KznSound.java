package dev.kzn.sound;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.server.network.ServerPlayerEntity;
import java.util.*;

/** Lado comum: o servidor guarda o visual de cada jogador e repassa aos outros. */
public class KznSound implements ModInitializer {
    private static final Map<UUID, Look> LOOKS = new HashMap<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(Look.ID, Look.CODEC);
        PayloadTypeRegistry.playS2C().register(Look.ID, Look.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(Look.ID, (payload, context) -> {
            ServerPlayerEntity sender = context.player();
            // o UUID vem do servidor, para ninguém alterar o visual de outro jogador
            Look look = new Look(sender.getUuid(), payload.pet(), payload.cosmetics());
            LOOKS.put(look.uuid(), look);
            for (ServerPlayerEntity p : PlayerLookup.all(sender.getServer())) send(p, look);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, tx, server) ->
                LOOKS.values().forEach(l -> send(handler.player, l)));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                LOOKS.remove(handler.player.getUuid()));
    }

    private static void send(ServerPlayerEntity p, Look look) {
        if (ServerPlayNetworking.canSend(p, Look.ID)) ServerPlayNetworking.send(p, look);
    }
}
