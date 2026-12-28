package io.redspace.irons_artifice.data;

import java.util.ArrayList;
import java.util.List;

/**
 * A burst's velocity scale is its speed along the ejection port bone, in blocks per tick.
 */
public class EjectionPortParticleStack implements Copyable<EjectionPortParticleStack> {
    private final List<ParticleBurst> bursts = new ArrayList<>();

    public static EjectionPortParticleStack of(ParticleBurst... bursts) {
        EjectionPortParticleStack stack = new EjectionPortParticleStack();
        stack.bursts.addAll(List.of(bursts));
        return stack;
    }

    public void add(ParticleBurst burst) {
        this.bursts.add(burst);
    }

    public List<ParticleBurst> bursts() {
        return List.copyOf(bursts);
    }

    @Override
    public EjectionPortParticleStack copy() {
        EjectionPortParticleStack copy = new EjectionPortParticleStack();
        copy.bursts.addAll(this.bursts);
        return copy;
    }
}
