package com.example.pocketdim;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Generates Heaven and Hell the first time someone visits. */
public class Realms {
    private static void set(ServerLevel level, int x, int y, int z, Block block) {
        level.setBlock(new BlockPos(x, y, z), block.defaultBlockState(), 2);
    }

    private static void blob(ServerLevel level, int cx, int cy, int cz, int r, int h, Block block) {
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++)
                for (int y = -h; y <= 0; y++)
                    if ((x * x + z * z) / (double) (r * r) + (y * y) / (double) (h * h + 1) <= 1)
                        set(level, cx + x, cy + y, cz + z, block);
    }

    static void buildHeaven(ServerLevel level) {
        RandomSource random = RandomSource.create(7);
        blob(level, 0, 64, 0, 30, 5, Blocks.SNOW_BLOCK);
        for (int i = 0; i < 45; i++) { // cloud banks
            double a = random.nextDouble() * Math.PI * 2, d = 27 + random.nextInt(28);
            blob(level, (int) (Math.cos(a) * d), 59 + random.nextInt(8), (int) (Math.sin(a) * d),
                    4 + random.nextInt(5), 3, Blocks.WHITE_WOOL);
        }
        for (int z = 1; z <= 22; z++) // golden road
            for (int x = -2; x <= 2; x++)
                set(level, x, 64, z, Math.abs(x) == 2 ? Blocks.GOLD_BLOCK : Blocks.SMOOTH_QUARTZ);
        for (int z = 5; z <= 23; z += 6) { // pillars
            for (int x : new int[]{-5, 5}) {
                for (int y = 65; y <= 72; y++) set(level, x, y, z, Blocks.QUARTZ_PILLAR);
                set(level, x, 73, z, Blocks.SEA_LANTERN);
            }
        }
        for (int x = -5; x <= 5; x++) { // the gate and throne platform
            set(level, x, 74, 23, Blocks.GOLD_BLOCK);
            for (int z = 22; z <= 27; z++) set(level, x, 64, z, Blocks.GOLD_BLOCK);
        }
        for (int y = 65; y <= 70; y++)
            for (int x = -2; x <= 2; x++)
                if (y == 65 || Math.abs(x) == 2) set(level, x, y, 27, Blocks.GOLD_BLOCK);
        set(level, 0, 71, 27, Blocks.BEACON);
    }

    static void buildHell(ServerLevel level) {
        RandomSource random = RandomSource.create(13);
        blob(level, 0, 64, 0, 40, 10, Blocks.NETHERRACK);
        for (int i = 0; i < 16; i++) { // lava pools
            double a = random.nextDouble() * Math.PI * 2, d = 10 + random.nextInt(24);
            int cx = (int) (Math.cos(a) * d), cz = (int) (Math.sin(a) * d), r = 2 + random.nextInt(3);
            blob(level, cx, 63, cz, r + 1, 2, Blocks.BLACKSTONE);
            for (int x = -r; x <= r; x++)
                for (int z = -r; z <= r; z++)
                    if (x * x + z * z <= r * r) {
                        set(level, cx + x, 64, cz + z, Blocks.AIR);
                        set(level, cx + x, 63, cz + z, Blocks.LAVA);
                    }
        }
        for (int i = 0; i < 40; i++) { // jagged spires, some burning
            double a = random.nextDouble() * Math.PI * 2, d = 9 + random.nextInt(29);
            int cx = (int) (Math.cos(a) * d), cz = (int) (Math.sin(a) * d), h = 4 + random.nextInt(14);
            for (int y = 0; y < h; y++) {
                set(level, cx, 65 + y, cz, Blocks.BLACKSTONE);
                if (y < h / 2) {
                    set(level, cx + 1, 65 + y, cz, Blocks.BASALT);
                    set(level, cx, 65 + y, cz + 1, Blocks.BASALT);
                }
            }
            if (i % 3 == 0) {
                set(level, cx, 65 + h, cz, Blocks.NETHERRACK);
                set(level, cx, 66 + h, cz, Blocks.FIRE);
            }
        }
        blob(level, 0, 64, 0, 6, 1, Blocks.POLISHED_BLACKSTONE_BRICKS); // safe landing
    }
}
