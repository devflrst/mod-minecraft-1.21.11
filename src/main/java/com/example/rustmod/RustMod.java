package com.example.rustmod;

import java.util.Arrays;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public class RustMod implements ModInitializer {
    @Override
    public void onInitialize() {
        Noise.load();
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) ->
            dispatcher.register(Commands.literal("rustbench").executes(ctx -> {
                String result = bench();
                ctx.getSource().sendSuccess(() -> Component.literal(result), false);
                return 1;
            })));
    }

    private static String bench() {
        double[] java = new double[Noise.SIZE];
        double[] rust = new double[Noise.SIZE];
        long javaTime = 0, rustTime = 0;
        boolean same = true;
        // первые 10 проходов — прогрев JIT, их не считаем
        for (int i = 0; i < 30; i++) {
            long a = System.nanoTime();
            Noise.fillJava(java, i, -i);
            long b = System.nanoTime();
            Noise.fillNative(rust, i, -i);
            long c = System.nanoTime();
            if (i >= 10) { javaTime += b - a; rustTime += c - b; }
            same &= Arrays.equals(java, rust);
        }
        return String.format("Java: %.2f мс, Rust: %.2f мс на чанк, результаты совпадают: %s",
                javaTime / 20e6, rustTime / 20e6, same ? "да" : "НЕТ");
    }
}
