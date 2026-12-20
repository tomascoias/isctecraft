package jogo.voxel.generation;

public class BiomeGenerator {

    private final long seed;

    // Distância entre os pontos da grelha de ruído.
    private static final int BIOME_SCALE = 200;

    public BiomeGenerator(long seed) {
        this.seed = seed;
    }

    public Biome getBiome(int x, int z) {

        // Encontrar a célula da grelha onde está a coordenada.
        int gridX = Math.floorDiv(x, BIOME_SCALE);
        int gridZ = Math.floorDiv(z, BIOME_SCALE);

        // Calcular a posição dentro dessa célula.
        double localX = (double) Math.floorMod(x, BIOME_SCALE) / BIOME_SCALE;
        double localZ = (double) Math.floorMod(z, BIOME_SCALE) / BIOME_SCALE;

        // Suavizar a transição entre os pontos.
        localX = smoothStep(localX);
        localZ = smoothStep(localZ);

        // Obter os valores dos quatro cantos da célula.
        double topLeft = getNoise(gridX, gridZ);
        double topRight = getNoise(gridX + 1, gridZ);
        double bottomLeft = getNoise(gridX, gridZ + 1);
        double bottomRight = getNoise(gridX + 1, gridZ + 1);

        // Interpolar horizontalmente.
        double top = lerp(topLeft, topRight, localX);
        double bottom = lerp(bottomLeft, bottomRight, localX);

        // Interpolar verticalmente.
        double noise = lerp(top, bottom, localZ);

        // Região desértica no extremo norte do mundo
        if (z >= 580) {
            return Biome.DESERT;

        }
        // Converter o valor obtido num bioma.
        if (noise > 0.30) {
            return Biome.FOREST;
        }

        if (noise < -0.25) {
            return Biome.MOUNTAINS;
        }

        if (noise >= -0.25 && noise <= 0.30) {
            return Biome.DESERT;
        }

        return Biome.PLAINS;
    }

    private double getNoise(int x, int z) {

        long value = seed;

        value ^= (long) x * 341873128712L;
        value ^= (long) z * 132897987541L;

        value = (value ^ (value >>> 30)) * 0xbf58476d1ce4e5b9L;
        value = (value ^ (value >>> 27)) * 0x94d049bb133111ebL;
        value ^= value >>> 31;

        // Converter o resultado num valor entre -1 e 1.
        return (value >>> 11) / (double) (1L << 52) - 1.0;
    }

    private double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private double smoothStep(double t) {
        return t * t * (3 - 2 * t);
    }
}