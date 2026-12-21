package jogo.appstate;

import com.jme3.asset.AssetManager;
import com.jme3.collision.CollisionResults;
import com.jme3.font.BitmapFont;
import com.jme3.font.BitmapText;
import com.jme3.material.Material;
import com.jme3.material.RenderState.BlendMode;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Ray;
import com.jme3.renderer.Camera;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.shape.Quad;
import jogo.engine.GameRegistry;
import jogo.engine.RenderIndex;
import jogo.gameobject.GameObject;
import jogo.gameobject.Interactable;
import jogo.gameobject.character.EnemyNPC;
import jogo.gameobject.character.HealerAlly;
import jogo.gameobject.character.MerchantAlly;
import jogo.gameobject.character.NPC;
import jogo.gameobject.character.NpcDistanceComparator;
import jogo.gameobject.character.Player;
import jogo.gameobject.item.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Componente auxiliar do HUD responsável pela dica contextual sob a mira (com estado de IA e barra de vida
 * para NPCs) e pelo radar do inimigo mais próximo calculado com {@link NpcDistanceComparator}.
 */
class HudTargetPanel {

    private static final float PROMPT_REACH = 5.5f;
    private static final float PROMPT_POLL_INTERVAL = 0.06f;
    private static final float RADAR_POLL_INTERVAL = 0.25f;

    private static final ColorRGBA BG_COLOR = new ColorRGBA(0.06f, 0.07f, 0.10f, 0.84f);
    private static final ColorRGBA BAR_TRACK_COLOR = new ColorRGBA(0.18f, 0.18f, 0.22f, 0.90f);
    private static final ColorRGBA PROMPT_TEXT_COLOR = new ColorRGBA(1.0f, 0.96f, 0.72f, 1.0f);
    private static final ColorRGBA TITLE_COLOR = new ColorRGBA(1.0f, 0.88f, 0.35f, 1.0f);
    private static final ColorRGBA SAFE_COLOR = new ColorRGBA(0.20f, 0.80f, 0.30f, 0.98f);
    private static final ColorRGBA ENEMY_HP_COLOR = new ColorRGBA(0.88f, 0.20f, 0.20f, 0.96f);
    private static final ColorRGBA ALLY_HP_COLOR = new ColorRGBA(0.16f, 0.78f, 0.78f, 0.96f);

    private final AssetManager assetManager;
    private final BitmapFont font;
    private final Node rootNode = new Node("HudTargetRoot");
    private final Node promptNode = new Node("HudTargetPrompt");
    private final Node radarNode = new Node("HudRadar");
    private final BitmapText radarText;

    private Node worldRootNode;
    private Camera cam;
    private InputAppState input;
    private RenderIndex renderIndex;
    private GameRegistry registry;

    private int screenW = 1280;
    private int screenH = 720;
    private float promptTimer = 0f;
    private float radarTimer = 0f;
    private String currentPromptKey = "";

    HudTargetPanel(AssetManager assetManager, BitmapFont font) {
        this.assetManager = assetManager;
        this.font = font;

        radarText = new BitmapText(font);
        radarText.setText("Radar: a procurar inimigos...");
        radarText.setSize(15f);
        radarText.setColor(ColorRGBA.White);

        radarNode.attachChild(createQuad("RadarBg", 320f, 30f, BG_COLOR));
        radarText.setLocalTranslation(12f, 23f, 1f);
        radarNode.attachChild(radarText);

        rootNode.attachChild(promptNode);
        rootNode.attachChild(radarNode);
    }

    Node getNode() {
        return rootNode;
    }

    void configure(Node worldRootNode, Camera cam, InputAppState input, RenderIndex renderIndex, GameRegistry registry) {
        this.worldRootNode = worldRootNode;
        this.cam = cam;
        this.input = input;
        this.renderIndex = renderIndex;
        this.registry = registry;
    }

    void layout(int screenW, int screenH) {
        this.screenW = screenW;
        this.screenH = screenH;
        radarNode.setLocalTranslation(screenW - 320f - 20f, 20f, 2f);
        this.currentPromptKey = "";
    }

    void update(float tpf, Player player, boolean isMining) {
        promptTimer += tpf;
        if (promptTimer >= PROMPT_POLL_INTERVAL) {
            promptTimer = 0f;
            updatePrompt(player, isMining);
        }

        radarTimer += tpf;
        if (radarTimer >= RADAR_POLL_INTERVAL) {
            radarTimer = 0f;
            updateNearestEnemyRadar(player);
        }
    }

    private void updatePrompt(Player player, boolean isMining) {
        if (worldRootNode == null || cam == null || renderIndex == null) {
            return;
        }
        GameObject target = null;
        boolean canInteract = (input == null || input.isMouseCaptured())
                && (player == null || player.isAlive())
                && !isMining;

        if (canInteract) {
            Spatial gameObjects = worldRootNode.getChild("GameObjects");
            if (gameObjects != null) {
                Ray ray = new Ray(cam.getLocation(), cam.getDirection().normalize());
                ray.setLimit(PROMPT_REACH);
                CollisionResults results = new CollisionResults();
                gameObjects.collideWith(ray, results);
                if (results.size() > 0) {
                    Spatial hit = results.getClosestCollision().getGeometry();
                    target = findRegistered(hit);
                }
            }
        }

        String text = target != null ? describeTarget(target) : "";
        String key = text;
        NPC npcTarget = null;
        if (target instanceof NPC) {
            npcTarget = (NPC) target;
            key = text + "|" + npcTarget.getState().name() + "|" + npcTarget.getHealth() + "/" + npcTarget.getMaxHealth();
        }

        if (!key.equals(currentPromptKey)) {
            currentPromptKey = key;
            rebuildPromptUi(text, npcTarget);
        }
    }

    private void updateNearestEnemyRadar(Player player) {
        if (registry == null || player == null) {
            return;
        }
        List<NPC> enemies = new ArrayList<>();
        for (GameObject obj : registry.getAll()) {
            if (obj instanceof EnemyNPC) {
                EnemyNPC enemy = (EnemyNPC) obj;
                if (enemy.isAlive()) {
                    enemies.add(enemy);
                }
            }
        }
        if (enemies.isEmpty()) {
            radarText.setText("Radar: zona limpa (respawn em breve)");
            radarText.setColor(SAFE_COLOR);
            return;
        }
        Collections.sort(enemies, new NpcDistanceComparator(player));
        NPC closest = enemies.get(0);
        int dist = (int) Math.round(closest.distanceXZ(player));
        radarText.setText("Inimigo mais perto: " + closest.getName() + " (" + dist + "m)");
        radarText.setColor(dist <= 10 ? ENEMY_HP_COLOR : TITLE_COLOR);
    }

    private String describeTarget(GameObject obj) {
        if (obj instanceof HealerAlly) {
            HealerAlly healer = (HealerAlly) obj;
            return "[E] " + healer.getName() + " [" + healer.getState().getLabel() + "] - Curar +" + healer.getHealAmount() + " HP";
        }
        if (obj instanceof MerchantAlly) {
            MerchantAlly merchant = (MerchantAlly) obj;
            return "[E] " + merchant.getName() + " [" + merchant.getState().getLabel() + "] - Trocar 2x Madeira -> 1x Sopa";
        }
        if (obj instanceof EnemyNPC) {
            EnemyNPC enemy = (EnemyNPC) obj;
            return "[E] " + enemy.getName() + " [" + enemy.getState().getLabel() + " | " + enemy.getHealth() + "/" + enemy.getMaxHealth() + " HP] - Atacar";
        }
        if (obj instanceof Chest chest) {
            return "[E] Baú - Receber " + chest.getAmount() + "x " + chest.getItemType().getDisplayName();
        }
        if (obj instanceof DroppedItem dropped) {
            return "[E] " + dropped.getItemType().getDisplayName() + " x" + dropped.getAmount() + " - Apanhar";
        }
        if (obj instanceof CraftingTable) {
            return "[E] Mesa de Crafting - Abrir receitas";
        }
        if (obj instanceof Mushroom) {
            return "[E] Cogumelo - Apanhar";
        }
        if (obj instanceof Door) {
            Door door = (Door) obj;
            return "[E] Porta - " + (door.isOpen() ? "Fechar" : "Abrir");
        }
        if (obj instanceof Sign) {
            return "[E] Placa - Ler mensagem";
        }
        if (obj instanceof Interactable) {
            return "[E] " + obj.getName() + " - Interagir";
        }
        return obj.getName();
    }

    private void rebuildPromptUi(String text, NPC npcTarget) {
        promptNode.detachAllChildren();
        if (text == null || text.isBlank() || screenW <= 0) {
            return;
        }

        BitmapText label = new BitmapText(font);
        label.setText(HudAppState.sanitizeForFont(text));
        label.setSize(17f);
        label.setColor(PROMPT_TEXT_COLOR);

        float padX = 14f;
        float padY = 8f;
        float extraBarH = npcTarget != null ? 16f : 0f;
        float boxW = Math.max(240f, label.getLineWidth() + padX * 2f);
        float boxH = label.getLineHeight() + padY * 2f + extraBarH;

        promptNode.attachChild(createQuad("PromptBg", boxW, boxH, BG_COLOR));
        label.setLocalTranslation((boxW - label.getLineWidth()) / 2f, boxH - padY, 1f);
        promptNode.attachChild(label);

        if (npcTarget != null) {
            float hpBarW = boxW - padX * 2f;
            float hpBarH = 10f;
            float ratio = npcTarget.getMaxHealth() > 0
                    ? Math.max(0f, Math.min(1f, (float) npcTarget.getHealth() / npcTarget.getMaxHealth()))
                    : 0f;

            Geometry track = createQuad("NpcHpTrack", hpBarW, hpBarH, BAR_TRACK_COLOR);
            track.setLocalTranslation(padX, padY, 1f);
            promptNode.attachChild(track);

            if (ratio > 0f) {
                ColorRGBA hpColor = npcTarget.isHostile() ? ENEMY_HP_COLOR : ALLY_HP_COLOR;
                Geometry fill = createQuad("NpcHpFill", hpBarW * ratio, hpBarH, hpColor);
                fill.setLocalTranslation(padX, padY, 2f);
                promptNode.attachChild(fill);
            }
        }

        promptNode.setLocalTranslation((screenW - boxW) / 2f, (screenH / 2f) - boxH - 28f, 2f);
    }

    private GameObject findRegistered(Spatial s) {
        Spatial cur = s;
        while (cur != null) {
            GameObject obj = renderIndex.lookup(cur);
            if (obj != null) {
                return obj;
            }
            cur = cur.getParent();
        }
        return null;
    }

    private Geometry createQuad(String name, float width, float height, ColorRGBA color) {
        Geometry g = new Geometry(name, new Quad(width, height));
        Material m = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        m.setColor("Color", color.clone());
        m.getAdditionalRenderState().setBlendMode(BlendMode.Alpha);
        g.setMaterial(m);
        return g;
    }
}

