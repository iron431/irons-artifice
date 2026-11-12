package io.redspace.irons_artifice.data;

import io.redspace.irons_artifice.client.ClientHelper;
import io.redspace.irons_artifice.client.sounds.GunShotSoundSettings;
import io.redspace.irons_artifice.network.packets.ClientboundGunshotSoundPacket;
import io.redspace.irons_artifice.registry.IronsArtificeSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class GunShotSoundStack implements Copyable<GunShotSoundStack> {
    GunShotSoundSettings baseSound;
    GunShotSoundSettings echoSound;
    PlayableSound dryFireSound;
    private final Set<PlayableSound> accents = new HashSet<>();

    public GunShotSoundStack(GunShotSoundSettings baseSound, GunShotSoundSettings echoSound, PlayableSound dryFireSound) {
        this.baseSound = baseSound;
        this.dryFireSound = dryFireSound;
        this.echoSound = echoSound;
    }

    public GunShotSoundStack(GunShotSoundSettings baseSound, PlayableSound dryFireSound) {
        this(baseSound, new GunShotSoundSettings(IronsArtificeSounds.BULLET_ECHO_GENERIC, 0.7f, 0.9f, 64f, 128f, 192f), dryFireSound);
    }

    public void addAccent(PlayableSound options) {
        this.accents.add(options);
    }

    public void setBaseSound(GunShotSoundSettings sound) {
        this.baseSound = sound;
    }

    public GunShotSoundSettings getEchoSound() {
        return echoSound;
    }

    public GunShotSoundSettings getBaseSound() {
        return baseSound;
    }

    public void setEchoSound(GunShotSoundSettings echoSound) {
        this.echoSound = echoSound;
    }

    public PlayableSound getDryFireSound() {
        return dryFireSound;
    }

    public List<PlayableSound> getAccentSounds() {
        return List.copyOf(accents);
    }

    public void playGunShotSound(Level level, Vec3 pos, @Nullable Player predictingShooter) {
        for (PlayableSound sound : accents) {
            sound.play(level, predictingShooter, pos, SoundSource.NEUTRAL);
        }
        List<GunShotSoundSettings> sounds = List.of(this.baseSound, this.echoSound);
        if (level instanceof ServerLevel serverLevel) {
            ServerPlayer excluded = predictingShooter instanceof ServerPlayer serverPlayer ? serverPlayer : null;
            PacketDistributor.sendToPlayersNear(serverLevel, excluded, pos.x, pos.y, pos.z, 12 * 16,
                    new ClientboundGunshotSoundPacket(SoundSource.NEUTRAL, pos.x, pos.y, pos.z, sounds));
        } else if (predictingShooter != null) {
            ClientHelper.playGunshotSounds(SoundSource.NEUTRAL, pos, sounds);
        }
    }

    public void playDryFireSound(Level level, Vec3 pos) {
        this.dryFireSound.play(level, pos, SoundSource.NEUTRAL);
    }

    @Override
    public GunShotSoundStack copy() {
        GunShotSoundStack copy = new GunShotSoundStack(this.baseSound, this.echoSound, this.dryFireSound);
        copy.accents.addAll(this.accents);
        return copy;
    }
}
