package io.redspace.irons_artifice.client;

import io.redspace.irons_artifice.client.particle.FairyDustParticleOption;
import io.redspace.irons_artifice.client.particle.ITrailParticle;
import io.redspace.irons_artifice.data.ParticleStack;
import io.redspace.irons_artifice.entity.Bullet;
import io.redspace.irons_artifice.network.packets.ClientboundBulletTrailPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class BulletTrailEmitter {
    private static final List<ClientboundBulletTrailPacket> PENDING = new ArrayList<>();

    public static void enqueue(ClientboundBulletTrailPacket packet) {
        if (Minecraft.getInstance().level == null) {
            return;
        }
        PENDING.add(packet);
    }

    static void emitPending(ClientLevel level, Map<Integer, Vec3> muzzles) {
        for (ClientboundBulletTrailPacket packet : PENDING) {
            Vec3 start = packet.from();
            if (packet.shooterId().isPresent()) {
                start = muzzles.getOrDefault(packet.shooterId().getAsInt(), start);
            }
            spawn(level, packet, start);
        }
        PENDING.clear();
    }

    private static void spawn(ClientLevel level, ClientboundBulletTrailPacket msg, Vec3 start) {
        List<ParticleOptions> particles = msg.particles();
        Vec3 to = msg.to();
        int steps = (int) (start.distanceTo(to) * Bullet.TRAIL_DENSITY);
        // The bullet's own direction, because a muzzle can reach past a close hit.
        Vec3 dir = to.subtract(msg.from()).normalize();
        float speed = 12 / ((float) Bullet.TRAIL_DENSITY * 15f);
        for (int i = 0; i < steps; i++) {
            float f = (i + 1.0F) / steps;
            Vec3 pos = start.lerp(to, f);
            ParticleOptions particle = particles.get(i % particles.size());
            if (particle.getType() instanceof ITrailParticle trailParticle) {
                particle = trailParticle.applyTrailInterpolation(particle, (1 - f));
            }
            if (particle instanceof FairyDustParticleOption fairy) {
                particle = new FairyDustParticleOption(fairy.getType(), fairy.getPhase(), fairy.getRadius(), dir);
            }
            level.addAlwaysVisibleParticle(particle, true,
                    pos.x, pos.y, pos.z,
                    dir.x * speed, dir.y * speed, dir.z * speed);
            for (ParticleStack.ParticleAccent accent : msg.accents()) {
                if (level.getRandom().nextDouble() < accent.chance()) {
                    level.addAlwaysVisibleParticle(accent.options(), true,
                            pos.x, pos.y, pos.z,
                            dir.x * speed, dir.y * speed, dir.z * speed);
                }
            }
        }
    }
}
