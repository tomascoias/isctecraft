package jogo;

import com.jme3.app.SimpleApplication;
import com.jme3.bullet.BulletAppState;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.system.AppSettings;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import jogo.appstate.FirstPersonArmAppState;
import jogo.appstate.InputAppState;
import jogo.appstate.NpcAppState;
import jogo.appstate.PlayerAppState;
import jogo.appstate.WorldAppState;
import jogo.appstate.HudAppState;
import jogo.appstate.RenderAppState;
import jogo.appstate.InteractionAppState;
import jogo.engine.BlockBreakListener;
import jogo.engine.GameRegistry;
import jogo.engine.RenderIndex;
import jogo.framework.math.Vec3;
import jogo.inventory.*;
import jogo.voxel.generation.Biome;
import java.util.List;
import java.util.Map;
import java.util.Random;

import jogo.gameobject.character.NPC;
import jogo.gameobject.character.NpcFactory;
import jogo.gameobject.character.NpcType;
import jogo.gameobject.character.Player;
import jogo.gameobject.item.*;
import jogo.persistence.HighscoreEntry;
import jogo.persistence.HighscoreManager;
import jogo.persistence.PersistenceException;
import jogo.persistence.SaveGameData;
import jogo.persistence.SaveGameManager;
import jogo.voxel.VoxelPalette;
import jogo.voxel.VoxelWorld;

import jogo.crafting.RecipeBook;
import jogo.gameobject.GameObject;
import jogo.appstate.CraftingMenuAppState;
import jogo.engine.CraftingScreen;
import jogo.voxel.generation.HouseBuilder;

/**
 * Main application entry.
 */
public class Jogo extends SimpleApplication {

    public static void main(String[] args) {

        // LWJGL's legacy memory backend uses deprecated sun.misc.Unsafe APIs.
        // FFM is available on Java 25+; preserve explicit user backend choices.
        if (Runtime.version().feature() >= 25
                && System.getProperty("org.lwjgl.system.memoryBackend") == null) {
            System.setProperty("org.lwjgl.system.memoryBackend", "ffm");
        }
        Jogo app = new Jogo();
        // AWT dialogs conflict with LWJGL first-thread startup on macOS.
        boolean isMac = System.getProperty("os.name").toLowerCase(java.util.Locale.ROOT).contains("mac");
        app.setShowSettings(!isMac);
        AppSettings settings = new AppSettings(true);
        settings.setTitle("IscteCraft");
        settings.setWidth(1280);
        settings.setHeight(720);
        settings.setGammaCorrection(true); // enable sRGB gamma-correct rendering
        app.setSettings(settings);
        app.start();
    }

    private BulletAppState bulletAppState;
    private WorldAppState world;
    private GameRegistry registry;
    private Inventory playerInventory;
    private RecipeBook recipeBook;
    private CraftingScreen craftingScreen;
    private PlayerAppState playerAppState;
    private HudAppState hudAppState;
    private InputAppState input;
    private static final long MUSHROOM_RANDOM_SEED = 98765L;

    private static final int MUSHROOM_GRID_STEP = 16;

    private static final double MUSHROOM_FOREST_CHANCE = 0.08;
    private static final double MUSHROOM_PLAINS_CHANCE = 0.03;
    private boolean objectsPlaced = false;

    private SaveGameManager saveGameManager = new SaveGameManager("saves");
    private HighscoreManager highscoreManager = new HighscoreManager("saves/highscores.txt", 10);

    @Override
    public void simpleInitApp() {
        // Esconde o painel técnico grande de debug mas mantém o contador de FPS visível
        setDisplayStatView(false);
        setDisplayFps(true);

        // disable flyCam, we manage camera ourselves
        flyCam.setEnabled(false);
        inputManager.setCursorVisible(false);
        viewPort.setBackgroundColor(new ColorRGBA(0.60f, 0.78f, 1.0f, 1f)); // sky-like

        // Physics
        bulletAppState = new BulletAppState();
        stateManager.attach(bulletAppState);
        bulletAppState.setDebugEnabled(false);
        PhysicsSpace physicsSpace = bulletAppState.getPhysicsSpace();

        // AppStates (order matters a bit: input -> world -> render -> interaction -> player -> arm)
        input = new InputAppState();
        stateManager.attach(input);

        world = new WorldAppState(rootNode, assetManager, physicsSpace, cam, input);
        stateManager.attach(world);

        // Engine registry and render layers
        registry = new GameRegistry();
        RenderIndex renderIndex = new RenderIndex();
        stateManager.attach(new RenderAppState(rootNode, assetManager, registry, renderIndex));
        InteractionAppState interaction = new InteractionAppState(rootNode, cam, input, renderIndex, world);
        stateManager.attach(interaction);

        // Demo objects & inventory
        playerInventory = new Inventory(6);
        recipeBook = RecipeBook.createDefault();
        CraftingMenuAppState craftingMenu = new CraftingMenuAppState(input);
        stateManager.attach(craftingMenu);
        craftingScreen = craftingMenu;

        playerAppState = new PlayerAppState(rootNode, assetManager, cam, input, physicsSpace, world);
        playerAppState.setInventory(playerInventory);
        playerAppState.getPlayer().setInventory(playerInventory);
        interaction.setPlayerAppState(playerAppState);
        stateManager.attach(playerAppState);

        // First-person arm + equipped 3D pickaxe attached after PlayerAppState
        stateManager.attach(new FirstPersonArmAppState(rootNode, assetManager, cam, input, playerAppState));

        // HUD (crosshair, reactive health bar, hit check, mining bar, pickup toast, radar & mini-inventory)
        hudAppState = new HudAppState(guiNode, assetManager, playerAppState.getPlayer());
        hudAppState.setInventory(playerInventory);
        hudAppState.setWorldAppState(world);
        hudAppState.setRegistry(registry);
        hudAppState.configureTargetPrompt(rootNode, cam, input, renderIndex);
        playerAppState.setHudNotifier(hudAppState);
        stateManager.attach(hudAppState);

        // Carrega tabela de highscores existente (se houver)
        try {
            highscoreManager.load();
        } catch (PersistenceException e) {
            hudAppState.showMessage("Aviso highscores: " + e.getMessage());
        }

        // Decorador sobre BlockCollector (sem alterar o ficheiro da Pessoa 2) para dar feedback no HUD ao recolher blocos
        final BlockBreakListener baseCollector = new BlockCollector(playerInventory);
        world.setBlockBreakListener(new BlockBreakListener() {
            @Override
            public void onBlockBroken(byte blockId) {
                ItemType drop = BlockDrops.dropFor(blockId);
                int before = drop != null ? playerInventory.count(drop) : 0;
                baseCollector.onBlockBroken(blockId);
                if (drop != null) {
                    int after = playerInventory.count(drop);
                    if (after > before) {
                        hudAppState.showPickup("+" + (after - before) + " " + drop.getDisplayName()
                                + " (Total: " + after + ")", false);
                    } else {
                        hudAppState.showPickup("Inventário cheio! Sem espaço para " + drop.getDisplayName(), true);
                    }
                }
            }
        });

        // NPC AI update loop + Queue-based enemy respawner
        stateManager.attach(new NpcAppState(registry, playerAppState, world, hudAppState, playerInventory));
    }

    @Override
    public void simpleUpdate(float tpf) {
        if (!objectsPlaced && world.getVoxelWorld() != null) {
            placeObjects();
            generateNaturalMushrooms();
            placeNpcs();
            objectsPlaced = true;
        }
        if (input != null && input.consumeDropRequested()) {
            dropFromInventory();
        }
        if (input != null && input.consumeSaveRequested()) {
            saveCurrentGame("slot1");
        }
        if (input != null && input.consumeLoadRequested()) {
            loadSavedGame("slot1");
        }
        if (input != null && input.consumeHighscoreRequested()) {
            registerAndShowHighscores();
        }
    }

    private void saveCurrentGame(String slotName) {
        try {
            SaveGameData data = new SaveGameData();
            data.setSeed(12345L);

            Player player = playerAppState.getPlayer();
            data.setPlayerHealth(player.getHealth());
            data.setEnemiesDefeated(player.getEnemiesDefeated());

            Vec3 pos = player.getPosition();
            if (pos != null) {
                data.setPlayerX(pos.x);
                data.setPlayerY(pos.y);
                data.setPlayerZ(pos.z);
            }

            for (ItemType type : ItemType.values()) {
                int qty = playerInventory.count(type);
                if (qty > 0) {
                    data.putInventoryItem(type.name(), qty);
                }
            }

            saveGameManager.saveGame(slotName, data);
            hudAppState.showMessage("Jogo guardado em " + slotName + " (F9 para carregar).");
        } catch (PersistenceException e) {
            hudAppState.showMessage("Erro ao guardar: " + e.getMessage());
        }
    }

    private void loadSavedGame(String slotName) {
        try {
            SaveGameData data = saveGameManager.loadGame(slotName);

            Player player = playerAppState.getPlayer();
            if (data.getPlayerHealth() > 0) {
                player.setHealth(data.getPlayerHealth());
            }
            playerAppState.teleportTo(data.getPlayerX(), data.getPlayerY(), data.getPlayerZ());

            VoxelWorld vw = world.getVoxelWorld();
            if (vw != null) {
                for (Map.Entry<String, Integer> entry : data.getBlockChanges().entrySet()) {
                    String[] c = entry.getKey().split(",");
                    if (c.length == 3) {
                        int bx = Integer.parseInt(c[0]);
                        int by = Integer.parseInt(c[1]);
                        int bz = Integer.parseInt(c[2]);
                        vw.setBlock(bx, by, bz, entry.getValue().byteValue());
                    }
                }
                vw.rebuildDirtyChunks(bulletAppState.getPhysicsSpace());
            }

            for (Map.Entry<String, Integer> entry : data.getInventoryItems().entrySet()) {
                try {
                    ItemType type = ItemType.valueOf(entry.getKey());
                    int current = playerInventory.count(type);
                    int diff = entry.getValue() - current;
                    if (diff > 0) {
                        playerInventory.add(type, diff);
                    }
                } catch (IllegalArgumentException | jogo.exceptions.GameExceptions.InventoryFullException ex) {
                    hudAppState.showMessage("Aviso ao repor item: " + entry.getKey());
                }
            }

            hudAppState.showMessage("Save carregado de " + slotName + ".");
        } catch (PersistenceException e) {
            hudAppState.showMessage("Erro ao carregar: " + e.getMessage());
        }
    }

    private void registerAndShowHighscores() {
        try {
            Player player = playerAppState.getPlayer();
            int kills = player.getEnemiesDefeated();
            int score = kills * 100 + player.getHealth();
            highscoreManager.addEntry(new HighscoreEntry("Jogador", score, 0, kills));

            List<HighscoreEntry> top = highscoreManager.getTopEntries();
            if (!top.isEmpty()) {
                hudAppState.showMessage("Top 1: " + top.get(0).toString());
            }
        } catch (PersistenceException e) {
            hudAppState.showMessage("Erro nos highscores: " + e.getMessage());
        }
    }

    private void placeObjects() {
        for (int i = 0; i < 6; i++) {
            placeOnGround(new Mushroom(playerInventory, registry), -2f - i);
        }
        placeHouse();
    }

    /** Spawn da casa com a mesa de crafting, dois baús e a placa à entrada. */
    private void placeHouse() {
        Vector3f spawn = world.getRecommendedSpawnPosition();
        int x0 = (int) Math.floor(spawn.x) + 5;
        int z0 = (int) Math.floor(spawn.z) - 11;

        VoxelWorld vw = world.getVoxelWorld();
        int floorY = HouseBuilder.build(vw, x0, z0);
        vw.rebuildDirtyChunks(bulletAppState.getPhysicsSpace());

        float y = floorY + 1.3f;                      // Mesmo critério do placeOnGround
        float backZ = z0 + 1.5f;                      // Encostados à parede do fundo

        placeAt(new Chest(playerInventory, ItemType.STONE, 5), x0 + 1.5f, y, backZ);
        placeAt(new CraftingTable(recipeBook, playerInventory, craftingScreen), x0 + 3.5f, y, backZ);
        placeAt(new Chest(playerInventory, ItemType.MUSHROOM, 3), x0 + 5.5f, y, backZ);

        placeAt(new Door(), HouseBuilder.doorX(x0) + 0.5f, y, z0 + HouseBuilder.DEPTH - 0.5f);

        float signX = x0 + 5.5f;
        float signZ = z0 + HouseBuilder.DEPTH + 0.5f;
        placeAt(new Sign("Casa de crafting: lá dentro tens a mesa (madeira -> ferramentas) e baús com pedra e cogumelos."), signX, findTerrainGroundY(vw, (int) Math.floor(signX), (int) Math.floor(signZ)) + 1.3f, signZ);
    }

    private void placeAt(GameObject object, float x, float y, float z) {
        object.setPosition(x, y, z);
        if (object instanceof Item item) {
            item.setHudNotifier(hudAppState);
        }
        registry.add(object);
        System.out.println(object.getName() + " colocado em " + x + ", " + y + ", " + z);
    }

    /** Drop do ultimo item do invetario. {Q: 1U | Shift+Q: Piha Inteira} */
    private void dropFromInventory() {
        Player player = playerAppState.getPlayer();
        if (!player.isAlive()) {
            return;
        }
        ItemStack dropped = playerInventory.dropSlot(input.getSelectedInventorySlot(), input.isSprinting());
        if (dropped == null) {
            hudAppState.showMessage("Não tens nada para largar.");
            return;
        }
        VoxelWorld vw = world.getVoxelWorld();
        Vec3 pos = player.getPosition();
        Vector3f dir = cam.getDirection();
        float x = pos.x + dir.x * 1.3f;
        float z = pos.z + dir.z * 1.3f;

        // Se a frente estiver tapada por um bloco, larga aos pés
        if (vw.isBlockSolid((int) Math.floor(x), (int) Math.floor(pos.y + 0.5f), (int) Math.floor(z))) {
            x = pos.x;
            z = pos.z;
        }
        int by = (int) Math.floor(pos.y + 0.5f);
        while (by > 0 && !vw.isBlockSolid((int) Math.floor(x), by, (int) Math.floor(z))) {
            by--;
        }

        DroppedItem item = new DroppedItem(dropped.getType(), dropped.getQuantity(), playerInventory, registry);
        placeAt(item, x, by + 1.2f, z);
        hudAppState.showMessage("Largaste " + dropped.getQuantity() + "x " + dropped.getType().getDisplayName() + " (E para apanhar).");
    }

    /**
     /**
     * Gera cogumelos naturalmente.*/
    private void generateNaturalMushrooms() {
        VoxelWorld vw = world.getVoxelWorld();
        Random random = new Random(MUSHROOM_RANDOM_SEED);

        for (int x = 5; x < vw.getSizeX() - 5; x += MUSHROOM_GRID_STEP) {
            for (int z = 5; z < vw.getSizeZ() - 5; z += MUSHROOM_GRID_STEP) {

                int mushroomX = x + random.nextInt(5);
                int mushroomZ = z + random.nextInt(5);

                Biome biome = vw.getBiomeAt(mushroomX, mushroomZ);

                double spawnChance;

                if (biome == Biome.FOREST) {
                    spawnChance = MUSHROOM_FOREST_CHANCE;
                } else if (biome == Biome.PLAINS) {
                    spawnChance = MUSHROOM_PLAINS_CHANCE;
                } else {
                    continue;
                }

                if (random.nextDouble() < spawnChance) {

                    int groundY = findTerrainGroundY(vw, mushroomX, mushroomZ);

                    if (groundY < 0) {
                        continue;
                    }

                    Mushroom mushroom = new Mushroom(playerInventory, registry);

                    mushroom.setPosition(
                            mushroomX + 0.5f,
                            groundY + 1.3f,
                            mushroomZ + 0.5f
                    );

                    mushroom.setHudNotifier(hudAppState);
                    registry.add(mushroom);
                }
            }
        }
    }

    private void placeNpcs() {
        // Aliados posicionados na clareira fora do perímetro da casa (x >= spawn.x + 5)
        placeNpcOnGround(NpcFactory.createNpc(NpcType.HEALER, playerAppState.getPlayer(), playerInventory), -4.5f, -6f);
        placeNpcOnGround(NpcFactory.createNpc(NpcType.MERCHANT, playerAppState.getPlayer(), playerInventory), 0.5f, -6f);
        placeNpcOnGround(NpcFactory.createNpc(NpcType.ZOMBIE, playerAppState.getPlayer(), playerInventory), -6f, -15f);
        placeNpcOnGround(NpcFactory.createNpc(NpcType.SKELETON, playerAppState.getPlayer(), playerInventory), 7f, -18f);
    }

    private void placeOnGround(GameObject object, float offsetX) {
        Vector3f spawn = world.getRecommendedSpawnPosition();
        float x = spawn.x + offsetX;
        float z = spawn.z - 2f;   // 2 blocos à frente de onde nasces
        int groundY = world.getVoxelWorld().getTopSolidY((int) x, (int) z);

        object.setPosition(x, groundY + 1.3f, z);   // pousado em cima do chão
        if (object instanceof Item item) {
            item.setHudNotifier(hudAppState);       // os itens dão feedback no HUD
        }
        registry.add(object);
        System.out.println(object.getName() + " colocado em " + x + ", " + (groundY + 1.3f) + ", " + z);
    }

    private void placeNpcOnGround(NPC npc, float offsetX, float offsetZ) {
        Vector3f spawn = world.getRecommendedSpawnPosition();
        float x = spawn.x + offsetX;
        float z = spawn.z + offsetZ;
        VoxelWorld vw = world.getVoxelWorld();
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        int groundY = findTerrainGroundY(vw, bx, bz);
        float y = (groundY >= 0 ? groundY + 1.0f : spawn.y);

        npc.setPosition(x, y, z);
        npc.setHudNotifier(hudAppState);
        registry.add(npc);
        System.out.println(npc.getName() + " colocado em " + x + ", " + y + ", " + z);
    }

    /**
     * Procura o bloco de solo caminhável (ignorando folhas e troncos de árvores),
     * garantindo que nenhum NPC nasce em cima de uma copa mesmo se a seed do terreno mudar.
     */
    private int findTerrainGroundY(VoxelWorld vw, int x, int z) {
        int top = vw.getTopSolidY(x, z);
        for (int y = top; y >= 0; y--) {
            byte id = vw.getBlock(x, y, z);
            if (id == VoxelPalette.GRASS_ID || id == VoxelPalette.DIRT_ID
                    || id == VoxelPalette.STONE_ID || id == VoxelPalette.SAND_ID) {
                if (!vw.isBlockSolid(x, y + 1, z) && !vw.isBlockSolid(x, y + 2, z)) {
                    return y;
                }
            }
        }
        return top;
    }
}

