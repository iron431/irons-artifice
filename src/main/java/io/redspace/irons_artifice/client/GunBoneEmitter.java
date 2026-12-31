package io.redspace.irons_artifice.client;

import io.redspace.irons_artifice.IronsArtifice;
import io.redspace.irons_artifice.api.GunBones;
import io.redspace.irons_artifice.data.ParticleBurst;
import io.redspace.irons_artifice.network.packets.ClientboundEjectionPortPacket;
import io.redspace.irons_artifice.network.packets.ClientboundMuzzleFlashPacket;
import io.redspace.irons_artifice.network.packets.MuzzleFlashVisuals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = IronsArtifice.MODID, value = Dist.CLIENT)
public final class GunBoneEmitter {
    private static final double EJECTION_SPEED = 0.5;
    private static final float EJECTION_SCATTER = 0.5f;
    private static final Map<ShooterBone, Effect> PENDING = new HashMap<>();
    // A bullet's trail can arrive a tick after its flash, when recoil has already moved the gun.
    private static final Map<Integer, Vec3> LATEST_MUZZLES = new HashMap<>();

    private record ShooterBone(int entityId, String boneName) {
    }

    private interface Effect {
        /**
         * @param drawnBone null when the frame ended without drawing the bone
         */
        void spawn(ClientLevel level, @Nullable BoneWorldPose drawnBone);
    }

    public static void enqueueMuzzleFlash(ClientboundMuzzleFlashPacket packet) {
        enqueue(new ShooterBone(packet.entityId(), GunBones.SOCKET_MUZZLE), (level, muzzle) -> {
            Vec3 pos = muzzle == null ? packet.backupPos() : muzzle.position(0f, 0f, -packet.extraForwardOffset());
            spawnMuzzleFlash(level, packet, pos);
        });
    }

    public static void enqueueCasing(ClientboundEjectionPortPacket packet) {
        enqueue(new ShooterBone(packet.entityId(), GunBones.EJECTION_PORT), (level, port) -> {
            if (port != null) {
                spawnCasing(level, packet, port);
            }
        });
    }

    private static void enqueue(ShooterBone bone, Effect effect) {
        if (Minecraft.getInstance().level == null || Minecraft.getInstance().player == null) {
            return;
        }
        PENDING.put(bone, effect);
    }

    public static void emit(int entityId, String boneName, BoneWorldPose bone) {
        Effect effect = PENDING.remove(new ShooterBone(entityId, boneName));
        ClientLevel level = Minecraft.getInstance().level;
        if (effect != null && level != null) {
            effect.spawn(level, bone);
        }
    }

    @SubscribeEvent
    static void onRenderFrame(RenderFrameEvent.Post event) {
        if (Minecraft.getInstance().isPaused()) {
            return;
        }
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            PENDING.values().forEach(effect -> effect.spawn(level, null));
            BulletTrailEmitter.emitPending(level.getRandom(), LATEST_MUZZLES);
        }
        PENDING.clear();
    }

    @SubscribeEvent
    static void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            LATEST_MUZZLES.remove(event.getEntity().getId());
        }
    }

    private static void spawnCasing(ClientLevel level, ClientboundEjectionPortPacket packet, BoneWorldPose port) {
        Entity shooter = level.getEntity(packet.entityId());
        if (shooter == null) {
            return;
        }
        Vec3 pos = port.position(0f, 0f, 0f);
        Vec3 shooterMotion = shooter.position().subtract(shooter.oldPosition());
        Vec3 motion = port.direction(1f, 0f, 0f)
                .offsetRandom(level.getRandom(), EJECTION_SCATTER)
                .scale(EJECTION_SPEED)
                .add(shooterMotion);
        level.addAlwaysVisibleParticle(packet.casing(), pos.x, pos.y, pos.z, motion.x, motion.y, motion.z);
    }

    private static void spawnMuzzleFlash(ClientLevel level, ClientboundMuzzleFlashPacket packet, Vec3 pos) {
        LATEST_MUZZLES.put(packet.entityId(), pos);
        MuzzleFlashVisuals visuals = packet.visuals();
        if (level.isFluidAtPosition(BlockPos.containing(pos), s -> s.is(FluidTags.WATER))
                && !visuals.underwaterBursts().isEmpty()) {
            for (ParticleBurst burst : visuals.underwaterBursts()) {
                spawnBurst(level, burst, pos);
            }
            return;
        }
        visuals.flash().ifPresent(flash -> {
            Vec3 random = new Vec3(level.getRandom().nextDouble() - 0.5, level.getRandom().nextDouble() - 0.5, level.getRandom().nextDouble() - 0.5).scale(2).scale(0.02);
            Vec3 motion = packet.entityMotion().scale(0.5).add(random);
            level.addAlwaysVisibleParticle(flash, true, pos.x, pos.y, pos.z, motion.x, motion.y, motion.z);
        });
        for (ParticleBurst burst : visuals.airBursts()) {
            spawnBurst(level, burst, pos);
        }
    }

    private static void spawnBurst(ClientLevel level, ParticleBurst burst, Vec3 pos) {
        for (int i = 0; i < burst.count(); i++) {
            Vec3 motion = new Vec3(
                    level.getRandom().nextDouble() - 0.5,
                    level.getRandom().nextDouble() - 0.5,
                    level.getRandom().nextDouble() - 0.5
            ).scale(2).scale(burst.velocityScale());
            level.addAlwaysVisibleParticle(burst.particle(), burst.force(), pos.x, pos.y, pos.z, motion.x, motion.y, motion.z);
        }
    }
}
