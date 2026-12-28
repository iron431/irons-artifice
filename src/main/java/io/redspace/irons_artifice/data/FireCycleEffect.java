package io.redspace.irons_artifice.data;

import io.redspace.irons_artifice.network.packets.ClientboundEjectionPortPacket;
import io.redspace.irons_artifice.network.packets.ClientboundLocalSoundPacket;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.function.Supplier;

public interface FireCycleEffect {
    void play(ServerLevel level, LivingEntity shooter, float pitchMultiplier);

    record Sound(PlayableSound sound) implements FireCycleEffect {
        @Override
        public void play(ServerLevel level, LivingEntity shooter, float pitchMultiplier) {
            var adjustedSound = new PlayableSound(sound.soundEventHolder(), sound.volume(), sound.minPitch() * pitchMultiplier, sound.maxPitch() * pitchMultiplier);
            level.playSound(shooter, shooter.getX(), shooter.getY(), shooter.getZ(), adjustedSound.soundEventHolder().value(), SoundSource.PLAYERS, adjustedSound.volume(), adjustedSound.samplePitch(shooter.getRandom()));
            if (shooter instanceof ServerPlayer serverPlayer) {
                PacketDistributor.sendToPlayer(serverPlayer, new ClientboundLocalSoundPacket(SoundSource.PLAYERS, adjustedSound));
            }
        }
    }

    static FireCycleEffect ejectCasing(Supplier<? extends ParticleOptions> casing) {
        return (level, shooter, pitchMultiplier) ->
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(shooter, new ClientboundEjectionPortPacket(casing.get(), shooter.getId()));
    }
}
