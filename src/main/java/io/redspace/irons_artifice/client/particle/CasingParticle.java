package io.redspace.irons_artifice.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.List;

public class CasingParticle extends SingleQuadParticle {
    private static final float TEXEL_SIZE = 0.05f;
    private static final int SPRITE_TEXELS = 8;
    private static final int FRAMES_PER_TURN = 8;
    private static final int FRAMES_PER_HALF_TURN = FRAMES_PER_TURN / 2;
    private static final double GRAVITY = 0.04;
    private static final double AIR_DRAG = 0.98;
    private static final int LIFETIME_TICKS = 200;

    private final SpriteSet sprites;
    private final int spinDirection;
    private int frame;
    private boolean resting;

    public CasingParticle(ClientLevel level, double x, double y, double z,
                          double xa, double ya, double za, SpriteSet sprites) {
        super(level, x, y, z, sprites.first());
        this.sprites = sprites;
        this.setParticleSpeed(xa, ya, za);
        this.setSize(TEXEL_SIZE, TEXEL_SIZE);
        this.quadSize = SPRITE_TEXELS * TEXEL_SIZE / 2;
        this.lifetime = LIFETIME_TICKS;
        this.spinDirection = random.nextBoolean() ? 1 : -1;
        showFrame(random.nextInt(FRAMES_PER_TURN));
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
        } else if (!resting) {
            this.yd -= GRAVITY;
            Vec3 attempted = new Vec3(xd, yd, zd);
            Vec3 moved = Entity.collideBoundingBox(null, attempted, getBoundingBox(), level, List.of());
            setBoundingBox(getBoundingBox().move(moved));
            setLocationFromBoundingbox();

            boolean hitGround = moved.y != attempted.y && attempted.y < 0;
            if (hitGround) {
                resting = true;
                showFrame(nearestFlatFrame());
                return;
            }
            this.xd = moved.x == attempted.x ? xd * AIR_DRAG : 0;
            this.yd = moved.y == attempted.y ? yd * AIR_DRAG : 0;
            this.zd = moved.z == attempted.z ? zd * AIR_DRAG : 0;
            showFrame(Math.floorMod(frame + spinDirection, FRAMES_PER_TURN));
        }
    }

    private int nearestFlatFrame() {
        return Math.round((float) frame / FRAMES_PER_HALF_TURN) * FRAMES_PER_HALF_TURN % FRAMES_PER_TURN;
    }

    private void showFrame(int frame) {
        this.frame = frame;
        setSprite(sprites.get(frame, FRAMES_PER_TURN - 1));
    }

    @Override
    protected @NonNull Layer getLayer() {
        return Layer.OPAQUE;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public @Nullable Particle createParticle(SimpleParticleType options, ClientLevel level,
                                                 double x, double y, double z,
                                                 double xa, double ya, double za, RandomSource random) {
            return new CasingParticle(level, x, y, z, xa, ya, za, this.sprites);
        }
    }
}
