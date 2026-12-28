package io.redspace.irons_artifice.data;

public record FireCycleCue(float percent, FireCycleEffect effect) {
    public FireCycleCue(float percent, PlayableSound sound) {
        this(percent, FireCycleEffect.sound(sound));
    }
}
