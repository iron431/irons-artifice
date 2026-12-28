package io.redspace.irons_artifice.data;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public class FireCycleCueStack {
    public static final FireCycleCueStack EMPTY = new FireCycleCueStack(List.of());

    private final List<FireCycleCue> cues;

    private FireCycleCueStack(List<FireCycleCue> cues) {
        this.cues = List.copyOf(cues);
    }

    public static FireCycleCueStack of(FireCycleCue... cues) {
        List<FireCycleCue> sorted = Arrays.stream(cues)
                .sorted(Comparator.comparingDouble(FireCycleCue::percent))
                .toList();
        return new FireCycleCueStack(sorted);
    }

    public int size() {
        return cues.size();
    }

    public boolean isEmpty() {
        return cues.isEmpty();
    }

    public FireCycleCue get(int index) {
        return cues.get(index);
    }

    /**
     * Plays any cues crossed while advancing to {@code percent}, starting at {@code cueIndex}.
     *
     * @return the next cue index to fire
     */
    public int playDueCues(LivingEntity shooter, float percent, int cueIndex, float pitchMultiplier) {
        while (cueIndex < cues.size() && percent >= cues.get(cueIndex).percent()) {
            if (shooter.level() instanceof ServerLevel level) {
                cues.get(cueIndex).effect().play(level, shooter, pitchMultiplier);
            }
            cueIndex++;
        }
        return cueIndex;
    }
}
