package jogo.voxel.generation;

import jogo.voxel.VoxelPalette;
import jogo.voxel.VoxelWorld;

/**
 * Constrói uma casa pequena, paredes e telhado de madeira, chão de pedra (7x6)
 */
public final class HouseBuilder {

    public static final int WIDTH = 7;
    public static final int DEPTH = 6;
    private static final int INNER_HEIGHT = 3;
    private static final int CLEAR_HEIGHT = 8;

    private HouseBuilder() {}

    public static int doorX(int x0) {
        return x0 + WIDTH / 2;
    }

    /** Constrói a casa com o canto mínimo em (x0, z0) e devolve o Y do chão (bloco de pedra). */
    public static int build(VoxelWorld vw, int x0, int z0) {
        int doorX = doorX(x0);
        int frontZ = z0 + DEPTH - 1;
        int floorY = surfaceY(vw, doorX, frontZ + 1);   // nível do terreno logo à frente da porta

        // 1) Limpar árvores à volta e terreno
        for (int x = x0 - 1; x <= x0 + WIDTH; x++) {
            for (int z = z0 - 1; z <= z0 + DEPTH + 1; z++) {
                boolean inside = x >= x0 && x < x0 + WIDTH && z >= z0 && z < z0 + DEPTH;
                for (int y = floorY + 1; y <= floorY + CLEAR_HEIGHT; y++) {
                    byte id = vw.getBlock(x, y, z);
                    if (inside || id == VoxelPalette.WOOD_ID || id == VoxelPalette.LEAVES_ID) {
                        vw.setBlock(x, y, z, VoxelPalette.AIR_ID);
                    }
                }
            }
        }

        // 2) Aterrar por baixo e poe chao de pedra
        for (int x = x0; x < x0 + WIDTH; x++) {
            for (int z = z0; z < z0 + DEPTH; z++) {
                for (int y = surfaceY(vw, x, z) + 1; y < floorY; y++) {
                    vw.setBlock(x, y, z, VoxelPalette.DIRT_ID);
                }
                vw.setBlock(x, floorY, z, VoxelPalette.STONE_ID);
            }
        }

        // 3) Paredes
        for (int x = x0; x < x0 + WIDTH; x++) {
            for (int z = z0; z < z0 + DEPTH; z++) {
                boolean wall = x == x0 || x == x0 + WIDTH - 1 || z == z0 || z == frontZ;
                if (!wall) continue;
                for (int y = floorY + 1; y <= floorY + INNER_HEIGHT; y++) {
                    vw.setBlock(x, y, z, VoxelPalette.WOOD_ID);
                }
            }
        }

        // 4) Porta (1x2) e janelas nas paredes laterais
        vw.setBlock(doorX, floorY + 1, frontZ, VoxelPalette.AIR_ID);
        vw.setBlock(doorX, floorY + 2, frontZ, VoxelPalette.AIR_ID);
        int windowZ = z0 + DEPTH / 2;
        vw.setBlock(x0, floorY + 2, windowZ, VoxelPalette.AIR_ID);
        vw.setBlock(x0 + WIDTH - 1, floorY + 2, windowZ, VoxelPalette.AIR_ID);

        // 5) Telhado
        for (int x = x0; x < x0 + WIDTH; x++) {
            for (int z = z0; z < z0 + DEPTH; z++) {
                vw.setBlock(x, floorY + INNER_HEIGHT + 1, z, VoxelPalette.WOOD_ID);
            }
        }
        return floorY;
    }

    /** Y do bloco de terreno (ignora troncos e folhas de árvores). */
    private static int surfaceY(VoxelWorld vw, int x, int z) {
        int top = Math.max(vw.getTopSolidY(x, z), 0);
        for (int y = top; y >= 0; y--) {
            byte id = vw.getBlock(x, y, z);
            if (id == VoxelPalette.GRASS_ID || id == VoxelPalette.DIRT_ID
                    || id == VoxelPalette.STONE_ID || id == VoxelPalette.SAND_ID) {
                return y;
            }
        }
        return top;
    }
}