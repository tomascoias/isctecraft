package jogo.voxel;

import com.jme3.asset.AssetManager;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.collision.shapes.CollisionShape;
import com.jme3.bullet.control.RigidBodyControl;
import com.jme3.bullet.util.CollisionShapeFactory;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.Node;
import jogo.framework.math.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Represents a chunk of the voxel world (e.g., 16x16x16 blocks).
 */
public class Chunk {
    public static final int SIZE = 16;
    private final int chunkX, chunkY, chunkZ;
    private final byte[][][] vox;
    private final Node node;

    private boolean dirty = true;

    private RigidBodyControl rigidBody;

    public Chunk(int chunkX, int chunkY, int chunkZ) {
        this.chunkX = chunkX;
        this.chunkY = chunkY;
        this.chunkZ = chunkZ;
        this.vox = new byte[SIZE][SIZE][SIZE];
        this.node = new Node("Chunk_" + chunkX + "," + chunkY + "," + chunkZ);
    }

    public Node getNode() { return node; }
    public byte get(int x, int y, int z) { return vox[x][y][z]; }
    public void set(int x, int y, int z, byte id) { vox[x][y][z] = id; }
    public int getChunkX() { return chunkX; }
    public int getChunkY() { return chunkY; }
    public int getChunkZ() { return chunkZ; }

    public void markDirty() { dirty = true; }
    public boolean isDirty() { return dirty; }
    public void clearDirty() { dirty = false; }

    /**
     * Assinatura original mantida por compatibilidade.
     */
    public void buildMesh(AssetManager assetManager, VoxelPalette palette) {
        buildMesh(assetManager, palette, null, null);
    }

    /**
     * Constrói a malha do chunk reutilizando materiais em cache (evitando milhares de texturas repetidas)
     * e escondendo faces interiores entre chunks vizinhos (redução drástica de triângulos e maior FPS).
     */
    public void buildMesh(AssetManager assetManager, VoxelPalette palette, VoxelWorld world, Map<Byte, Material> materialCache) {
        node.detachAllChildren();
        Map<Byte, MeshBuilder> builders = new HashMap<>();
        for (int i = 0; i < palette.size(); i++) {
            if (i == VoxelPalette.AIR_ID) continue;
            MeshBuilder mb = new MeshBuilder();
            mb.setRandomizeUV(true);
            builders.put((byte) i, mb);
        }
        Map<Byte, Vec3> firstBlockPos = new HashMap<>();
        for (int x = 0; x < SIZE; x++) {
            for (int y = 0; y < SIZE; y++) {
                for (int z = 0; z < SIZE; z++) {
                    byte id = vox[x][y][z];
                    if (id == VoxelPalette.AIR_ID) continue;
                    if (!palette.get(id).isSolid()) continue;
                    MeshBuilder builder = builders.get(id);
                    int wx = chunkX * SIZE + x;
                    int wy = chunkY * SIZE + y;
                    int wz = chunkZ * SIZE + z;
                    // Só cria faces voltadas para ar (incluindo entre chunks vizinhos) e ignora o fundo y=0
                    if (!isSolidNeighbor(wx + 1, wy, wz, palette, world)) builder.addVoxelFace(wx, wy, wz, MeshBuilder.Face.PX);
                    if (!isSolidNeighbor(wx - 1, wy, wz, palette, world)) builder.addVoxelFace(wx, wy, wz, MeshBuilder.Face.NX);
                    if (!isSolidNeighbor(wx, wy + 1, wz, palette, world)) builder.addVoxelFace(wx, wy, wz, MeshBuilder.Face.PY);
                    if (wy > 0 && !isSolidNeighbor(wx, wy - 1, wz, palette, world)) builder.addVoxelFace(wx, wy, wz, MeshBuilder.Face.NY);
                    if (!isSolidNeighbor(wx, wy, wz + 1, palette, world)) builder.addVoxelFace(wx, wy, wz, MeshBuilder.Face.PZ);
                    if (!isSolidNeighbor(wx, wy, wz - 1, palette, world)) builder.addVoxelFace(wx, wy, wz, MeshBuilder.Face.NZ);
                    if (!firstBlockPos.containsKey(id)) firstBlockPos.put(id, new Vec3(wx, wy, wz));
                }
            }
        }
        for (Map.Entry<Byte, MeshBuilder> entry : builders.entrySet()) {
            MeshBuilder meshBuilder = entry.getValue();
            Mesh mesh = meshBuilder.build();
            if (mesh.getTriangleCount() > 0) {
                byte id = entry.getKey();
                Geometry g = new Geometry("chunk_" + chunkX + "_" + chunkY + "_" + chunkZ + "_" + id, mesh);
                Vec3 blockPos = firstBlockPos.getOrDefault(id, new Vec3(chunkX * SIZE, chunkY * SIZE, chunkZ * SIZE));
                Material mat = resolveMaterial(id, assetManager, palette, blockPos, materialCache);
                g.setMaterial(mat);
                node.attachChild(g);
            }
        }
    }

    private Material resolveMaterial(byte id, AssetManager assetManager, VoxelPalette palette,
                                     Vec3 blockPos, Map<Byte, Material> materialCache) {
        if (materialCache != null && materialCache.containsKey(id)) {
            return materialCache.get(id);
        }
        Material mat = palette.get(id).getMaterial(assetManager, blockPos);
        // Garante que o material responde à AmbientLight (evita faces pretas em blocos sem Ambient definido)
        if (mat != null
                && mat.getMaterialDef().getName().contains("Lighting")
                && mat.getParam("Ambient") == null) {
            mat.setColor("Ambient", ColorRGBA.White);
        }
        if (materialCache != null && mat != null) {
            materialCache.put(id, mat);
        }
        return mat;
    }

    /**
     * Updates the physics control for this chunk. Call after mesh rebuild.
     */
    public void updatePhysics(PhysicsSpace space) {
        if (rigidBody != null) {
            space.remove(rigidBody);
            node.removeControl(rigidBody);
            rigidBody = null;
        }
        if (node.getQuantity() > 0) {
            Node tempNode = node.clone(false);
            for (int i = 0; i < node.getQuantity(); i++) {
                if (node.getChild(i) instanceof Geometry g) {
                    Geometry gClone = g.clone(false);
                    gClone.setMesh(g.getMesh().deepClone());
                    tempNode.attachChild(gClone);
                }
            }
            CollisionShape shape = CollisionShapeFactory.createMeshShape(tempNode);
            rigidBody = new RigidBodyControl(shape, 0f);
            node.addControl(rigidBody);
            space.add(rigidBody);
        }
    }

    private boolean isSolidNeighbor(int wx, int wy, int wz, VoxelPalette palette, VoxelWorld world) {
        int lx = wx - chunkX * SIZE;
        int ly = wy - chunkY * SIZE;
        int lz = wz - chunkZ * SIZE;
        if (lx >= 0 && lx < SIZE && ly >= 0 && ly < SIZE && lz >= 0 && lz < SIZE) {
            byte id = vox[lx][ly][lz];
            return id != VoxelPalette.AIR_ID && palette.get(id).isSolid();
        }
        if (world != null) {
            return world.isBlockSolid(wx, wy, wz);
        }
        return false;
    }
}
