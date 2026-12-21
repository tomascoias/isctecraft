package jogo.appstate;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.AssetManager;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.light.PointLight;
import com.jme3.math.FastMath;
import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.Node;
import jogo.engine.HudNotifier;
import jogo.exceptions.GameExceptions.InventoryException;
import jogo.gameobject.character.Player;
import jogo.inventory.Inventory;
import jogo.voxel.VoxelWorld;

/**
 * Controlador de primeira pessoa do jogador com física AABB eixo-a-eixo (estilo Minecraft)
 * diretamente sobre a grelha de vóxeis: sem fricção nas paredes, sem cooldown artificial no salto
 * e com altura de salto constante (~1.41 blocos).
 */
public class PlayerAppState extends BaseAppState {

    // Dimensões da caixa de colisão do jogador (iguais às do Minecraft: 0.6 x 1.8 x 0.6)
    private static final float HALF_WIDTH = 0.30f;
    private static final float PLAYER_HEIGHT = 1.80f;
    private static final float EPS = 0.002f;

    // Física vertical estilo Minecraft: v^2 / (2*g) = 8.9^2 / 56 ~= 1.41 blocos
    private static final float GRAVITY = -28.0f;
    private static final float JUMP_SPEED = 8.9f;
    private static final float MAX_FALL_SPEED = -35.0f;
    private static final float MAX_SUBSTEP = 0.015f;

    // Buffer de salto e coyote time curtos para resposta instantânea
    private static final float JUMP_BUFFER_DURATION = 0.12f;
    private static final float COYOTE_DURATION = 0.08f;

    private final Node rootNode;
    private final AssetManager assetManager;
    private final Camera cam;
    private final InputAppState input;
    private final PhysicsSpace physicsSpace;
    private final WorldAppState world;

    private Node playerNode;
    private final Vector3f position = new Vector3f(25.5f, 12f, 25.5f);
    private float velY = 0f;
    private boolean onGround = false;
    private float jumpBufferTimer = 0f;
    private float coyoteTimer = 0f;

    private final Player player = new Player();
    private Inventory playerInventory;
    private HudNotifier hudNotifier;

    // view angles
    private float yaw = 0f;
    private float pitch = 0f;

    // tuning
    private float moveSpeed = 7.5f; // blocos/s
    private float sprintMultiplier = 1.6f;
    private float mouseSensitivity = 30f; // graus por unidade de rato
    private float eyeHeight = 1.65f;

    private Vector3f spawnPosition = new Vector3f(25.5f, 12f, 25.5f);
    private PointLight playerLight;

    public PlayerAppState(Node rootNode, AssetManager assetManager, Camera cam, InputAppState input, PhysicsSpace physicsSpace, WorldAppState world) {
        this.rootNode = rootNode;
        this.assetManager = assetManager;
        this.cam = cam;
        this.input = input;
        this.physicsSpace = physicsSpace;
        this.world = world;
        world.registerPlayerAppState(this);
    }

    public Player getPlayer() {
        return player;
    }

    public void setInventory(Inventory inventory) {
        this.playerInventory = inventory;
    }

    public void setHudNotifier(HudNotifier hudNotifier) {
        this.hudNotifier = hudNotifier;
    }

    @Override
    protected void initialize(Application app) {
        if (world != null) {
            spawnPosition = world.getRecommendedSpawnPosition();
        }

        playerNode = new Node("Player");
        rootNode.attachChild(playerNode);

        // Luz local suave que acompanha a cabeça do jogador
        playerLight = new PointLight();
        playerLight.setColor(new com.jme3.math.ColorRGBA(0.45f, 0.42f, 0.38f, 1f));
        playerLight.setRadius(14f);
        rootNode.addLight(playerLight);

        respawn();

        // Far plane otimizado para FPS elevados
        cam.setFrustumPerspective(60f, (float) cam.getWidth() / cam.getHeight(), 0.05f, 180f);
        applyViewToCamera();
    }

    @Override
    public void update(float tpf) {
        // respawn on request
        if (input.consumeRespawnRequested()) {
            if (world != null) {
                spawnPosition = world.getRecommendedSpawnPosition();
            }
            respawn();
            if (hudNotifier != null) {
                hudNotifier.showMessage("Renasceste com a vida completa!");
            }
        }

        // pause controls if mouse not captured or player is dead
        if (!input.isMouseCaptured() || !player.isAlive()) {
            input.consumeJumpRequested();
            input.consumeSoupRequested();
            jumpBufferTimer = 0f;
            syncTransforms();
            return;
        }

        // consumir Sopa de Cogumelos com H (+40 HP)
        if (input.consumeSoupRequested()) {
            handleConsumeSoup();
        }

        // handle mouse look
        Vector2f md = input.consumeMouseDelta();
        if (md.lengthSquared() != 0f) {
            float degX = md.x * mouseSensitivity;
            float degY = md.y * mouseSensitivity;
            yaw -= degX * FastMath.DEG_TO_RAD;
            pitch += degY * FastMath.DEG_TO_RAD;
            pitch = FastMath.clamp(pitch, -FastMath.HALF_PI * 0.99f, FastMath.HALF_PI * 0.99f);
        }

        // movimento horizontal desejado em XZ
        Vector3f wish = input.getMovementXZ();
        Vector3f dir = Vector3f.ZERO;
        if (wish.lengthSquared() > 0f) {
            dir = computeWorldMove(wish).normalizeLocal();
        }
        float speed = moveSpeed * (input.isSprinting() ? sprintMultiplier : 1f);
        float moveX = dir.x * speed;
        float moveZ = dir.z * speed;

        // buffer do pedido de salto
        if (input.consumeJumpRequested()) {
            jumpBufferTimer = JUMP_BUFFER_DURATION;
        } else if (jumpBufferTimer > 0f) {
            jumpBufferTimer = Math.max(0f, jumpBufferTimer - tpf);
        }

        // simulação física AABB eixo-a-eixo com substeps (sempre precisa mesmo a FPS altos ou baixos)
        VoxelWorld vw = world != null ? world.getVoxelWorld() : null;
        if (vw != null) {
            float remaining = Math.min(tpf, 0.05f);
            while (remaining > 0f) {
                float dt = Math.min(remaining, MAX_SUBSTEP);
                remaining -= dt;
                stepPhysics(vw, moveX, moveZ, dt);
            }
        }

        // proteção caso o jogador caia para fora dos limites do mundo
        if (position.y < -12f) {
            if (world != null) {
                spawnPosition = world.getRecommendedSpawnPosition();
            }
            respawn();
            if (hudNotifier != null) {
                hudNotifier.showMessage("Caíste do mundo! Foste transportado para o spawn.");
            }
            return;
        }

        syncTransforms();
    }

    private void stepPhysics(VoxelWorld vw, float moveX, float moveZ, float dt) {
        if (onGround) {
            coyoteTimer = COYOTE_DURATION;
        } else if (coyoteTimer > 0f) {
            coyoteTimer = Math.max(0f, coyoteTimer - dt);
        }

        // Salto instantâneo estilo Minecraft: 0 cooldown; segurar Espaço salta continuamente ao tocar no chão
        boolean wantsJump = jumpBufferTimer > 0f || input.isJumpHeld();
        if (wantsJump && (onGround || coyoteTimer > 0f)) {
            velY = JUMP_SPEED;
            onGround = false;
            coyoteTimer = 0f;
            jumpBufferTimer = 0f;
        }

        velY = Math.max(MAX_FALL_SPEED, velY + GRAVITY * dt);

        // 1) Resolve Y primeiro (empurrar contra paredes em X/Z nunca bloqueia o salto vertical)
        moveY(vw, velY * dt);
        // 2) Resolve X de forma independente (desliza livremente contra faces verticais)
        moveX(vw, moveX * dt);
        // 3) Resolve Z de forma independente
        moveZ(vw, moveZ * dt);
    }

    private void moveY(VoxelWorld vw, float dy) {
        if (dy == 0f) {
            return;
        }
        float newY = position.y + dy;
        int minBx = (int) Math.floor(position.x - HALF_WIDTH + EPS);
        int maxBx = (int) Math.floor(position.x + HALF_WIDTH - EPS);
        int minBz = (int) Math.floor(position.z - HALF_WIDTH + EPS);
        int maxBz = (int) Math.floor(position.z + HALF_WIDTH - EPS);

        if (dy < 0f) {
            int minBy = (int) Math.floor(newY);
            int maxBy = (int) Math.floor(position.y + EPS);
            for (int by = maxBy; by >= minBy; by--) {
                if (hasSolidInSliceY(vw, minBx, maxBx, by, minBz, maxBz)) {
                    position.y = by + 1.0f;
                    velY = 0f;
                    onGround = true;
                    return;
                }
            }
            position.y = newY;
            onGround = false;
        } else {
            int minBy = (int) Math.floor(position.y + PLAYER_HEIGHT - EPS);
            int maxBy = (int) Math.floor(newY + PLAYER_HEIGHT);
            for (int by = minBy; by <= maxBy; by++) {
                if (hasSolidInSliceY(vw, minBx, maxBx, by, minBz, maxBz)) {
                    position.y = by - PLAYER_HEIGHT;
                    velY = 0f;
                    onGround = false;
                    return;
                }
            }
            position.y = newY;
            onGround = false;
        }
    }

    private void moveX(VoxelWorld vw, float dx) {
        if (dx == 0f) {
            return;
        }
        float newX = position.x + dx;
        int minBy = (int) Math.floor(position.y + EPS);
        int maxBy = (int) Math.floor(position.y + PLAYER_HEIGHT - EPS);
        int minBz = (int) Math.floor(position.z - HALF_WIDTH + EPS);
        int maxBz = (int) Math.floor(position.z + HALF_WIDTH - EPS);

        if (dx > 0f) {
            int minBx = (int) Math.floor(position.x + HALF_WIDTH - EPS);
            int maxBx = (int) Math.floor(newX + HALF_WIDTH);
            for (int bx = minBx; bx <= maxBx; bx++) {
                if (hasSolidInSliceX(vw, bx, minBy, maxBy, minBz, maxBz)) {
                    position.x = bx - HALF_WIDTH;
                    return;
                }
            }
            position.x = newX;
        } else {
            int maxBx = (int) Math.floor(position.x - HALF_WIDTH + EPS);
            int minBx = (int) Math.floor(newX - HALF_WIDTH);
            for (int bx = maxBx; bx >= minBx; bx--) {
                if (hasSolidInSliceX(vw, bx, minBy, maxBy, minBz, maxBz)) {
                    position.x = bx + 1.0f + HALF_WIDTH;
                    return;
                }
            }
            position.x = newX;
        }
    }

    private void moveZ(VoxelWorld vw, float dz) {
        if (dz == 0f) {
            return;
        }
        float newZ = position.z + dz;
        int minBx = (int) Math.floor(position.x - HALF_WIDTH + EPS);
        int maxBx = (int) Math.floor(position.x + HALF_WIDTH - EPS);
        int minBy = (int) Math.floor(position.y + EPS);
        int maxBy = (int) Math.floor(position.y + PLAYER_HEIGHT - EPS);

        if (dz > 0f) {
            int minBz = (int) Math.floor(position.z + HALF_WIDTH - EPS);
            int maxBz = (int) Math.floor(newZ + HALF_WIDTH);
            for (int bz = minBz; bz <= maxBz; bz++) {
                if (hasSolidInSliceZ(vw, minBx, maxBx, minBy, maxBy, bz)) {
                    position.z = bz - HALF_WIDTH;
                    return;
                }
            }
            position.z = newZ;
        } else {
            int maxBz = (int) Math.floor(position.z - HALF_WIDTH + EPS);
            int minBz = (int) Math.floor(newZ - HALF_WIDTH);
            for (int bz = maxBz; bz >= minBz; bz--) {
                if (hasSolidInSliceZ(vw, minBx, maxBx, minBy, maxBy, bz)) {
                    position.z = bz + 1.0f + HALF_WIDTH;
                    return;
                }
            }
            position.z = newZ;
        }
    }

    private boolean hasSolidInSliceY(VoxelWorld vw, int minBx, int maxBx, int by, int minBz, int maxBz) {
        for (int bx = minBx; bx <= maxBx; bx++) {
            for (int bz = minBz; bz <= maxBz; bz++) {
                if (vw.isBlockSolid(bx, by, bz)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean hasSolidInSliceX(VoxelWorld vw, int bx, int minBy, int maxBy, int minBz, int maxBz) {
        for (int by = minBy; by <= maxBy; by++) {
            for (int bz = minBz; bz <= maxBz; bz++) {
                if (vw.isBlockSolid(bx, by, bz)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean hasSolidInSliceZ(VoxelWorld vw, int minBx, int maxBx, int minBy, int maxBy, int bz) {
        for (int bx = minBx; bx <= maxBx; bx++) {
            for (int by = minBy; by <= maxBy; by++) {
                if (vw.isBlockSolid(bx, by, bz)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void syncTransforms() {
        playerNode.setLocalTranslation(position);
        player.setPosition(position.x, position.y, position.z);
        applyViewToCamera();
        if (playerLight != null) {
            playerLight.setPosition(position.add(0f, eyeHeight, 0f));
        }
    }

    private void handleConsumeSoup() {
        if (playerInventory == null) {
            return;
        }
        try {
            int healed = player.consumeMushroomSoup(playerInventory);
            if (healed > 0) {
                if (hudNotifier != null) {
                    hudNotifier.showMessage("Bebeste Sopa de Cogumelos (+" + healed + " HP | Vida: "
                            + player.getHealth() + "/" + player.getMaxHealth() + ")");
                }
            } else if (hudNotifier != null) {
                hudNotifier.showMessage("Já estás com a vida cheia!");
            }
        } catch (InventoryException e) {
            if (hudNotifier != null) {
                hudNotifier.showMessage("Sem Sopa de Cogumelos! Fabrica na mesa ou troca 2x Madeira com o Mercador.");
            }
        }
    }

    private void respawn() {
        player.resetHealth();
        position.set(spawnPosition);
        velY = 0f;
        onGround = false;
        jumpBufferTimer = 0f;
        coyoteTimer = 0f;
        this.yaw = 0f;
        this.pitch = -0.12f;
        syncTransforms();
    }

    private Vector3f computeWorldMove(Vector3f inputXZ) {
        Vector3f forward = new Vector3f(-FastMath.sin(yaw), 0, -FastMath.cos(yaw));
        Vector3f right = new Vector3f(FastMath.cos(yaw), 0, -FastMath.sin(yaw));
        return right.mult(inputXZ.x).addLocal(forward.mult(-inputXZ.z));
    }

    private void applyViewToCamera() {
        Vector3f loc = position.add(0f, eyeHeight, 0f);
        cam.setLocation(loc);
        float cosPitch = FastMath.cos(pitch);
        Vector3f direction = new Vector3f(
                -FastMath.sin(yaw) * cosPitch,
                FastMath.sin(pitch),
                -FastMath.cos(yaw) * cosPitch);
        cam.lookAtDirection(direction, Vector3f.UNIT_Y);
    }

    @Override
    protected void cleanup(Application app) {
        if (playerNode != null) {
            playerNode.removeFromParent();
            playerNode = null;
        }
        if (playerLight != null) {
            rootNode.removeLight(playerLight);
            playerLight = null;
        }
    }

    @Override
    protected void onEnable() { }

    @Override
    protected void onDisable() { }

    /**
     * Mantido por compatibilidade com {@link WorldAppState}; a colisão AABB lê diretamente o {@link VoxelWorld} atualizado.
     */
    /**
     * Teleporta o jogador para as coordenadas indicadas (usado ao carregar um save com F9).
     */
    public void teleportTo(float x, float y, float z) {
        position.set(x, y, z);
        velY = 0f;
        onGround = false;
        jumpBufferTimer = 0f;
        coyoteTimer = 0f;
        syncTransforms();
    }

    public void refreshPhysics() {
        // Sem necessidade de recriar corpos Bullet: as colisões AABB leem logo o bloco partido no frame seguinte
    }
}

