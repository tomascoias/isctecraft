package jogo.appstate;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import jogo.engine.GameRegistry;
import jogo.engine.HudNotifier;
import jogo.framework.math.Vec3;
import jogo.gameobject.GameObject;
import jogo.gameobject.character.EnemyNPC;
import jogo.gameobject.character.NPC;
import jogo.gameobject.character.NpcFactory;
import jogo.gameobject.character.NpcSpawner;
import jogo.gameobject.character.NpcType;
import jogo.gameobject.character.Player;
import jogo.gameobject.item.Door;
import jogo.inventory.Inventory;
import jogo.voxel.VoxelPalette;
import jogo.voxel.VoxelWorld;

import java.util.Random;

/**
 * AppState responsável por executar o ciclo de IA ({@link NPC#updateAI(Player, float)})
 * de todos os NPCs registados, mantê-los assentes no solo caminhável, remover NPCs derrotados
 * e agendar novos inimigos através da fila FIFO {@link NpcSpawner}.
 */
public class NpcAppState extends BaseAppState {

    private static final float MAX_STEP_DT = 0.1f;

    private final GameRegistry registry;
    private final PlayerAppState playerAppState;
    private final WorldAppState world;
    private final HudNotifier hud;
    private final Inventory playerInventory;
    private final NpcSpawner spawner = new NpcSpawner();
    private final Random random = new Random();
    private boolean deathNotified = false;

    public NpcAppState(GameRegistry registry, PlayerAppState playerAppState, WorldAppState world,
                       HudNotifier hud, Inventory playerInventory) {
        this.registry = registry;
        this.playerAppState = playerAppState;
        this.world = world;
        this.hud = hud;
        this.playerInventory = playerInventory;
    }

    @Override
    protected void initialize(Application app) { }

    @Override
    public void update(float tpf) {
        Player player = playerAppState != null ? playerAppState.getPlayer() : null;
        if (player == null) {
            return;
        }

        if (!player.isAlive()) {
            if (!deathNotified) {
                deathNotified = true;
                if (hud != null) {
                    hud.showMessage("Ficaste sem vida! Carrega em R para renascer.");
                }
            }
        } else {
            deathNotified = false;
        }

        float dt = Math.min(tpf, MAX_STEP_DT);
        VoxelWorld vw = world != null ? world.getVoxelWorld() : null;

        for (GameObject obj : registry.getAll()) {
            if (obj instanceof NPC) {
                NPC npc = (NPC) obj;
                if (!npc.isAlive()) {
                    if (npc instanceof EnemyNPC) {
                        spawner.enqueue(((EnemyNPC) npc).getNpcType());
                    }
                    registry.remove(npc);
                    continue;
                }
                if (npc instanceof EnemyNPC enemy) {
                    enemy.setHasLineOfSight(hasLineOfSight(vw, enemy, player));
                }
                Vec3 prev = new Vec3(npc.getPosition().x, npc.getPosition().y, npc.getPosition().z);
                npc.updateAI(player, dt);
                resolveTerrainPosition(npc, prev, vw);
            }
        }

        // Verifica a fila FIFO de respawn de inimigos
        if (player.isAlive() && vw != null) {
            NpcType ready = spawner.pollNextSpawn(dt);
            if (ready != null) {
                spawnEnemyAroundPlayer(ready, player, vw);
            }
        }
    }

    private void spawnEnemyAroundPlayer(NpcType type, Player player, VoxelWorld vw) {
        Vec3 p = player.getPosition();
        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double dist = 14.0 + random.nextDouble() * 8.0;
            float sx = (float) (p.x + Math.cos(angle) * dist);
            float sz = (float) (p.z + Math.sin(angle) * dist);
            int bx = (int) Math.floor(sx);
            int bz = (int) Math.floor(sz);
            int groundY = findWalkableGroundY(vw, bx, bz, (int) Math.floor(p.y) - 1);
            if (groundY >= 0) {
                NPC spawned = NpcFactory.createNpc(type, player, playerInventory);
                spawned.setPosition(sx, groundY + 1.0f, sz);
                spawned.setHudNotifier(hud);
                registry.add(spawned);
                if (hud != null) {
                    hud.showMessage("Um novo " + spawned.getName() + " apareceu nas redondezas!");
                }
                return;
            }
        }
    }

    private void resolveTerrainPosition(NPC npc, Vec3 previousPos, VoxelWorld vw) {
        if (vw == null) {
            return;
        }
        Vec3 pos = npc.getPosition();
        int bx = (int) Math.floor(pos.x);
        int bz = (int) Math.floor(pos.z);

        // Impede NPCs de atravessar uma porta fechada
        if (isBlockedByClosedDoor(pos.x, pos.y, pos.z)) {
            npc.setPosition(previousPos);
            return;
        }

        // previousPos.y = groundY + 1.0f, logo o bloco onde o NPC assenta os pés está em floor(y) - 1
        int currentGroundY = (int) Math.floor(previousPos.y) - 1;
        int walkableY = findWalkableGroundY(vw, bx, bz, currentGroundY);
        if (walkableY < 0) {
            npc.setPosition(previousPos);
            return;
        }
        npc.setPosition(pos.x, walkableY + 1.0f, pos.z);
    }

    private int findWalkableGroundY(VoxelWorld vw, int x, int z, int currentGroundY) {
        int topSolid = vw.getTopSolidY(x, z);
        if (topSolid < 0) {
            return -1;
        }
        // Sobe no máximo 1 bloco de desnível (nunca trepa paredes/telhados de 3 blocos)
        int maxSearchY = Math.min(topSolid, currentGroundY + 1);
        int minSearchY = Math.max(0, currentGroundY - 3);
        for (int y = maxSearchY; y >= minSearchY; y--) {
            byte blockId = vw.getBlock(x, y, z);
            // Não permite caminhar sobre telhados/paredes de madeira, copas de árvores ou cactos
            if (blockId == VoxelPalette.WOOD_ID
                    || blockId == VoxelPalette.LEAVES_ID
                    || blockId == VoxelPalette.CACTUS_ID) {
                continue;
            }
            if (vw.isBlockSolid(x, y, z)
                    && !vw.isBlockSolid(x, y + 1, z)
                    && !vw.isBlockSolid(x, y + 2, z)) {
                return y;
            }
        }
        return -1;
    }

    /**
     * Verifica se existe linha de visão desobstruída (sem blocos sólidos nem porta fechada)
     * entre os olhos do inimigo e os olhos do jogador.
     */
    private boolean hasLineOfSight(VoxelWorld vw, NPC npc, Player player) {
        if (vw == null || player == null) {
            return true;
        }
        Vec3 from = npc.getPosition();
        Vec3 to = player.getPosition();
        if (Math.abs(from.y - to.y) > 2.4f) {
            return false;
        }

        float x0 = from.x;
        float y0 = from.y + 1.35f;
        float z0 = from.z;
        float dx = to.x - x0;
        float dy = (to.y + 1.45f) - y0;
        float dz = to.z - z0;
        float dist = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist < 0.35f) {
            return true;
        }

        float step = 0.25f;
        int steps = (int) (dist / step);
        for (int i = 1; i < steps; i++) {
            float t = (i * step) / dist;
            float sx = x0 + dx * t;
            float sy = y0 + dy * t;
            float sz = z0 + dz * t;
            if (vw.isBlockSolid((int) Math.floor(sx), (int) Math.floor(sy), (int) Math.floor(sz))) {
                return false;
            }
            if (isBlockedByClosedDoor(sx, sy, sz)) {
                return false;
            }
        }
        return true;
    }

    private boolean isBlockedByClosedDoor(float x, float y, float z) {
        for (GameObject obj : registry.getAll()) {
            if (obj instanceof Door door && !door.isOpen()) {
                Vec3 dp = door.getPosition();
                if (Math.abs(x - dp.x) <= 0.60f
                        && Math.abs(z - dp.z) <= 0.45f
                        && y >= dp.y - 0.5f && y <= dp.y + Door.HEIGHT + 0.2f) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    protected void cleanup(Application app) { }

    @Override
    protected void onEnable() { }

    @Override
    protected void onDisable() { }
}

