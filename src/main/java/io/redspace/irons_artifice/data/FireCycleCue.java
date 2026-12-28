package io.redspace.irons_artifice.data;

import net.minecraft.sounds.SoundEvents;

public record FireCycleCue(float percent, FireCycleEffect effect) {
    public FireCycleCue(float percent, PlayableSound sound) {
        this(percent, new FireCycleEffect.Sound(sound));
    }

    /**
     * @deprecated silent unless the effect is a {@link FireCycleEffect.Sound}; use {@link #effect()}
     */
    @Deprecated
    public PlayableSound sound() {
        if (effect instanceof FireCycleEffect.Sound soundEffect) {
            return soundEffect.sound();
        }
        return PlayableSound.of(PlayableSound.holder(SoundEvents.EMPTY), 0f);
    }
}
