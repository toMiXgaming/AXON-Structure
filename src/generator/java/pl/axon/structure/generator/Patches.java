package pl.axon.structure.generator;

import java.util.Random;

/**
 * Gładki szum 2D do kładzenia materiałów płatami (plama żwiru, plama ziemi) zamiast losowania każdego bloku
 * osobno, co z bliska daje szachownicę. Dwie oktawy: duże płaty o boku ok. {@code cell} i drobniejsze brzegi.
 */
final class Patches {
    private final long seed;
    private final int cell;

    Patches(Random rnd, int cell) {
        this.seed = rnd.nextLong();
        this.cell = Math.max(2, cell);
    }

    /** Wartość 0..1 w punkcie (x, z), zmienia się płynnie co kilka bloków. */
    double at(int x, int z) {
        return 0.7 * octave(x, z, cell, seed) + 0.3 * octave(x, z, Math.max(2, cell / 2), seed * 31 + 7);
    }

    /** Materiał z listy progów: {@code pick(x, z, 0.4, "gravel", 0.7, "coarse_dirt", "dirt")}. */
    String pick(int x, int z, Object... thresholdsAndMaterials) {
        double v = at(x, z);
        int i = 0;
        while (i + 1 < thresholdsAndMaterials.length) {
            if (v < (Double) thresholdsAndMaterials[i]) {
                return (String) thresholdsAndMaterials[i + 1];
            }
            i += 2;
        }
        return (String) thresholdsAndMaterials[thresholdsAndMaterials.length - 1];
    }

    private static double octave(int x, int z, int size, long seed) {
        int gx = Math.floorDiv(x, size);
        int gz = Math.floorDiv(z, size);
        double fx = smooth((x - gx * (double) size) / size);
        double fz = smooth((z - gz * (double) size) / size);
        double a = hash(gx, gz, seed);
        double b = hash(gx + 1, gz, seed);
        double c = hash(gx, gz + 1, seed);
        double d = hash(gx + 1, gz + 1, seed);
        return (a + (b - a) * fx) + ((c + (d - c) * fx) - (a + (b - a) * fx)) * fz;
    }

    private static double smooth(double t) {
        return t * t * (3 - 2 * t);
    }

    private static double hash(int x, int z, long seed) {
        long v = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL);
        v ^= v >>> 33;
        v *= 0xFF51AFD7ED558CCDL;
        v ^= v >>> 33;
        v *= 0xC4CEB9FE1A85EC53L;
        v ^= v >>> 33;
        return (v >>> 11) * 0x1.0p-53;
    }
}
