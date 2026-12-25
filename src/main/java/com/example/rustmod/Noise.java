package com.example.rustmod;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class Noise {
    public static final int SIZE = 16 * 384 * 16;

    public static native void fillNative(double[] out, int chunkX, int chunkZ);

    /** Достаёт Rust-библиотеку из jar и загружает её. */
    public static void load() {
        String name = System.mapLibraryName("rustnoise");
        try (InputStream in = Noise.class.getResourceAsStream("/natives/" + name)) {
            if (in == null) throw new IllegalStateException("Нет библиотеки natives/" + name);
            Path tmp = Files.createTempFile("rustnoise", name);
            Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
            tmp.toFile().deleteOnExit();
            System.load(tmp.toAbsolutePath().toString());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public static void fillJava(double[] out, int chunkX, int chunkZ) {
        int i = 0;
        for (int y = 0; y < 384; y++)
            for (int z = 0; z < 16; z++)
                for (int x = 0; x < 16; x++) {
                    double sum = 0, freq = 1.0 / 64.0, amp = 1;
                    for (int o = 0; o < 4; o++) {
                        sum += amp * noise((chunkX * 16 + x) * freq, y * freq, (chunkZ * 16 + z) * freq);
                        freq *= 2;
                        amp *= 0.5;
                    }
                    out[i++] = sum;
                }
    }

    private static double hash(int x, int y, int z) {
        int h = (x * 374761393) ^ (y * 668265263) ^ (z * 1274126177);
        h = (h ^ (h >>> 13)) * 1103515245;
        return (h & 0x7fffffff) / 2147483647.0;
    }

    private static double lerp(double t, double a, double b) { return a + t * (b - a); }

    private static double s(double t) { return t * t * (3 - 2 * t); }

    private static double noise(double x, double y, double z) {
        double xf = Math.floor(x), yf = Math.floor(y), zf = Math.floor(z);
        int xi = (int) xf, yi = (int) yf, zi = (int) zf;
        double u = s(x - xf), v = s(y - yf), w = s(z - zf);
        return lerp(w,
            lerp(v, lerp(u, hash(xi, yi, zi), hash(xi + 1, yi, zi)),
                    lerp(u, hash(xi, yi + 1, zi), hash(xi + 1, yi + 1, zi))),
            lerp(v, lerp(u, hash(xi, yi, zi + 1), hash(xi + 1, yi, zi + 1)),
                    lerp(u, hash(xi, yi + 1, zi + 1), hash(xi + 1, yi + 1, zi + 1))));
    }
}
