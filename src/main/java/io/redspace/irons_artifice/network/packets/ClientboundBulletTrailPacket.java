package io.redspace.irons_artifice.network.packets;

import io.redspace.irons_artifice.IronsArtifice;
import io.redspace.irons_artifice.client.ClientHelper;
import io.redspace.irons_artifice.data.ParticleStack;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

/**
 * @param shooterId present on the segment that leaves a gun, whose muzzle clients draw the bullet's trail from
 * @param ends      whether the bullet stops or turns at {@code to}
 */
public record ClientboundBulletTrailPacket(int bulletId, Vec3 from, Vec3 to, List<ParticleOptions> particles,
                                           List<ParticleStack.ParticleAccent> accents, OptionalInt shooterId,
                                           boolean ends)
        implements CustomPacketPayload {

    public static final Type<ClientboundBulletTrailPacket> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(IronsArtifice.MODID, "bullet_trail"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ClientboundBulletTrailPacket> STREAM_CODEC =
            StreamCodec.of(ClientboundBulletTrailPacket::encode, ClientboundBulletTrailPacket::decode);

    private static void encode(RegistryFriendlyByteBuf buf, ClientboundBulletTrailPacket msg) {
        buf.writeVarInt(msg.bulletId);
        buf.writeDouble(msg.from.x);
        buf.writeDouble(msg.from.y);
        buf.writeDouble(msg.from.z);
        buf.writeDouble(msg.to.x);
        buf.writeDouble(msg.to.y);
        buf.writeDouble(msg.to.z);
        buf.writeVarInt(msg.particles.size());
        for (ParticleOptions particle : msg.particles) {
            ParticleTypes.STREAM_CODEC.encode(buf, particle);
        }
        buf.writeVarInt(msg.accents.size());
        for (ParticleStack.ParticleAccent accent : msg.accents) {
            ParticleTypes.STREAM_CODEC.encode(buf, accent.options());
            buf.writeDouble(accent.chance());
        }
        ByteBufCodecs.OPTIONAL_VAR_INT.encode(buf, msg.shooterId);
        buf.writeBoolean(msg.ends);
    }

    private static ClientboundBulletTrailPacket decode(RegistryFriendlyByteBuf buf) {
        int bulletId = buf.readVarInt();
        Vec3 from = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        Vec3 to = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        int size = buf.readVarInt();
        List<ParticleOptions> particles = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            particles.add(ParticleTypes.STREAM_CODEC.decode(buf));
        }
        size = buf.readVarInt();
        List<ParticleStack.ParticleAccent> accents = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            accents.add(new ParticleStack.ParticleAccent(
                    ParticleTypes.STREAM_CODEC.decode(buf),
                    buf.readDouble()
            ));
        }
        OptionalInt shooterId = ByteBufCodecs.OPTIONAL_VAR_INT.decode(buf);
        boolean ends = buf.readBoolean();
        return new ClientboundBulletTrailPacket(bulletId, from, to, particles, accents, shooterId, ends);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ClientboundBulletTrailPacket payload, IPayloadContext context) {
        ClientHelper.handleBulletTrail(payload);
    }
}
