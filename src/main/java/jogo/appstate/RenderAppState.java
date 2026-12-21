package jogo.appstate;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.shape.Box;
import com.jme3.scene.shape.Cylinder;
import jogo.engine.GameRegistry;
import jogo.engine.RenderIndex;
import jogo.framework.math.Vec3;
import jogo.gameobject.GameObject;
import jogo.gameobject.character.HealerAlly;
import jogo.gameobject.character.MerchantAlly;
import jogo.gameobject.character.NPC;
import jogo.gameobject.character.Player;
import jogo.gameobject.character.SkeletonEnemy;
import jogo.gameobject.character.ZombieEnemy;
import jogo.gameobject.item.*;

import java.awt.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import jogo.inventory.ItemType;
import jogo.voxel.generation.HouseBuilder;
import jogo.inventory.ItemStack;

public class RenderAppState extends BaseAppState {

    private static final ColorRGBA HIT_FLASH_COLOR = new ColorRGBA(1.0f, 0.22f, 0.22f, 1f);

    private final Node rootNode;
    private final AssetManager assetManager;
    private final GameRegistry registry;
    private final RenderIndex renderIndex;

    private Node gameNode;
    private final Map<GameObject, Spatial> instances = new HashMap<>();
    private final Map<NPC, NpcMaterialSet> npcMaterials = new HashMap<>();

    public RenderAppState(Node rootNode, AssetManager assetManager, GameRegistry registry, RenderIndex renderIndex) {
        this.rootNode = rootNode;
        this.assetManager = assetManager;
        this.registry = registry;
        this.renderIndex = renderIndex;
    }

    @Override
    protected void initialize(Application app) {
        gameNode = new Node("GameObjects");
        rootNode.attachChild(gameNode);
    }

    @Override
    public void update(float tpf) {
        var current = registry.getAll();
        Set<GameObject> alive = new HashSet<>(current);

        for (GameObject obj : current) {
            Spatial s = instances.get(obj);
            if (s == null) {
                s = createSpatialFor(obj);
                if (s != null) {
                    gameNode.attachChild(s);
                    instances.put(obj, s);
                    renderIndex.register(s, obj);
                }
            }
            if (s != null) {
                Vec3 p = obj.getPosition();
                s.setLocalTranslation(new Vector3f(p.x, p.y, p.z));
                if (obj instanceof NPC npc) {
                    s.setLocalRotation(new Quaternion().fromAngleAxis(npc.getFacingYaw(), Vector3f.UNIT_Y));
                    updateNpcHitFlash(npc);
                } else if (obj instanceof Door door) {
                    s.setLocalRotation(new Quaternion().fromAngleAxis(door.getYaw(), Vector3f.UNIT_Y));
                }
            }
        }

        // Cleanup: remove spatials for objects no longer in registry
        var it = instances.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            if (!alive.contains(e.getKey())) {
                Spatial s = e.getValue();
                renderIndex.unregister(s);
                if (s.getParent() != null) s.removeFromParent();
                if (e.getKey() instanceof NPC npc) {
                    npcMaterials.remove(npc);
                }
                it.remove();
            }
        }
    }

    private void updateNpcHitFlash(NPC npc) {
        NpcMaterialSet mats = npcMaterials.get(npc);
        if (mats == null) {
            return;
        }
        boolean flashing = npc.isHitFlashing();
        if (flashing == mats.currentlyFlashing) {
            return;
        }
        mats.currentlyFlashing = flashing;
        if (flashing) {
            applyColor(mats.bodyMat, HIT_FLASH_COLOR);
            applyColor(mats.headMat, HIT_FLASH_COLOR);
            applyColor(mats.accentMat, HIT_FLASH_COLOR);
        } else {
            applyColor(mats.bodyMat, mats.bodyColor);
            applyColor(mats.headMat, mats.headColor);
            applyColor(mats.accentMat, mats.accentColor);
        }
    }

    private Spatial createSpatialFor(GameObject obj) {
        if (obj instanceof Player) {
            Geometry g = new Geometry(obj.getName(), new Cylinder(16, 16, 0.35f, 1.4f, true));
            g.setMaterial(colored(ColorRGBA.Green));
            return g;
        } else if (obj instanceof NPC npc) {
            return createNpcVisual(npc);
        } else if (obj instanceof Item item) {
            return createItemVisual(item);
        }
        return null;
    }

    private Spatial createNpcVisual(NPC npc) {
        ColorRGBA bodyColor;
        ColorRGBA headColor;
        ColorRGBA accentColor;
        ColorRGBA eyeColor;
        if (npc instanceof HealerAlly) {
            bodyColor = new ColorRGBA(0.12f, 0.80f, 0.72f, 1f);   // Ciano vivo (Curandeiro)
            headColor = new ColorRGBA(0.92f, 0.84f, 0.72f, 1f);   // Rosto claro
            accentColor = new ColorRGBA(0.95f, 0.98f, 0.98f, 1f); // Faixa branca de curandeiro
            eyeColor = new ColorRGBA(0.12f, 0.24f, 0.30f, 1f);
        } else if (npc instanceof MerchantAlly) {
            bodyColor = new ColorRGBA(0.20f, 0.45f, 0.92f, 1f);   // Azul real (Mercador)
            headColor = new ColorRGBA(0.92f, 0.80f, 0.62f, 1f);   // Rosto
            accentColor = new ColorRGBA(0.95f, 0.78f, 0.20f, 1f); // Faixa dourada
            eyeColor = new ColorRGBA(0.14f, 0.14f, 0.18f, 1f);
        } else if (npc instanceof ZombieEnemy) {
            bodyColor = new ColorRGBA(0.75f, 0.16f, 0.16f, 1f);   // Vermelho (Zombie)
            headColor = new ColorRGBA(0.32f, 0.68f, 0.24f, 1f);   // Cabeça verde de zombie
            accentColor = new ColorRGBA(0.22f, 0.22f, 0.25f, 1f);
            eyeColor = new ColorRGBA(0.95f, 0.12f, 0.12f, 1f);    // Olhos vermelhos hostis
        } else if (npc instanceof SkeletonEnemy) {
            bodyColor = new ColorRGBA(0.88f, 0.86f, 0.80f, 1f);   // Osso claro (Esqueleto)
            headColor = new ColorRGBA(0.95f, 0.94f, 0.90f, 1f);   // Crânio claro
            accentColor = new ColorRGBA(0.92f, 0.45f, 0.10f, 1f); // Detalhe laranja
            eyeColor = new ColorRGBA(0.10f, 0.10f, 0.12f, 1f);    // Órbitas escuras
        } else {
            bodyColor = npc.isHostile() ? ColorRGBA.Red : ColorRGBA.Blue;
            headColor = ColorRGBA.White;
            accentColor = ColorRGBA.Gray;
            eyeColor = ColorRGBA.Black;
        }

        Node npcNode = new Node(npc.getName());

        Material bodyMat = colored(bodyColor);
        Material accentMat = colored(accentColor);
        Material headMat = colored(headColor);
        Material eyeMat = colored(eyeColor);

        Geometry body = new Geometry(npc.getName() + "_Body", new Cylinder(14, 14, 0.30f, 1.15f, true));
        body.rotate(FastMath.HALF_PI, 0f, 0f);
        body.setLocalTranslation(0f, 0.58f, 0f);
        body.setMaterial(bodyMat);
        npcNode.attachChild(body);

        Geometry belt = new Geometry(npc.getName() + "_Accent", new Box(0.32f, 0.10f, 0.32f));
        belt.setLocalTranslation(0f, 0.88f, 0f);
        belt.setMaterial(accentMat);
        npcNode.attachChild(belt);

        Geometry head = new Geometry(npc.getName() + "_Head", new Box(0.24f, 0.24f, 0.24f));
        head.setLocalTranslation(0f, 1.44f, 0f);
        head.setMaterial(headMat);
        npcNode.attachChild(head);

        // Olhos na face +Z da cabeça para tornar evidente para onde o NPC está a olhar/andar
        Geometry leftEye = new Geometry(npc.getName() + "_EyeL", new Box(0.045f, 0.045f, 0.02f));
        leftEye.setLocalTranslation(-0.09f, 1.48f, 0.245f);
        leftEye.setMaterial(eyeMat);
        npcNode.attachChild(leftEye);

        Geometry rightEye = new Geometry(npc.getName() + "_EyeR", new Box(0.045f, 0.045f, 0.02f));
        rightEye.setLocalTranslation(0.09f, 1.48f, 0.245f);
        rightEye.setMaterial(eyeMat);
        npcNode.attachChild(rightEye);

        npcMaterials.put(npc, new NpcMaterialSet(bodyMat, headMat, accentMat, bodyColor, headColor, accentColor));
        return npcNode;
    }

    private Spatial createItemVisual(Item item) {
        Node itemNode = new Node(item.getName());

        if (item instanceof Chest) {
            Geometry base = new Geometry("Chest_Base", new Box(0.42f, 0.30f, 0.34f));
            base.setMaterial(colored(new ColorRGBA(0.58f, 0.34f, 0.14f, 1f)));
            itemNode.attachChild(base);

            Geometry latch = new Geometry("Chest_Latch", new Box(0.08f, 0.10f, 0.36f));
            latch.setLocalTranslation(0f, 0.04f, 0f);
            latch.setMaterial(colored(new ColorRGBA(0.95f, 0.80f, 0.20f, 1f)));
            itemNode.attachChild(latch);
            return itemNode;
        }

        else if (item instanceof CraftingTable) {
            Geometry table = new Geometry("Crafting_Base", new Box(0.42f, 0.34f, 0.42f));
            table.setMaterial(colored(new ColorRGBA(0.72f, 0.50f, 0.25f, 1f)));
            itemNode.attachChild(table);

            Geometry top = new Geometry("Crafting_Top", new Box(0.44f, 0.06f, 0.44f));
            top.setLocalTranslation(0f, 0.34f, 0f);
            top.setMaterial(colored(new ColorRGBA(0.38f, 0.24f, 0.12f, 1f)));
            itemNode.attachChild(top);
            return itemNode;
        }

        else if (item instanceof Mushroom) {
            Geometry stem = new Geometry("Mushroom_Stem", new Cylinder(10, 10, 0.10f, 0.26f, true));
            stem.rotate(FastMath.HALF_PI, 0f, 0f);
            stem.setLocalTranslation(0f, -0.14f, 0f);
            stem.setMaterial(colored(new ColorRGBA(0.94f, 0.90f, 0.82f, 1f)));
            itemNode.attachChild(stem);

            Geometry cap = new Geometry("Mushroom_Cap", new Box(0.24f, 0.11f, 0.24f));
            cap.setLocalTranslation(0f, 0.06f, 0f);
            cap.setMaterial(colored(new ColorRGBA(0.88f, 0.16f, 0.16f, 1f)));
            itemNode.attachChild(cap);
            return itemNode;
        }

       else  if (item instanceof Door) {
            Geometry panel = new Geometry("Door_Panel", new Box(Door.WIDTH / 2f, Door.HEIGHT / 2f, Door.THICKNESS / 2f));
            panel.setLocalTranslation(0f, Door.HEIGHT / 2f - 0.30f, 0f);
            panel.setMaterial(colored(new ColorRGBA(0.48f, 0.28f, 0.12f, 1f)));
            itemNode.attachChild(panel);

            Geometry handle = new Geometry("Door_Handle", new Box(0.06f, 0.06f, 0.12f));
            handle.setLocalTranslation(Door.WIDTH / 2f - 0.17f, 0.55f, 0f);
            handle.setMaterial(colored(new ColorRGBA(0.92f, 0.78f, 0.22f, 1f)));
            itemNode.attachChild(handle);
            return itemNode;
        }

        else if (item instanceof Sign) {
            Geometry post = new Geometry("Sign_Post", new Box(0.07f, 0.35f, 0.07f));
            post.setLocalTranslation(0f, 0.05f, 0f);
            post.setMaterial(colored(new ColorRGBA(0.45f, 0.28f, 0.12f, 1f)));
            itemNode.attachChild(post);

            Geometry board = new Geometry("Sign_Board", new Box(0.48f, 0.24f, 0.06f));
            board.setLocalTranslation(0f, 0.52f, 0f);
            board.setMaterial(colored(new ColorRGBA(0.76f, 0.58f, 0.34f, 1f)));
            itemNode.attachChild(board);
            return itemNode;
        }

        else if (item instanceof DroppedItem dropped) {
            Geometry cube = new Geometry("Dropped_Item", new Box(0.18f, 0.18f, 0.18f));
            cube.setMaterial(colored(colorForItem(dropped.getItemType())));
            itemNode.attachChild(cube);
            return itemNode;
        }

        Geometry g = new Geometry(item.getName(), new Box(0.3f, 0.3f, 0.3f));
        g.setMaterial(colored(ColorRGBA.Yellow));
        return g;
    }

    // Diferenciar o bloco (COR)
    private ColorRGBA colorForItem(ItemType type) {
        return switch (type) {
            case DIRT -> new ColorRGBA(0.45f, 0.30f, 0.16f, 1f);
            case STONE, STONE_PICKAXE -> new ColorRGBA(0.55f, 0.55f, 0.58f, 1f);
            case WOOD -> new ColorRGBA(0.40f, 0.26f, 0.12f, 1f);
            case SAND -> new ColorRGBA(0.90f, 0.82f, 0.55f, 1f);
            case PLANKS, STICK, WOODEN_PICKAXE -> new ColorRGBA(0.72f, 0.50f, 0.25f, 1f);
            case MUSHROOM, MUSHROOM_SOUP -> new ColorRGBA(0.88f, 0.16f, 0.16f, 1f);
            case CACTUS -> new ColorRGBA(0.20f, 0.55f, 0.22f, 1f);
        };
    }

    private Material colored(ColorRGBA color) {
        Material m = new Material(assetManager, "Common/MatDefs/Light/Lighting.j3md");
        m.setBoolean("UseMaterialColors", true);
        applyColor(m, color);
        m.setColor("Specular", ColorRGBA.White.mult(0.12f));
        m.setFloat("Shininess", 8f);
        return m;
    }

    private void applyColor(Material m, ColorRGBA color) {
        m.setColor("Diffuse", color.clone());
        m.setColor("Ambient", color.clone());
    }

    @Override
    protected void cleanup(Application app) {
        if (gameNode != null) {
            gameNode.removeFromParent();
            gameNode = null;
        }
        instances.clear();
        npcMaterials.clear();
    }

    @Override
    protected void onEnable() { }

    @Override
    protected void onDisable() { }

    private static class NpcMaterialSet {
        final Material bodyMat;
        final Material headMat;
        final Material accentMat;
        final ColorRGBA bodyColor;
        final ColorRGBA headColor;
        final ColorRGBA accentColor;
        boolean currentlyFlashing = false;

        NpcMaterialSet(Material bodyMat, Material headMat, Material accentMat,
                       ColorRGBA bodyColor, ColorRGBA headColor, ColorRGBA accentColor) {
            this.bodyMat = bodyMat;
            this.headMat = headMat;
            this.accentMat = accentMat;
            this.bodyColor = bodyColor;
            this.headColor = headColor;
            this.accentColor = accentColor;
        }
    }
}
