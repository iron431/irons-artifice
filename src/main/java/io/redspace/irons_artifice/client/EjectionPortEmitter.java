package io.redspace.irons_artifice.client;

import io.redspace.irons_artifice.IronsArtifice;
import io.redspace.irons_artifice.network.packets.ClientboundEjectionPortPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = IronsArtifice.MODID, value = Dist.CLIENT)
public final class EjectionPortEmitter {
    private static final double EJECTION_SPEED = 0.5;
    private static final float SCATTER = 0.5f;
    private static final Map<Integer, ClientboundEjectionPortPacket> PENDING = new HashMap<>();

    public static void enqueue(ClientboundEjectionPortPacket packet) {
        if (Minecraft.getInstance().level == null || Minecraft.getInstance().player == null) {
            return;
        }
        PENDING.put(packet.entityId(), packet);
    }

    public static void tryEmit(int entityId, BoneWorldPose port) {
        ClientboundEjectionPortPacket packet = PENDING.remove(entityId);
        ClientLevel level = Minecraft.getInstance().level;
        if (packet == null || level == null) {
            return;
        }
        Entity shooter = level.getEntity(entityId);
        if (shooter == null) {
            return;
        }
        Vec3 pos = port.position(0f, 0f, 0f);
        Vec3 shooterMotion = shooter.position().subtract(shooter.oldPosition());
        Vec3 motion = port.direction(1f, 0f, 0f)
                .offsetRandom(level.getRandom(), SCATTER)
                .scale(EJECTION_SPEED)
                .add(shooterMotion);
        level.addAlwaysVisibleParticle(packet.casing(), pos.x, pos.y, pos.z, motion.x, motion.y, motion.z);
    }

    @SubscribeEvent
    static void onRenderFrame(RenderFrameEvent.Post event) {
        // A casing whose gun drew no ejection port this frame is dropped.
        if (!Minecraft.getInstance().isPaused()) {
            PENDING.clear();
        }
    }
}
