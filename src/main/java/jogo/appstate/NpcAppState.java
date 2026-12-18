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
import jogo.inventory.Inventory;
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
            int groundY = findWalkableGroundY(vw, bx, bz, (int) Math.floor(p.y));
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

        int walkableY = findWalkableGroundY(vw, bx, bz, (int) Math.floor(previousPos.y));
        if (walkableY < 0) {
            npc.setPosition(previousPos);
            return;
        }
        npc.setPosition(pos.x, walkableY + 1.0f, pos.z);
    }

    private int findWalkableGroundY(VoxelWorld vw, int x, int z, int currentFootY) {
        int topSolid = vw.getTopSolidY(x, z);
        if (topSolid < 0) {
            return -1;
        }
        int maxSearchY = Math.min(topSolid, currentFootY + 2);
        int minSearchY = Math.max(0, currentFootY - 4);
        for (int y = maxSearchY; y >= minSearchY; y--) {
            if (vw.isBlockSolid(x, y, z)
                    && !vw.isBlockSolid(x, y + 1, z)
                    && !vw.isBlockSolid(x, y + 2, z)) {
                return y;
            }
        }
        return -1;
    }

    @Override
    protected void cleanup(Application app) { }

    @Override
    protected void onEnable() { }

    @Override
    protected void onDisable() { }
}
