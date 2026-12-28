package io.redspace.irons_artifice.network.packets;

import io.redspace.irons_artifice.IronsArtifice;
import io.redspace.irons_artifice.client.ClientHelper;
import io.redspace.irons_artifice.data.ParticleBurst;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.List;

public record ClientboundEjectionPortPacket(
        List<ParticleBurst> bursts,
        int entityId
) implements CustomPacketPayload {

    public static final Type<ClientboundEjectionPortPacket> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(IronsArtifice.MODID, "ejection_port"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ClientboundEjectionPortPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ParticleBurst.STREAM_CODEC.apply(ByteBufCodecs.list()),
                    ClientboundEjectionPortPacket::bursts,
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
