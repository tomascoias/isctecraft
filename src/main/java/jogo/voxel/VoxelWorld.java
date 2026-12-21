package jogo.voxel;

import com.jme3.asset.AssetManager;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.texture.Texture2D;

import jogo.util.ProcTextures;
import jogo.voxel.generation.Biome;
import jogo.voxel.generation.BiomeGenerator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Random;


public class VoxelWorld {
    private final AssetManager assetManager;
    private final int sizeX, sizeY, sizeZ;
    private final VoxelPalette palette;

    private final Node node = new Node("VoxelWorld");
    private final Map<Byte, Geometry> geoms = new HashMap<>();
    private final Map<Byte, Material> materials = new HashMap<>();
    private final Map<Byte, Material> chunkMaterialCache = new HashMap<>();

    private boolean lit = true;       // Shading: On by default
    private boolean wireframe = false; // Wireframe: Off by default
    private boolean culling = true;   // Culling: On by default
    private int groundHeight = 8; // baseline Y level
    // Seed que determina a geração do mundo
    private final long worldSeed = 12345L;
    private final BiomeGenerator biomeGenerator;

    // Parâmetros da geração do terreno
    private final double hillFrequency = 0.035;
    private final double hillAmplitude = 2.0;

    //Dimensoes do mapa
    public int getSizeX() {
        return sizeX;
    }

    public int getSizeZ() {
        return sizeZ;
    }

    // Chunked world data
    private final int chunkSize = Chunk.SIZE;
    private final int chunkCountX, chunkCountY, chunkCountZ;
    private final Chunk[][][] chunks;

    public VoxelWorld(AssetManager assetManager, int sizeX, int sizeY, int sizeZ) {
        this.assetManager = assetManager;
        this.sizeX = sizeX;
        this.sizeY = sizeY;
        this.sizeZ = sizeZ;
        this.palette = VoxelPalette.defaultPalette();
        this.biomeGenerator = new BiomeGenerator(worldSeed);
        // Remove old vox array
        // this.vox = new byte[sizeX][sizeY][sizeZ];
        this.chunkCountX = (int)Math.ceil(sizeX / (float)chunkSize);
        this.chunkCountY = (int)Math.ceil(sizeY / (float)chunkSize);
        this.chunkCountZ = (int)Math.ceil(sizeZ / (float)chunkSize);
        this.chunks = new Chunk[chunkCountX][chunkCountY][chunkCountZ];
        for (int cx = 0; cx < chunkCountX; cx++)
            for (int cy = 0; cy < chunkCountY; cy++)
                for (int cz = 0; cz < chunkCountZ; cz++)
                    chunks[cx][cy][cz] = new Chunk(cx, cy, cz);
        initMaterials();
    }

    // Helper to get chunk and local coordinates
    private Chunk getChunk(int x, int y, int z) {
        int cx = x / chunkSize;
        int cy = y / chunkSize;
        int cz = z / chunkSize;
        if (cx < 0 || cy < 0 || cz < 0 || cx >= chunkCountX || cy >= chunkCountY || cz >= chunkCountZ) return null;
        return chunks[cx][cy][cz];
    }
    private int lx(int x) { return x % chunkSize; }
    private int ly(int y) { return y % chunkSize; }
    private int lz(int z) { return z % chunkSize; }

    // Block access
    public byte getBlock(int x, int y, int z) {
        Chunk c = getChunk(x, y, z);
        if (c == null) return VoxelPalette.AIR_ID;
        return c.get(lx(x), ly(y), lz(z));
    }
    public void setBlock(int x, int y, int z, byte id) {
        Chunk c = getChunk(x, y, z);
        if (c != null) {
            c.set(lx(x), ly(y), lz(z), id);
            c.markDirty();
            // If on chunk edge, mark neighbor dirty
            if (lx(x) == 0) markNeighborChunkDirty(x-1, y, z);
            if (lx(x) == chunkSize-1) markNeighborChunkDirty(x+1, y, z);
            if (ly(y) == 0) markNeighborChunkDirty(x, y-1, z);
            if (ly(y) == chunkSize-1) markNeighborChunkDirty(x, y+1, z);
            if (lz(z) == 0) markNeighborChunkDirty(x, y, z-1);
            if (lz(z) == chunkSize-1) markNeighborChunkDirty(x, y, z+1);
        }
    }

    private void markNeighborChunkDirty(int x, int y, int z) {
        Chunk n = getChunk(x, y, z);
        if (n != null) n.markDirty();
    }

    public boolean breakAt(int x, int y, int z) {
        if (!inBounds(x,y,z)) return false;
        setBlock(x, y, z, VoxelPalette.AIR_ID);
        return true;
    }

    public Node getNode() { return node; }

    /**
     * Gera o terreno utilizando uma seed fixa.
     * A mesma seed produz sempre o mesmo terreno e as mesmas árvores.
     */
    public void generateLayers() {

        // Gerar o terreno completo
        for (int x = 0; x < sizeX; x++) {
            for (int z = 0; z < sizeZ; z++) {

                // Calcular a altura do terreno nesta posição
                int terrainHeight = getTerrainHeight(x, z);
                Biome biome = biomeGenerator.getBiome(x, z);

                // Gerar pedra nas camadas inferiores (deixando 3 camadas para terra/areia, sem vazios)
                int stoneTop = Math.max(1, terrainHeight - 3);
                for (int y = 0; y < stoneTop; y++) {
                    setBlock(x, y, z, VoxelPalette.STONE_ID);
                }
                if (biome == Biome.DESERT) {
                    // Camadas sólidas de areia até à superfície
                    for (int y = stoneTop; y <= terrainHeight; y++) {
                        setBlock(x, y, z, VoxelPalette.SAND_ID);
                    }
                } else {
                    // 3 camadas sólidas de terra por baixo da relva (evita buracos ocos e pedra exposta em encostas)
                    for (int y = stoneTop; y < terrainHeight; y++) {
                        setBlock(x, y, z, VoxelPalette.DIRT_ID);
                    }
                    // Relva à superfície
                    setBlock(x, terrainHeight, z, VoxelPalette.GRASS_ID);
                }
            }
        }

        // Gerar árvores depois de construir o terreno
        generateTrees();
        generateCactos();
    }

    /**
     * Calcula a altura do terreno através de funções matemáticas.
     * Os valores dependem da posição e da seed.
     */
    private int getTerrainHeight(int x, int z) {

        // Calcular a altura natural, sem considerar o deserto.
        Biome naturalBiome = biomeGenerator.getNaturalBiome(x, z);

        double offsetX = (worldSeed % 10000) * 0.001;
        double offsetZ = ((worldSeed / 10000) % 10000) * 0.001;

        double variation =
                Math.sin((x + offsetX) * hillFrequency) * hillAmplitude
                        + Math.cos((z + offsetZ) * hillFrequency) * hillAmplitude
                        + Math.sin((x + z + offsetX + offsetZ) * 0.018);

        int baseHeight = groundHeight;

        switch (naturalBiome) {

            case PLAINS:
                variation *= 0.4;
                break;

            case FOREST:
                variation *= 0.8;
                baseHeight += 2;
                break;
        }

        int normalHeight = baseHeight + (int) Math.round(variation);

        // Criar dunas suaves.
        double duneVariation =
                Math.sin(x * 0.025) * 1.2
                        + Math.cos(z * 0.025) * 1.2;

        int desertHeight =
                groundHeight + (int) Math.round(duneVariation);

        // Transição entre terreno natural e deserto.
        if (z >= 540 && z < 620) {

            double transition = (z - 540.0) / 80.0;

            transition = transition * transition * (3 - 2 * transition);

            double blendedHeight =
                    normalHeight * (1.0 - transition)
                            + desertHeight * transition;

            return (int) Math.round(blendedHeight);
        }

        // Interior do deserto.
        if (z >= 620) {
            return Math.max(4, Math.min(sizeY - 7, desertHeight));
        }

        return Math.max(4, Math.min(sizeY - 7, normalHeight));
    }

    /**
     * Distribui árvores pelo bioma com diferentes probabilidades.
     */
    private void generateTrees() {

        Random random = new Random(worldSeed);

        for (int x = 4; x < sizeX - 4; x += 18) {
            for (int z = 4; z < sizeZ - 4; z += 18) {

                int treeX = x + random.nextInt(5);
                int treeZ = z + random.nextInt(5);

                Biome biome = biomeGenerator.getBiome(treeX, treeZ);

                double treeChance = 0.0;

                switch (biome) {

                    case PLAINS:
                        treeChance = 0.08;
                        break;

                    case FOREST:
                        treeChance = 0.65;
                        break;

                    case DESERT:
                        treeChance = 0.0;
                        break;
                }

                if (random.nextDouble() < treeChance) {

                    int terrainHeight = getTerrainHeight(treeX, treeZ);

                    createTree(treeX, treeZ, terrainHeight);
                }
            }
        }
    }

    /**
     * Gera cactos exclusivamente nas regiões desérticas.
     * A geração é determinística para a mesma seed.
     */
    private void generateCactos() {

        Random random = new Random(worldSeed + 54321L);

        for (int x = 4; x < sizeX - 4; x += 8) {
            for (int z = 4; z < sizeZ - 4; z += 8) {

                int cactusX = x + random.nextInt(5);
                int cactusZ = z + random.nextInt(5);

                if (biomeGenerator.getBiome(cactusX, cactusZ) != Biome.DESERT) {
                    continue;
                }

                // Probabilidade de 4% por posição candidata.
                if (random.nextDouble() < 0.04) {

                    int groundY = getTerrainHeight(cactusX, cactusZ);

                    // Cactos com 2 ou 3 blocos de altura.
                    int cactusHeight = 2 + random.nextInt(2);

                    for (int y = 1; y <= cactusHeight; y++) {
                        setBlock(
                                cactusX,
                                groundY + y,
                                cactusZ,
                                VoxelPalette.CACTUS_ID
                        );
                    }
                }
            }
        }
    }

    /**
     * Constrói uma árvore através de blocos de madeira e folhas.
     */
    private void createTree(int x, int z, int groundY) {

        // Tronco
        for (int y = 0; y < 4; y++) {
            setBlock(x, groundY + y, z, VoxelPalette.WOOD_ID);
        }

        // Copa
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = 3; dy <= 5; dy++) {

                    // Retirar os cantos da copa
                    if (Math.abs(dx) == 2 && Math.abs(dz) == 2) {
                        continue;
                    }

                    // Não substituir o tronco
                    if (dx == 0 && dz == 0 && dy < 4) {
                        continue;
                    }

                    setBlock(
                            x + dx,
                            groundY + dy,
                            z + dz,
                            VoxelPalette.LEAVES_ID
                    );
                }
            }
        }
    }

    public int getTopSolidY(int x, int z) {
        if (x < 0 || z < 0 || x >= sizeX || z >= sizeZ) return -1;
        for (int y = sizeY - 1; y >= 0; y--) {
            if (palette.get(getBlock(x, y, z)).isSolid()) return y;
        }
        return -1;
    }

    public Vector3f getRecommendedSpawn() {
        int cx = sizeX / 2;
        int cz = sizeZ / 2;
        int ty = getTopSolidY(cx, cz);
        if (ty < 0) ty = groundHeight;
        return new Vector3f(cx + 0.5f, ty + 3.0f, cz + 0.5f);
    }

    private void initMaterials() {
        // Single material for STONE blocks
        Texture2D tex = ProcTextures.checker(128, 4, ColorRGBA.Gray, ColorRGBA.DarkGray);
        materials.put(VoxelPalette.STONE_ID, makeLitTex(tex, 0.08f, 16f));
    }

    private Material makeLitTex(Texture2D tex, float spec, float shininess) {
        Material m = new Material(assetManager, "Common/MatDefs/Light/Lighting.j3md");
        m.setTexture("DiffuseMap", tex);
        m.setBoolean("UseMaterialColors", true);
        m.setColor("Diffuse", ColorRGBA.White);
        m.setColor("Specular", ColorRGBA.White.mult(spec));
        m.setFloat("Shininess", shininess);
        applyRenderFlags(m);
        return m;
    }

    private void applyRenderFlags(Material m) {
        m.getAdditionalRenderState().setFaceCullMode(culling ? RenderState.FaceCullMode.Back : RenderState.FaceCullMode.Off);
        m.getAdditionalRenderState().setWireframe(wireframe);
    }

    public void buildMeshes() {
        node.detachAllChildren();
        for (int cx = 0; cx < chunkCountX; cx++) {
            for (int cy = 0; cy < chunkCountY; cy++) {
                for (int cz = 0; cz < chunkCountZ; cz++) {
                    Chunk chunk = chunks[cx][cy][cz];
                    chunk.buildMesh(assetManager, palette, this, chunkMaterialCache);
                    node.attachChild(chunk.getNode());
                }
            }
        }
    }

    public void buildPhysics(PhysicsSpace space) {
        // Build per-chunk static rigid bodies instead of a single world body
        if (space == null) return;
        for (int cx = 0; cx < chunkCountX; cx++) {
            for (int cy = 0; cy < chunkCountY; cy++) {
                for (int cz = 0; cz < chunkCountZ; cz++) {
                    Chunk chunk = chunks[cx][cy][cz];
                    chunk.updatePhysics(space);
                }
            }
        }
    }

    public Optional<Vector3i> pickFirstSolid(Camera cam, float maxDistance) {
        // DDA grid traversal
        Vector3f origin = cam.getLocation();
        Vector3f dir = cam.getDirection().normalize();

        // start cell
        int x = (int) Math.floor(origin.x);
        int y = (int) Math.floor(origin.y);
        int z = (int) Math.floor(origin.z);

        float tMaxX, tMaxY, tMaxZ;
        float tDeltaX, tDeltaY, tDeltaZ;
        int stepX = dir.x > 0 ? 1 : -1;
        int stepY = dir.y > 0 ? 1 : -1;
        int stepZ = dir.z > 0 ? 1 : -1;

        float nextVoxelBoundaryX = x + (stepX > 0 ? 1 : 0);
        float nextVoxelBoundaryY = y + (stepY > 0 ? 1 : 0);
        float nextVoxelBoundaryZ = z + (stepZ > 0 ? 1 : 0);

        tMaxX = (dir.x != 0) ? (nextVoxelBoundaryX - origin.x) / dir.x : Float.POSITIVE_INFINITY;
        tMaxY = (dir.y != 0) ? (nextVoxelBoundaryY - origin.y) / dir.y : Float.POSITIVE_INFINITY;
        tMaxZ = (dir.z != 0) ? (nextVoxelBoundaryZ - origin.z) / dir.z : Float.POSITIVE_INFINITY;

        tDeltaX = (dir.x != 0) ? stepX / dir.x : Float.POSITIVE_INFINITY;
        tDeltaY = (dir.y != 0) ? stepY / dir.y : Float.POSITIVE_INFINITY;
        tDeltaZ = (dir.z != 0) ? stepZ / dir.z : Float.POSITIVE_INFINITY;

        float t = 0f;
        if (inBounds(x,y,z) && isSolid(x,y,z)) return Optional.of(new Vector3i(x,y,z));

        while (t <= maxDistance) {
            if (tMaxX < tMaxY) {
                if (tMaxX < tMaxZ) { x += stepX; t = tMaxX; tMaxX += tDeltaX; }
                else { z += stepZ; t = tMaxZ; tMaxZ += tDeltaZ; }
            } else {
                if (tMaxY < tMaxZ) { y += stepY; t = tMaxY; tMaxY += tDeltaY; }
                else { z += stepZ; t = tMaxZ; tMaxZ += tDeltaZ; }
            }
            if (!inBounds(x,y,z)) { if (t > maxDistance) break; continue; }
            if (isSolid(x,y,z)) return Optional.of(new Vector3i(x,y,z));
        }
        return Optional.empty();
    }

    public boolean isBlockSolid(int x, int y, int z) {
        return isSolid(x, y, z);
    }

    private boolean isSolid(int x, int y, int z) {
        if (!inBounds(x,y,z)) return false;
        return palette.get(getBlock(x, y, z)).isSolid();
    }

    private boolean inBounds(int x, int y, int z) {
        return x >= 0 && y >= 0 && z >= 0 && x < sizeX && y < sizeY && z < sizeZ;
    }

    public void setLit(boolean lit) {
        if (this.lit == lit) return;
        this.lit = lit;
        for (var e : geoms.entrySet()) {
            Geometry g = e.getValue();
            var oldMat = g.getMaterial();
            com.jme3.texture.Texture tex = oldMat.getTextureParam("DiffuseMap") != null
                    ? oldMat.getTextureParam("DiffuseMap").getTextureValue()
                    : (oldMat.getTextureParam("ColorMap") != null ? oldMat.getTextureParam("ColorMap").getTextureValue() : null);
            Material newMat;
            if (this.lit) {
                newMat = new Material(assetManager, "Common/MatDefs/Light/Lighting.j3md");
                if (tex != null) newMat.setTexture("DiffuseMap", tex);
                newMat.setBoolean("UseMaterialColors", true);
                newMat.setColor("Diffuse", ColorRGBA.White);
                newMat.setColor("Specular", ColorRGBA.White.mult(0.08f));
                newMat.setFloat("Shininess", 16f);
            } else {
                newMat = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
                if (tex != null) newMat.setTexture("ColorMap", tex);
            }
            applyRenderFlags(newMat);
            g.setMaterial(newMat);
        }
    }

    public void setWireframe(boolean wireframe) {
        if (this.wireframe == wireframe) return;
        this.wireframe = wireframe;

        for (Geometry g : geoms.values()) applyRenderFlags(g.getMaterial());
    }

    public void setCulling(boolean culling) {
        if (this.culling == culling) return;
        this.culling = culling;
        for (Geometry g : geoms.values()) applyRenderFlags(g.getMaterial());
    }

    public boolean isLit() { return lit; }
    public boolean isWireframe() { return wireframe; }
    public boolean isCulling() { return culling; }

    public void toggleRenderDebug() {
        System.out.println("Toggled render debug");
        setLit(!isLit());
        setWireframe(!isWireframe());
        setCulling(!isCulling());
    }

    public int getGroundHeight() { return groundHeight; }

    public VoxelPalette getPalette() {
        return palette;
    }

    /**
     * Rebuilds meshes only for dirty chunks. Call this once per frame in your update loop.
     */
    public void rebuildDirtyChunks(PhysicsSpace physicsSpace) {
        int rebuilt = 0;
        for (int cx = 0; cx < chunkCountX; cx++) {
            for (int cy = 0; cy < chunkCountY; cy++) {
                for (int cz = 0; cz < chunkCountZ; cz++) {
                    Chunk chunk = chunks[cx][cy][cz];
                    if (chunk.isDirty()) {
                        System.out.println("Rebuilding chunk: " + cx + "," + cy + "," + cz);
                        chunk.buildMesh(assetManager, palette, this, chunkMaterialCache);
                        chunk.updatePhysics(physicsSpace);
                        chunk.clearDirty();
                        rebuilt++;
                    }
                }
            }
        }
        if (rebuilt > 0) System.out.println("Chunks rebuilt this frame: " + rebuilt);
        if (rebuilt > 0 && physicsSpace != null) {
            physicsSpace.update(0); // Force physics space to process changes
            System.out.println("Physics space forced update after chunk physics changes.");
        }
    }

    /**
     * Clears the dirty flag on all chunks. Call after initial buildMeshes().
     */
    public void clearAllDirtyFlags() {
        for (int cx = 0; cx < chunkCountX; cx++)
            for (int cy = 0; cy < chunkCountY; cy++)
                for (int cz = 0; cz < chunkCountZ; cz++)
                    chunks[cx][cy][cz].clearDirty();
    }

    // simple int3
    public static class Vector3i {
        public final int x, y, z;
        public Vector3i(int x, int y, int z) { this.x=x; this.y=y; this.z=z; }

        public Vector3i(Vector3f vec3f) {
            this.x = (int) vec3f.x;
            this.y = (int) vec3f.y;
            this.z = (int) vec3f.z;
        }
    }
    /**
     * Devolve o bioma numa determinada coordenada.
     */
    public Biome getBiomeAt(int x, int z) {
        return biomeGenerator.getBiome(x, z);
    }
}

