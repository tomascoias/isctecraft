package jogo.appstate;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.material.RenderState.BlendMode;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.VertexBuffer;
import com.jme3.scene.shape.Box;
import com.jme3.texture.Image;
import com.jme3.texture.Texture;
import com.jme3.texture.Texture2D;
import com.jme3.texture.image.ColorSpace;
import com.jme3.texture.image.ImageRaster;
import jogo.voxel.VoxelPalette;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Componente visual auxiliar do {@link WorldAppState} responsável pelo contorno do bloco selecionado,
 * fissuras progressivas em 5 estágios, partículas 3D de quebra, sol quadrado e nuvens em blocos.
 */
class WorldVisualEffects {

    private static final int CRACK_STAGES = 5;

    private final AssetManager assetManager;
    private final Node effectsNode = new Node("MiningEffects");
    private final Node skyNode = new Node("SkyDecorations");
    private final Texture2D[] crackTextures = new Texture2D[CRACK_STAGES];
    private final List<BreakParticle> particles = new ArrayList<>();
    private final List<Geometry> clouds = new ArrayList<>();
    private final Random random = new Random(42L);

    private Geometry selectionOutline;
    private Geometry crackOverlay;
    private Material crackMaterial;
    private Vector3f skyCenter;
    private int lastCrackStage = -1;

    WorldVisualEffects(AssetManager assetManager) {
        this.assetManager = assetManager;
    }

    void attachTo(Node rootNode, Vector3f spawnPosition) {
        this.skyCenter = spawnPosition != null ? spawnPosition.clone() : new Vector3f(160f, 12f, 160f);
        rootNode.attachChild(effectsNode);
        rootNode.attachChild(skyNode);
        initSelectionAndCracks();
        initSkyDecorations();
    }

    void update(float tpf) {
        updateClouds(tpf);
        updateParticles(tpf);
    }

    void showSelection(int x, int y, int z) {
        if (selectionOutline != null) {
            selectionOutline.setLocalTranslation(x + 0.5f, y + 0.5f, z + 0.5f);
            selectionOutline.setCullHint(Spatial.CullHint.Inherit);
        }
    }

    void hideSelection() {
        if (selectionOutline != null) {
            selectionOutline.setCullHint(Spatial.CullHint.Always);
        }
    }

    void showCrack(int x, int y, int z, float progress) {
        if (crackOverlay == null) {
            return;
        }
        int stage = Math.min(CRACK_STAGES - 1, Math.max(0, (int) (progress * CRACK_STAGES)));
        if (stage != lastCrackStage) {
            lastCrackStage = stage;
            crackMaterial.setTexture("ColorMap", crackTextures[stage]);
        }
        crackOverlay.setLocalTranslation(x + 0.5f, y + 0.5f, z + 0.5f);
        crackOverlay.setCullHint(Spatial.CullHint.Inherit);
    }

    void hideCrack() {
        lastCrackStage = -1;
        if (crackOverlay != null) {
            crackOverlay.setCullHint(Spatial.CullHint.Always);
        }
    }

    void spawnBreakParticles(int x, int y, int z, byte blockId) {
        ColorRGBA color = colorForBlock(blockId);
        Material mat = new Material(assetManager, "Common/MatDefs/Light/Lighting.j3md");
        mat.setBoolean("UseMaterialColors", true);
        mat.setColor("Diffuse", color);
        mat.setColor("Ambient", color);

        float cx = x + 0.5f;
        float cy = y + 0.5f;
        float cz = z + 0.5f;

        for (int i = 0; i < 10; i++) {
            float size = 0.06f + random.nextFloat() * 0.05f;
            Geometry g = new Geometry("Particle", new Box(size, size, size));
            g.setMaterial(mat);
            g.setLocalTranslation(
                    cx + (random.nextFloat() - 0.5f) * 0.65f,
                    cy + (random.nextFloat() - 0.5f) * 0.65f,
                    cz + (random.nextFloat() - 0.5f) * 0.65f
            );
            effectsNode.attachChild(g);

            Vector3f vel = new Vector3f(
                    (random.nextFloat() - 0.5f) * 4.2f,
                    1.6f + random.nextFloat() * 2.8f,
                    (random.nextFloat() - 0.5f) * 4.2f
            );
            particles.add(new BreakParticle(g, vel, 0.38f + random.nextFloat() * 0.20f));
        }
    }

    void cleanup() {
        effectsNode.removeFromParent();
        skyNode.removeFromParent();
        particles.clear();
        clouds.clear();
    }

    private void initSelectionAndCracks() {
        selectionOutline = new Geometry("BlockSelectionOutline", buildWireCubeMesh(0.504f));
        Material outlineMat = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        outlineMat.setColor("Color", new ColorRGBA(0.05f, 0.05f, 0.05f, 0.90f));
        outlineMat.getAdditionalRenderState().setBlendMode(BlendMode.Alpha);
        outlineMat.getAdditionalRenderState().setLineWidth(2.0f);
        selectionOutline.setMaterial(outlineMat);
        selectionOutline.setCullHint(Spatial.CullHint.Always);
        effectsNode.attachChild(selectionOutline);

        for (int s = 0; s < CRACK_STAGES; s++) {
            crackTextures[s] = createCrackTexture(s);
        }

        crackMaterial = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        crackMaterial.setTexture("ColorMap", crackTextures[0]);
        crackMaterial.getAdditionalRenderState().setBlendMode(BlendMode.Alpha);
        crackMaterial.getAdditionalRenderState().setDepthWrite(false);

        crackOverlay = new Geometry("BlockCrackOverlay", new Box(0.503f, 0.503f, 0.503f));
        crackOverlay.setMaterial(crackMaterial);
        crackOverlay.setQueueBucket(RenderQueue.Bucket.Transparent);
        crackOverlay.setCullHint(Spatial.CullHint.Always);
        effectsNode.attachChild(crackOverlay);
    }

    private void initSkyDecorations() {
        Geometry sun = new Geometry("BlockySun", new Box(5.5f, 0.5f, 5.5f));
        Material sunMat = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        sunMat.setColor("Color", new ColorRGBA(1.0f, 0.96f, 0.72f, 1f));
        sun.setMaterial(sunMat);
        sun.setLocalTranslation(skyCenter.x + 55f, 92f, skyCenter.z - 65f);
        skyNode.attachChild(sun);

        Material cloudMat = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        cloudMat.setColor("Color", new ColorRGBA(1f, 1f, 1f, 0.80f));
        cloudMat.getAdditionalRenderState().setBlendMode(BlendMode.Alpha);

        Random cloudRand = new Random(12345L);
        for (int i = 0; i < 18; i++) {
            float w = 5f + cloudRand.nextFloat() * 8f;
            float d = 4f + cloudRand.nextFloat() * 6f;
            Geometry cloud = new Geometry("Cloud_" + i, new Box(w, 0.8f, d));
            cloud.setMaterial(cloudMat);
            cloud.setQueueBucket(RenderQueue.Bucket.Transparent);
            float cx = skyCenter.x - 110f + cloudRand.nextFloat() * 220f;
            float cz = skyCenter.z - 110f + cloudRand.nextFloat() * 220f;
            float cy = 44f + cloudRand.nextFloat() * 6f;
            cloud.setLocalTranslation(cx, cy, cz);
            skyNode.attachChild(cloud);
            clouds.add(cloud);
        }
    }

    private void updateParticles(float tpf) {
        Iterator<BreakParticle> it = particles.iterator();
        while (it.hasNext()) {
            BreakParticle p = it.next();
            p.life -= tpf;
            if (p.life <= 0f) {
                p.geom.removeFromParent();
                it.remove();
                continue;
            }
            p.vel.y -= 15.0f * tpf;
            p.geom.move(p.vel.x * tpf, p.vel.y * tpf, p.vel.z * tpf);
            p.geom.rotate(tpf * 4f, tpf * 5f, 0f);
        }
    }

    private void updateClouds(float tpf) {
        if (clouds.isEmpty() || skyCenter == null) {
            return;
        }
        float minX = skyCenter.x - 130f;
        float maxX = skyCenter.x + 130f;
        for (Geometry c : clouds) {
            c.move(1.2f * tpf, 0f, 0f);
            if (c.getLocalTranslation().x > maxX) {
                Vector3f t = c.getLocalTranslation();
                c.setLocalTranslation(minX, t.y, t.z);
            }
        }
    }

    private ColorRGBA colorForBlock(byte blockId) {
        if (blockId == VoxelPalette.STONE_ID) return new ColorRGBA(0.55f, 0.55f, 0.58f, 1f);
        if (blockId == VoxelPalette.WOOD_ID) return new ColorRGBA(0.52f, 0.35f, 0.16f, 1f);
        if (blockId == VoxelPalette.DIRT_ID) return new ColorRGBA(0.46f, 0.30f, 0.15f, 1f);
        if (blockId == VoxelPalette.GRASS_ID) return new ColorRGBA(0.24f, 0.62f, 0.18f, 1f);
        if (blockId == VoxelPalette.LEAVES_ID) return new ColorRGBA(0.18f, 0.50f, 0.14f, 1f);
        if (blockId == VoxelPalette.SAND_ID) return new ColorRGBA(0.84f, 0.74f, 0.46f, 1f);
        if (blockId == VoxelPalette.CACTUS_ID) return new ColorRGBA(0.18f, 0.46f, 0.18f, 1f);
        return ColorRGBA.LightGray;
    }

    private Mesh buildWireCubeMesh(float half) {
        float[] verts = {
                -half, -half, -half,  half, -half, -half,  half,  half, -half, -half,  half, -half,
                -half, -half,  half,  half, -half,  half,  half,  half,  half, -half,  half,  half
        };
        int[] indices = {
                0, 1, 1, 2, 2, 3, 3, 0,
                4, 5, 5, 6, 6, 7, 7, 4,
                0, 4, 1, 5, 2, 6, 3, 7
        };
        Mesh m = new Mesh();
        m.setMode(Mesh.Mode.Lines);
        m.setBuffer(VertexBuffer.Type.Position, 3, verts);
        m.setBuffer(VertexBuffer.Type.Index, 2, indices);
        m.updateBound();
        return m;
    }

    private Texture2D createCrackTexture(int stage) {
        int size = 16;
        Image img = new Image(Image.Format.RGBA8, size, size, ByteBuffer.allocateDirect(size * size * 4), ColorSpace.Linear);
        ImageRaster ras = ImageRaster.create(img);
        ColorRGBA clear = new ColorRGBA(0f, 0f, 0f, 0f);
        ColorRGBA darkCrack = new ColorRGBA(0.04f, 0.04f, 0.04f, 0.55f + stage * 0.09f);

        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                ras.setPixel(x, y, clear);
            }
        }

        int reach = 2 + stage * 2;
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, -1}, {1, -1}, {-1, 1}};
        Random r = new Random(991L);
        for (int d = 0; d < Math.min(dirs.length, 3 + stage * 2); d++) {
            int cx = 7 + (d % 2);
            int cy = 7 + ((d / 2) % 2);
            for (int step = 0; step < reach; step++) {
                if (cx >= 0 && cx < size && cy >= 0 && cy < size) {
                    ras.setPixel(cx, cy, darkCrack);
                    if (stage >= 3 && cx + 1 < size) {
                        ras.setPixel(cx + 1, cy, darkCrack);
                    }
                }
                cx += dirs[d][0] + (r.nextInt(3) - 1) * (step % 2);
                cy += dirs[d][1] + (r.nextInt(3) - 1) * ((step + 1) % 2);
            }
        }

        Texture2D tex = new Texture2D(img);
        tex.setMagFilter(Texture.MagFilter.Nearest);
        tex.setMinFilter(Texture.MinFilter.NearestNoMipMaps);
        return tex;
    }

    private static class BreakParticle {
        final Geometry geom;
        final Vector3f vel;
        float life;

        BreakParticle(Geometry geom, Vector3f vel, float life) {
            this.geom = geom;
            this.vel = vel;
            this.life = life;
        }
    }
}

