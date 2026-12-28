package io.redspace.irons_artifice.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

public class CasingParticle extends SingleQuadParticle {
    private static final float TEXEL_SIZE = 0.05f;
    private static final int SPRITE_TEXELS = 8;
    private static final int FRAMES_PER_TURN = 8;
    private static final int FRAMES_PER_HALF_TURN = FRAMES_PER_TURN / 2;
    private static final double COLLISION_TOLERANCE = 1.0E-5;
    private static final int LIFETIME_TICKS = 200;

    private final SpriteSet sprites;
    private final int spinDirection;
    private int frame;

    public CasingParticle(ClientLevel level, double x, double y, double z,
                          double xa, double ya, double za, SpriteSet sprites) {
        super(level, x, y, z, sprites.first());
        this.sprites = sprites;
        this.setParticleSpeed(xa, ya, za);
        this.setSize(TEXEL_SIZE, TEXEL_SIZE);
        this.quadSize = SPRITE_TEXELS * TEXEL_SIZE / 2;
        this.lifetime = LIFETIME_TICKS;
        this.gravity = 1;
        this.spinDirection = random.nextBoolean() ? 1 : -1;
        showFrame(random.nextInt(FRAMES_PER_TURN));
    }

    @Override
    public void tick() {
        super.tick();
        if (onGround) {
            showFrame(nearestFlatFrame());
        } else {
            showFrame(Math.floorMod(frame + spinDirection, FRAMES_PER_TURN));
        }
    }

    @Override
    public void move(double xa, double ya, double za) {
        super.move(xa, ya, za);
        // Particle freezes for good once its vertical motion is fully blocked, which would leave a casing stuck to the ceiling.
        boolean hitCeiling = ya > 0 && y - yo < ya - COLLISION_TOLERANCE;
        if (hitCeiling) {
            this.yd = 0;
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
