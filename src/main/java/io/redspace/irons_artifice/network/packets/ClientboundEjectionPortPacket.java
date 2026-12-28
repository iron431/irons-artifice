package io.redspace.irons_artifice.network.packets;

import io.redspace.irons_artifice.IronsArtifice;
import io.redspace.irons_artifice.client.ClientHelper;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ClientboundEjectionPortPacket(
        ParticleOptions casing,
        int entityId
) implements CustomPacketPayload {

    public static final Type<ClientboundEjectionPortPacket> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(IronsArtifice.MODID, "ejection_port"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ClientboundEjectionPortPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ParticleTypes.STREAM_CODEC,
                    ClientboundEjectionPortPacket::casing,
                    ByteBufCodecs.VAR_INT,
                    ClientboundEjectionPortPacket::entityId,
                    ClientboundEjectionPortPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ClientboundEjectionPortPacket payload, IPayloadContext context) {
        ClientHelper.handleEjectionPort(payload);
    }
}
