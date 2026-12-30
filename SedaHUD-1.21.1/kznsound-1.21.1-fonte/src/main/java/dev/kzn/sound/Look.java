package dev.kzn.sound;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;
import java.util.UUID;

public record Look(UUID uuid, int pet, int cosmetics) implements CustomPayload {
    public static final CustomPayload.Id<Look> ID = new CustomPayload.Id<>(Identifier.of("kznsound", "look"));
    public static final PacketCodec<RegistryByteBuf, Look> CODEC = PacketCodec.tuple(
            Uuids.PACKET_CODEC, Look::uuid,
            PacketCodecs.VAR_INT, Look::pet,
            PacketCodecs.VAR_INT, Look::cosmetics,
            Look::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() { return ID; }
}
