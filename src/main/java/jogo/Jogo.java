package jogo;

import com.jme3.app.SimpleApplication;
import com.jme3.bullet.BulletAppState;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.system.AppSettings;
import com.jme3.math.ColorRGBA;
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
import jogo.voxel.generation.Biome;
import java.util.Random;

import jogo.gameobject.character.NPC;
import jogo.gameobject.character.NpcFactory;
import jogo.gameobject.character.NpcType;
import jogo.gameobject.item.*;
import jogo.inventory.BlockDrops;
import jogo.inventory.Inventory;
import jogo.inventory.ItemType;
import com.jme3.math.Vector3f;
import jogo.inventory.BlockCollector;
import jogo.voxel.VoxelPalette;
import jogo.voxel.VoxelWorld;

import jogo.crafting.RecipeBook;
import jogo.gameobject.GameObject;
import jogo.appstate.CraftingMenuAppState;
import jogo.engine.CraftingScreen;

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
    private boolean objectsPlaced = false;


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
        InputAppState input = new InputAppState();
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
    }
    private void placeObjects() {
        placeOnGround(new Chest(playerInventory), 0f);
        placeOnGround(new CraftingTable(recipeBook, playerInventory, craftingScreen), 2f);
        for (int i = 0; i < 6; i++) {
            placeOnGround(new Mushroom(playerInventory, registry), -2f - i);
        }
        placeOnGround(new Door(), 4f);
        placeOnGround(new Sign("A mesa de crafting transforma madeira em ferramentas. Parte árvores!"), 6f);
    }
    /**
     * Gera mushrooms nas regiões de floresta.
     */
    private void generateNaturalMushrooms() {

        VoxelWorld vw = world.getVoxelWorld();

        Random random = new Random(12345L + 98765L);

        for (int x = 5; x < 315; x += 12) {
            for (int z = 5; z < 315; z += 12) {

                int mushroomX = x + random.nextInt(5);
                int mushroomZ = z + random.nextInt(5);

                // Só gerar mushrooms nas florestas.
                if (vw.getBiomeAt(mushroomX, mushroomZ) != Biome.FOREST) {
                    continue;
                }

                // Probabilidade de aparecer um mushroom.
                if (random.nextDouble() < 0.20) {

                    int groundY = findTerrainGroundY(
                            vw,
                            mushroomX,
                            mushroomZ
                    );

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
        placeNpcOnGround(NpcFactory.createNpc(NpcType.HEALER, playerAppState.getPlayer(), playerInventory), -3f, -6f);
        placeNpcOnGround(NpcFactory.createNpc(NpcType.MERCHANT, playerAppState.getPlayer(), playerInventory), 3f, -6f);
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
            if (id == VoxelPalette.GRASS_ID || id == VoxelPalette.DIRT_ID || id == VoxelPalette.STONE_ID) {
                if (!vw.isBlockSolid(x, y + 1, z) && !vw.isBlockSolid(x, y + 2, z)) {
                    return y;
                }
            }
        }
        return top;
    }
}
