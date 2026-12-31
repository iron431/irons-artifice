package io.redspace.irons_artifice.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.ChannelFutureListener;
import io.redspace.irons_artifice.data.ShotComponents;
import io.redspace.irons_artifice.item.FireOutcome;
import io.redspace.irons_artifice.item.GunplayManager;
import io.redspace.irons_artifice.network.packets.ClientboundBulletTrailPacket;
import io.redspace.irons_artifice.registry.IronsArtificeItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.UUID;

public final class BulletTrailTests {
    private static final BlockPos SHOOTER = new BlockPos(5, 1, 1);
    private static final BlockPos WATCHER = new BlockPos(5, 1, 16);
    private static final int FLIGHT_TICKS = 20;

    /** Seeking powder slows the pellets, so that they are in flight for several ticks. */
    static void trailLeavesMuzzleOnFirstTickOnly(GameTestHelper helper) {
        LivingEntity shooter = TestFixtures.firingShooter(helper, SHOOTER,
                TestFixtures.gunWith(IronsArtificeItems.BLUNDERBUSS.get(), 1, IronsArtificeItems.SEEKING_POWDER.get()));
        int pellets = (int) TestFixtures.composedProfile(helper, shooter).value(ShotComponents.PROJECTILE_COUNT);
        TrailWatcher watcher = new TrailWatcher(helper);
        Vec3 eye = shooter.getEyePosition();
        helper.assertValueEqual(GunplayManager.tryFire(shooter, TestFixtures.FORWARD), FireOutcome.FIRED, "loaded gun fires");
        helper.startSequence()
                .thenExecuteAfter(FLIGHT_TICKS, () -> {
                    watcher.leave();
                    List<ClientboundBulletTrailPacket> first = watcher.trails.stream().filter(trail -> trail.from().equals(eye)).toList();
                    List<ClientboundBulletTrailPacket> later = watcher.trails.stream().filter(trail -> !trail.from().equals(eye)).toList();
                    helper.assertValueEqual(first.size(), pellets, "segments that start at the eye");
                    for (ClientboundBulletTrailPacket trail : first) {
                        helper.assertValueEqual(trail.shooterId(), OptionalInt.of(shooter.getId()), "shooter of a first segment");
                    }
                    helper.assertFalse(later.isEmpty(), "a pellet flew for more than one tick");
                    for (ClientboundBulletTrailPacket trail : later) {
                        helper.assertValueEqual(trail.shooterId(), OptionalInt.empty(), "shooter of a later segment");
                        helper.assertTrue(watcher.trails.stream().anyMatch(previous -> previous.bulletId() == trail.bulletId()
                                        && !previous.ends() && previous.to().equals(trail.from())),
                                "a later segment continues one that did not end the tracer");
                    }
                    helper.assertValueEqual(watcher.trails.stream().filter(ClientboundBulletTrailPacket::ends).count(), (long) pellets,
                            "segments that end a tracer");
                })
                .thenSucceed();
    }

    static void ricochetEndsTracer(GameTestHelper helper) {
        LivingEntity shooter = TestFixtures.firingShooter(helper, SHOOTER,
                TestFixtures.gunWith(IronsArtificeItems.MUSKET.get(), 1, IronsArtificeItems.TRICK_BULLET_MODIFIER.get()));
        TrailWatcher watcher = new TrailWatcher(helper);
        helper.assertValueEqual(GunplayManager.tryFire(shooter, TestFixtures.FORWARD), FireOutcome.FIRED, "loaded gun fires");
        helper.startSequence()
                .thenExecuteAfter(FLIGHT_TICKS, () -> {
                    watcher.leave();
                    helper.assertTrue(watcher.trails.stream().anyMatch(before -> before.ends()
                                    && watcher.trails.stream().anyMatch(after -> after.from().equals(before.to()))),
                            "the segment before a ricochet ends the tracer");
                })
                .thenSucceed();
    }

    static void shotFromElsewhereHasNoMuzzle(GameTestHelper helper) {
        TrailWatcher watcher = new TrailWatcher(helper);
        watcher.player.setItemSlot(EquipmentSlot.MAINHAND, TestFixtures.gunWith(IronsArtificeItems.MUSKET.get(), 1));
        Vec3 origin = helper.absoluteVec(Vec3.atCenterOf(SHOOTER));
        GunplayManager.debugFire(helper.getLevel(), watcher.player, origin, TestFixtures.FORWARD);
        helper.startSequence()
                .thenExecuteAfter(FLIGHT_TICKS, () -> {
                    watcher.leave();
                    helper.assertFalse(watcher.trails.isEmpty(), "the debug shot has a trail");
                    helper.assertValueEqual(watcher.trails.getFirst().from(), origin, "start of the first segment");
                    helper.assertValueEqual(watcher.trails.getFirst().shooterId(), OptionalInt.empty(), "shooter of the first segment");
                })
                .thenSucceed();
    }

    /** The connection of a player in the arena who never logged in. It keeps the arena's trail packets and drops all others. */
    private static final class TrailWatcher extends ServerGamePacketListenerImpl {
        private final AABB arena;
        private final List<ClientboundBulletTrailPacket> trails = new ArrayList<>();

        private TrailWatcher(GameTestHelper helper) {
            this(helper, CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "trail-watcher"), false));
        }

        private TrailWatcher(GameTestHelper helper, CommonListenerCookie cookie) {
            super(helper.getLevel().getServer(), new Connection(PacketFlow.SERVERBOUND),
                    new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), cookie.gameProfile(), cookie.clientInformation()), cookie);
            this.arena = helper.getBounds();
            player.setPos(helper.absoluteVec(Vec3.atCenterOf(WATCHER)));
            helper.getLevel().addNewPlayer(player);
            player.setGameMode(GameType.SPECTATOR);
            // The level only tracks a chunk for a player once the chunk was sent.
            chunkSender.sendNextChunks(player);
        }

        @Override
        public void send(Packet<?> packet, @Nullable ChannelFutureListener listener) {
            if (packet instanceof ClientboundCustomPayloadPacket(ClientboundBulletTrailPacket trail) && arena.contains(trail.from())) {
                trails.add(trail);
            }
        }

        private void leave() {
            player.level().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
        }
    }
}
