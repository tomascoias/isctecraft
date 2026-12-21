package jogo.appstate;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.AssetManager;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.control.RigidBodyControl;
import com.jme3.light.AmbientLight;
import com.jme3.light.DirectionalLight;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.Node;
import jogo.gameobject.character.Player;
import jogo.voxel.VoxelPalette;
import jogo.voxel.VoxelWorld;

import java.util.Optional;

/**
 * AppState do mundo de vóxeis: iluminação global, geração de terreno e lógica de mineração progressiva
 * (delegando os efeitos visuais para {@link WorldVisualEffects}).
 */
public class WorldAppState extends BaseAppState {

    private static final float REACH_DISTANCE = 6.0f;

    private final Node rootNode;
    private final AssetManager assetManager;
    private final PhysicsSpace physicsSpace;
    private final Camera cam;
    private final InputAppState input;
    private PlayerAppState playerAppState;

    private Node worldNode;
    private VoxelWorld voxelWorld;
    private Vector3f spawnPosition;
    private jogo.engine.BlockBreakListener blockBreakListener;
    private WorldVisualEffects visualEffects;

    private AmbientLight ambientLight;
    private DirectionalLight sunLight;
    private DirectionalLight skyFillLight;
    private DirectionalLight bounceLight;

    // Estado atual de mineração progressiva
    private boolean miningActive = false;
    private int miningX = Integer.MIN_VALUE;
    private int miningY = Integer.MIN_VALUE;
    private int miningZ = Integer.MIN_VALUE;
    private float miningProgress = 0f;
    private String miningBlockLabel = "";

    public WorldAppState(Node rootNode, AssetManager assetManager, PhysicsSpace physicsSpace, Camera cam, InputAppState input) {
        this.rootNode = rootNode;
        this.assetManager = assetManager;
        this.physicsSpace = physicsSpace;
        this.cam = cam;
        this.input = input;
    }

    public void registerPlayerAppState(PlayerAppState playerAppState) {
        this.playerAppState = playerAppState;
    }

    @Override
    protected void initialize(Application app) {
        worldNode = new Node("World");
        rootNode.attachChild(worldNode);

        setupGlobalLights();

        voxelWorld = new VoxelWorld(assetManager, 860, 32, 860);
        voxelWorld.generateLayers();
        voxelWorld.buildMeshes();
        voxelWorld.clearAllDirtyFlags();
        worldNode.attachChild(voxelWorld.getNode());
        voxelWorld.buildPhysics(physicsSpace);

        spawnPosition = voxelWorld.getRecommendedSpawn();

        visualEffects = new WorldVisualEffects(assetManager);
        visualEffects.attachTo(rootNode, spawnPosition);
    }

    private void setupGlobalLights() {
        ambientLight = new AmbientLight();
        ambientLight.setColor(new ColorRGBA(0.45f, 0.48f, 0.52f, 1f));
        rootNode.addLight(ambientLight);

        sunLight = new DirectionalLight();
        sunLight.setDirection(new Vector3f(-0.35f, -1.2f, -0.25f).normalizeLocal());
        sunLight.setColor(new ColorRGBA(0.82f, 0.80f, 0.75f, 1f));
        rootNode.addLight(sunLight);

        skyFillLight = new DirectionalLight();
        skyFillLight.setDirection(new Vector3f(0.45f, -0.45f, 0.35f).normalizeLocal());
        skyFillLight.setColor(new ColorRGBA(0.38f, 0.42f, 0.48f, 1f));
        rootNode.addLight(skyFillLight);

        bounceLight = new DirectionalLight();
        bounceLight.setDirection(new Vector3f(-0.20f, 0.65f, 0.55f).normalizeLocal());
        bounceLight.setColor(new ColorRGBA(0.20f, 0.22f, 0.24f, 1f));
        rootNode.addLight(bounceLight);
    }

    public Vector3f getRecommendedSpawnPosition() {
        return spawnPosition != null ? spawnPosition.clone() : new Vector3f(25.5f, 12f, 25.5f);
    }

    public void setBlockBreakListener(jogo.engine.BlockBreakListener listener) {
        this.blockBreakListener = listener;
    }

    public VoxelWorld getVoxelWorld() {
        return voxelWorld;
    }

    public boolean isMining() {
        return miningActive && miningProgress > 0f;
    }

    public float getMiningProgress() {
        return miningProgress;
    }

    public String getMiningBlockLabel() {
        return miningBlockLabel;
    }

    @Override
    public void update(float tpf) {
        if (visualEffects != null) {
            visualEffects.update(tpf);
        }
        if (input != null && input.consumeToggleShadingRequested()) {
            voxelWorld.toggleRenderDebug();
        }
        if (input != null) {
            input.consumeBreakRequested();
        }

        boolean canMine = input != null
                && input.isMouseCaptured()
                && (playerAppState == null || playerAppState.getPlayer() == null || playerAppState.getPlayer().isAlive());

        if (!canMine || voxelWorld == null) {
            visualEffects.hideSelection();
            resetMining();
            return;
        }

        Optional<VoxelWorld.Vector3i> hit = voxelWorld.pickFirstSolid(cam, REACH_DISTANCE);
        if (hit.isEmpty()) {
            visualEffects.hideSelection();
            resetMining();
            return;
        }

        VoxelWorld.Vector3i cell = hit.get();
        visualEffects.showSelection(cell.x, cell.y, cell.z);

        if (!input.isBreakHeld()) {
            resetMining();
            return;
        }

        advanceMining(cell, tpf);
    }

    private void advanceMining(VoxelWorld.Vector3i cell, float tpf) {
        byte blockId = voxelWorld.getBlock(cell.x, cell.y, cell.z);
        if (!miningActive || cell.x != miningX || cell.y != miningY || cell.z != miningZ) {
            miningActive = true;
            miningX = cell.x;
            miningY = cell.y;
            miningZ = cell.z;
            miningProgress = 0f;
            miningBlockLabel = labelForBlock(blockId);
        }

        Player player = playerAppState != null ? playerAppState.getPlayer() : null;
        float toolSpeed = player != null ? player.getMiningSpeedMultiplier() : 1.0f;
        miningProgress += (tpf * toolSpeed) / baseBreakTimeForBlock(blockId);

        if (miningProgress >= 1.0f) {
            if (voxelWorld.breakAt(cell.x, cell.y, cell.z)) {
                voxelWorld.rebuildDirtyChunks(physicsSpace);
                if (playerAppState != null) {
                    playerAppState.refreshPhysics();
                }
                visualEffects.spawnBreakParticles(cell.x, cell.y, cell.z, blockId);
                if (blockBreakListener != null) {
                    blockBreakListener.onBlockBroken(blockId);
                }
            }
            resetMining();
        } else {
            visualEffects.showCrack(cell.x, cell.y, cell.z, miningProgress);
        }
    }

    private void resetMining() {
        miningActive = false;
        miningProgress = 0f;
        miningBlockLabel = "";
        if (visualEffects != null) {
            visualEffects.hideCrack();
        }
    }

    private float baseBreakTimeForBlock(byte blockId) {
        if (blockId == VoxelPalette.STONE_ID) return 2.10f;
        if (blockId == VoxelPalette.WOOD_ID) return 1.10f;
        if (blockId == VoxelPalette.DIRT_ID || blockId == VoxelPalette.GRASS_ID) return 0.55f;
        if (blockId == VoxelPalette.LEAVES_ID) return 0.32f;
        if (blockId == VoxelPalette.SAND_ID) return 0.55f;
        if (blockId == VoxelPalette.CACTUS_ID) return 0.80f;
        return 0.70f;
    }

    private String labelForBlock(byte blockId) {
        if (blockId == VoxelPalette.STONE_ID) return "Pedra";
        if (blockId == VoxelPalette.WOOD_ID) return "Madeira";
        if (blockId == VoxelPalette.DIRT_ID) return "Terra";
        if (blockId == VoxelPalette.GRASS_ID) return "Relva";
        if (blockId == VoxelPalette.LEAVES_ID) return "Folhas";
        if (blockId == VoxelPalette.SAND_ID) return "Areia";
        if (blockId == VoxelPalette.CACTUS_ID) return "Cacto";
        return "Bloco";
    }

    @Override
    protected void cleanup(Application app) {
        if (ambientLight != null) { rootNode.removeLight(ambientLight); ambientLight = null; }
        if (sunLight != null) { rootNode.removeLight(sunLight); sunLight = null; }
        if (skyFillLight != null) { rootNode.removeLight(skyFillLight); skyFillLight = null; }
        if (bounceLight != null) { rootNode.removeLight(bounceLight); bounceLight = null; }

        if (visualEffects != null) {
            visualEffects.cleanup();
            visualEffects = null;
        }
        if (worldNode != null) {
            worldNode.depthFirstTraversal(spatial -> {
                RigidBodyControl rbc = spatial.getControl(RigidBodyControl.class);
                if (rbc != null) {
                    physicsSpace.remove(rbc);
                    spatial.removeControl(rbc);
                }
            });
            worldNode.removeFromParent();
            worldNode = null;
        }
    }

    @Override
    protected void onEnable() { }

    @Override
    protected void onDisable() { }
}
