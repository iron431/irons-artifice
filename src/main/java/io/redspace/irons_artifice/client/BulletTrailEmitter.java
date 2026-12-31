package io.redspace.irons_artifice.client;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import io.redspace.irons_artifice.client.particle.FairyDustParticleOption;
import io.redspace.irons_artifice.client.particle.ITrailParticle;
import io.redspace.irons_artifice.data.ParticleStack;
import io.redspace.irons_artifice.entity.Bullet;
import io.redspace.irons_artifice.network.packets.ClientboundBulletTrailPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class BulletTrailEmitter {
    private static final List<ClientboundBulletTrailPacket> PENDING = new ArrayList<>();
    // A bullet that leaves tracking range never reports its end.
    private static final Cache<Integer, Tracer> TRACERS = CacheBuilder.newBuilder().expireAfterAccess(Duration.ofSeconds(1)).build();

    public static void enqueue(ClientboundBulletTrailPacket packet) {
        if (Minecraft.getInstance().level == null) {
            return;
        }
        PENDING.add(packet);
    }

    static void emitPending(RandomSource random, Map<Integer, Vec3> muzzles) {
        for (ClientboundBulletTrailPacket packet : PENDING) {
            Tracer tracer = TRACERS.asMap().computeIfAbsent(packet.bulletId(), id -> new Tracer(muzzleOffset(packet, muzzles)));
            tracer.extend(packet, random);
            if (packet.ends()) {
                tracer.stop();
                TRACERS.invalidate(packet.bulletId());
            }
        }
        PENDING.clear();
    }

    private static Vec3 muzzleOffset(ClientboundBulletTrailPacket packet, Map<Integer, Vec3> muzzles) {
        if (packet.shooterId().isEmpty()) {
            return Vec3.ZERO;
        }
        return muzzles.getOrDefault(packet.shooterId().getAsInt(), packet.from()).subtract(packet.from());
    }

    /**
     * The trail of one bullet from the muzzle to where the bullet is now. The distance between muzzle and real path
     * shrinks evenly along it, so each segment also moves the particles before it.
     */
    private static final class Tracer {
        private final Vec3 muzzleOffset;
        private final List<TrailParticle> particles = new ArrayList<>();
        private double length;

        private record TrailParticle(Particle particle, double distance) {
        }

        private Tracer(Vec3 muzzleOffset) {
            this.muzzleOffset = muzzleOffset;
        }

        private Vec3 offsetAt(double distance, double tracerLength) {
            return muzzleOffset.scale(1 - distance / tracerLength);
        }

        private void extend(ClientboundBulletTrailPacket segment, RandomSource random) {
            double segmentLength = segment.from().distanceTo(segment.to());
            double extendedLength = length + segmentLength;
            particles.removeIf(trail -> !trail.particle().isAlive());
            for (TrailParticle trail : particles) {
                Vec3 pos = trail.particle().getPos()
                        .subtract(offsetAt(trail.distance(), length))
                        .add(offsetAt(trail.distance(), extendedLength));
                trail.particle().setPos(pos.x, pos.y, pos.z);
            }

            int steps = (int) (segmentLength * Bullet.TRAIL_DENSITY);
            Vec3 dir = segment.to().subtract(segment.from()).normalize();
            for (int i = 0; i < steps; i++) {
                float f = (i + 1.0F) / steps;
                double distance = length + segmentLength * f;
                Vec3 pos = segment.from().lerp(segment.to(), f).add(offsetAt(distance, extendedLength));
                ParticleOptions particle = segment.particles().get(i % segment.particles().size());
                if (particle.getType() instanceof ITrailParticle trailParticle) {
                    particle = trailParticle.applyTrailInterpolation(particle, (1 - f));
                }
                if (particle instanceof FairyDustParticleOption fairy) {
                    particle = new FairyDustParticleOption(fairy.getType(), fairy.getPhase(), fairy.getRadius(), dir);
                }
                add(particle, pos, dir, distance);
                for (ParticleStack.ParticleAccent accent : segment.accents()) {
                    if (random.nextDouble() < accent.chance()) {
                        add(accent.options(), pos, dir, distance);
                    }
                }
            }
            length = extendedLength;
        }

        private void add(ParticleOptions options, Vec3 pos, Vec3 dir, double distance) {
            float speed = 12 / ((float) Bullet.TRAIL_DENSITY * 15f);
            Particle particle = Minecraft.getInstance().particleEngine.createParticle(options,
                    pos.x, pos.y, pos.z,
                    dir.x * speed, dir.y * speed, dir.z * speed);
            if (particle != null) {
                particles.add(new TrailParticle(particle, distance));
            }
        }

        // Particles that keep drifting would slide along the surface the bullet hit.
        private void stop() {
            particles.forEach(trail -> trail.particle().setParticleSpeed(0, 0, 0));
        }
    }
}
