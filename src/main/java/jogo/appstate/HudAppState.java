package jogo.appstate;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.AssetManager;
import com.jme3.font.BitmapFont;
import com.jme3.font.BitmapText;
import com.jme3.material.Material;
import com.jme3.material.RenderState.BlendMode;
import com.jme3.math.ColorRGBA;
import com.jme3.renderer.Camera;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.shape.Quad;
import jogo.engine.GameRegistry;
import jogo.engine.HudNotifier;
import jogo.engine.RenderIndex;
import jogo.gameobject.character.Character;
import jogo.gameobject.character.Observer;
import jogo.gameobject.character.Player;
import jogo.inventory.Inventory;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Camada de interface (HUD): coordena a mira, a barra de vida reativa ({@link Observer}),
 * a barra de progresso de mineração, o aviso de morte, as mensagens temporárias
 * e os módulos visuais {@link HudVignette}, {@link HudInventoryPanel} e {@link HudTargetPanel}.
 */
public class HudAppState extends BaseAppState implements HudNotifier, Observer<Character> {

    private static final float BAR_WIDTH = 240f;
    private static final float BAR_HEIGHT = 26f;
    private static final float BAR_MARGIN = 20f;
    private static final float MESSAGE_DURATION = 5.0f;
    private static final int MAX_MESSAGES = 4;

    private static final ColorRGBA BG_COLOR = new ColorRGBA(0.06f, 0.07f, 0.10f, 0.84f);
    private static final ColorRGBA BAR_TRACK_COLOR = new ColorRGBA(0.18f, 0.18f, 0.22f, 0.90f);
    private static final ColorRGBA DEATH_BG_COLOR = new ColorRGBA(0.32f, 0.03f, 0.03f, 0.90f);
    private static final ColorRGBA TITLE_COLOR = new ColorRGBA(1.0f, 0.88f, 0.35f, 1.0f);
    private static final ColorRGBA MINING_BAR_COLOR = new ColorRGBA(0.95f, 0.78f, 0.22f, 0.96f);
    private static final ColorRGBA HP_HIGH = new ColorRGBA(0.20f, 0.80f, 0.30f, 0.98f);
    private static final ColorRGBA HP_MED = new ColorRGBA(0.94f, 0.70f, 0.14f, 0.98f);
    private static final ColorRGBA HP_LOW = new ColorRGBA(0.88f, 0.18f, 0.18f, 0.98f);

    private final Node guiNode;
    private final AssetManager assetManager;
    private Player player;
    private Inventory playerInventory;
    private WorldAppState worldAppState;
    private GameRegistry registry;

    // Configuração pendente para o HudTargetPanel
    private Node worldRootNode;
    private Camera cam;
    private InputAppState input;
    private RenderIndex renderIndex;

    private final Node hudNode = new Node("HudRoot");
    private final Node messagesNode = new Node("HudMessages");
    private final Node miningBarNode = new Node("HudMiningBar");
    private final Node killsNode = new Node("HudKills");
    private final Node deathNode = new Node("HudDeathBanner");
    private final Node controlsNode = new Node("HudControlsHint");
    private final List<TimedMessage> messages = new ArrayList<>();

    private HudVignette vignette;
    private HudInventoryPanel inventoryPanel;
    private HudTargetPanel targetPanel;

    private BitmapFont font;
    private BitmapText crosshair;
    private BitmapText healthText;
    private BitmapText killsText;
    private BitmapText deathBanner;
    private BitmapText controlsHint;
    private BitmapText miningText;
    private Geometry healthBorder;
    private Geometry healthTrack;
    private Geometry healthFill;
    private Geometry killsBg;
    private Geometry miningFill;
    private Material healthFillMaterial;

    private int lastScreenW = -1;
    private int lastScreenH = -1;
    private int lastObservedHealth = -1;
    private int lastToolTierShown = -1;
    private boolean healthDirty = true;
    private boolean messagesDirty = false;

    public HudAppState(Node guiNode, AssetManager assetManager) {
        this(guiNode, assetManager, null);
    }

    public HudAppState(Node guiNode, AssetManager assetManager, Player player) {
        this.guiNode = guiNode;
        this.assetManager = assetManager;
        setPlayer(player);
    }

    public void setInventory(Inventory inventory) {
        this.playerInventory = inventory;
        if (inventoryPanel != null) {
            inventoryPanel.setInventory(inventory);
        }
    }

    public void setWorldAppState(WorldAppState worldAppState) {
        this.worldAppState = worldAppState;
    }

    public void setRegistry(GameRegistry registry) {
        this.registry = registry;
        syncTargetPanelConfig();
    }

    public void configureTargetPrompt(Node rootNode, Camera cam, InputAppState input, RenderIndex renderIndex) {
        this.worldRootNode = rootNode;
        this.cam = cam;
        this.input = input;
        this.renderIndex = renderIndex;
        syncTargetPanelConfig();
    }

    private void syncTargetPanelConfig() {
        if (targetPanel != null) {
            targetPanel.configure(worldRootNode, cam, input, renderIndex, registry);
        }
        if (inventoryPanel != null) {
            inventoryPanel.setInput(input);
        }
    }

    public void setPlayer(Player player) {
        if (this.player != null) {
            this.player.removeObserver(this);
        }
        this.player = player;
        if (this.player != null) {
            this.lastObservedHealth = this.player.getHealth();
            this.player.addObserver(this);
        } else {
            this.lastObservedHealth = -1;
        }
        this.healthDirty = true;
    }

    @Override
    public void onUpdate(Character subject) {
        if (subject != null) {
            int currentHp = subject.getHealth();
            if (lastObservedHealth >= 0 && vignette != null) {
                if (currentHp < lastObservedHealth) {
                    vignette.triggerDamageFlash();
                } else if (currentHp > lastObservedHealth && lastObservedHealth > 0) {
                    vignette.triggerHealFlash();
                }
            }
            lastObservedHealth = currentHp;
        }
        this.healthDirty = true;
    }

    /**
     * Exibe uma notificação destacada ao recolher um bloco/item e atualiza imediatamente o mini-inventário.
     *
     * @param text    texto da recolha (ex.: "+1 Madeira (Total: 5)")
     * @param isError {@code true} se for erro (inventário cheio)
     */
    public void showPickup(String text, boolean isError) {
        if (inventoryPanel != null) {
            inventoryPanel.showPickup(text, isError);
        }
    }

    @Override
    public void showMessage(String message) {
        if (message == null || message.isBlank()) {
            return;
        }
        messages.add(new TimedMessage(sanitizeForFont(message), MESSAGE_DURATION));
        while (messages.size() > MAX_MESSAGES) {
            messages.remove(0);
        }
        messagesDirty = true;
    }

    @Override
    protected void initialize(Application app) {
        font = assetManager.loadFont("Interface/Fonts/Default.fnt");

        // Módulos auxiliares do HUD
        vignette = new HudVignette(assetManager);
        hudNode.attachChild(vignette.getNode());

        inventoryPanel = new HudInventoryPanel(assetManager, font);
        inventoryPanel.setInventory(playerInventory);
        inventoryPanel.setInput(input);
        hudNode.attachChild(inventoryPanel.getNode());

        targetPanel = new HudTargetPanel(assetManager, font);
        syncTargetPanelConfig();
        hudNode.attachChild(targetPanel.getNode());

        initCoreElements();
        hudNode.attachChild(messagesNode);

        guiNode.attachChild(hudNode);
        layoutHud();
        refreshHealthBar();
        healthDirty = false;
        showMessage("Bem-vindo! Segura o botao esquerdo do rato para partir blocos, usa E em NPCs/objetos e H para Sopa.");
    }

    private void initCoreElements() {
        crosshair = new BitmapText(font);
        crosshair.setText("+");
        crosshair.setSize(font.getCharSet().getRenderedSize() * 2f);
        hudNode.attachChild(crosshair);

        healthBorder = createQuad("HealthBorder", BAR_WIDTH + 8f, BAR_HEIGHT + 8f, BG_COLOR);
        hudNode.attachChild(healthBorder);

        healthTrack = createQuad("HealthTrack", BAR_WIDTH, BAR_HEIGHT, BAR_TRACK_COLOR);
        hudNode.attachChild(healthTrack);

        healthFillMaterial = createUnshadedMaterial(HP_HIGH);
        healthFill = new Geometry("HealthFill", new Quad(BAR_WIDTH, BAR_HEIGHT));
        healthFill.setMaterial(healthFillMaterial);
        hudNode.attachChild(healthFill);

        healthText = new BitmapText(font);
        healthText.setSize(17f);
        healthText.setColor(ColorRGBA.White);
        hudNode.attachChild(healthText);

        killsText = new BitmapText(font);
        killsText.setText(sanitizeForFont("Derrotados: 0  |  Mão (25 dmg)"));
        killsText.setSize(15f);
        killsText.setColor(TITLE_COLOR);
        killsBg = createQuad("KillsBg", 285f, BAR_HEIGHT + 8f, BG_COLOR);
        killsNode.attachChild(killsBg);
        killsNode.attachChild(killsText);
        killsText.setLocalTranslation(12f, BAR_HEIGHT + 1f, 1f);
        hudNode.attachChild(killsNode);

        // Barra de progresso de mineração
        float mW = 210f;
        float mH = 10f;
        miningBarNode.attachChild(createQuad("MiningBg", mW + 16f, 40f, BG_COLOR));
        Geometry miningTrack = createQuad("MiningTrack", mW, mH, BAR_TRACK_COLOR);
        miningTrack.setLocalTranslation(8f, 8f, 1f);
        miningBarNode.attachChild(miningTrack);
        miningFill = createQuad("MiningFill", mW, mH, MINING_BAR_COLOR);
        miningFill.setLocalTranslation(8f, 8f, 2f);
        miningBarNode.attachChild(miningFill);
        miningText = new BitmapText(font);
        miningText.setSize(14f);
        miningText.setColor(ColorRGBA.White);
        miningText.setLocalTranslation(8f, 35f, 2f);
        miningBarNode.attachChild(miningText);
        miningBarNode.setCullHint(Spatial.CullHint.Always);
        hudNode.attachChild(miningBarNode);

        // Painel de morte
        deathBanner = new BitmapText(font);
        deathBanner.setText("MORRESTE! Carrega em R para renascer");
        deathBanner.setSize(28f);
        deathBanner.setColor(ColorRGBA.White);
        deathNode.attachChild(createQuad("DeathBg",
                deathBanner.getLineWidth() + 44f, deathBanner.getLineHeight() + 24f, DEATH_BG_COLOR));
        deathBanner.setLocalTranslation(22f, deathBanner.getLineHeight() + 12f, 1f);
        deathNode.attachChild(deathBanner);
        deathNode.setCullHint(Spatial.CullHint.Always);
        hudNode.attachChild(deathNode);

        // Legenda de controlos
        controlsHint = new BitmapText(font);
        controlsHint.setText("[Rato Esq.] Partir  |  [E] Interagir / Atacar  |  [1-6 / Q] Largar  |  [H] Sopa  |  [R] Respawn");
        controlsHint.setSize(14f);
        controlsHint.setColor(ColorRGBA.White);
        controlsNode.attachChild(createQuad("ControlsBg",
                controlsHint.getLineWidth() + 20f, controlsHint.getLineHeight() + 12f, BG_COLOR));
        controlsHint.setLocalTranslation(10f, controlsHint.getLineHeight() + 6f, 1f);
        controlsNode.attachChild(controlsHint);
        hudNode.attachChild(controlsNode);
    }

    @Override
    public void update(float tpf) {
        SimpleApplication sapp = (SimpleApplication) getApplication();
        int w = sapp.getCamera().getWidth();
        int h = sapp.getCamera().getHeight();
        if (w != lastScreenW || h != lastScreenH) {
            layoutHud();
        }

        if (player != null && player.getEquippedToolTier() != lastToolTierShown) {
            healthDirty = true;
        }
        if (healthDirty) {
            healthDirty = false;
            refreshHealthBar();
        }

        vignette.update(tpf, player);
        inventoryPanel.update(tpf);
        boolean mining = worldAppState != null && worldAppState.isMining();
        targetPanel.update(tpf, player, mining);
        updateMiningBar();
        updateMessages(tpf);
    }

    private void layoutHud() {
        SimpleApplication sapp = (SimpleApplication) getApplication();
        int w = sapp.getCamera().getWidth();
        int h = sapp.getCamera().getHeight();
        lastScreenW = w;
        lastScreenH = h;

        vignette.layout(w, h);
        inventoryPanel.layout(w);
        targetPanel.layout(w, h);

        crosshair.setLocalTranslation(
                (w - crosshair.getLineWidth()) / 2f,
                (h + crosshair.getLineHeight()) / 2f,
                1f
        );

        float barX = BAR_MARGIN;
        float barY = h - BAR_MARGIN - BAR_HEIGHT;
        healthBorder.setLocalTranslation(barX - 4f, barY - 4f, 1f);
        healthTrack.setLocalTranslation(barX, barY, 2f);
        healthFill.setLocalTranslation(barX, barY, 3f);
        healthText.setLocalTranslation(barX + 10f, barY + BAR_HEIGHT - 3f, 4f);

        killsNode.setLocalTranslation(barX + BAR_WIDTH + 16f, barY - 4f, 1f);
        miningBarNode.setLocalTranslation((w - 226f) / 2f, (h / 2f) - 66f, 3f);

        float dWidth = deathBanner.getLineWidth() + 44f;
        float dHeight = deathBanner.getLineHeight() + 24f;
        deathNode.setLocalTranslation((w - dWidth) / 2f, h * 0.62f - dHeight / 2f, 5f);

        float cWidth = controlsHint.getLineWidth() + 20f;
        float cHeight = controlsHint.getLineHeight() + 12f;
        controlsNode.setLocalTranslation(w - cWidth - BAR_MARGIN, h - cHeight - BAR_MARGIN + 3f, 2f);

        messagesDirty = true;
    }

    private void updateMiningBar() {
        if (worldAppState == null || !worldAppState.isMining()) {
            miningBarNode.setCullHint(Spatial.CullHint.Always);
            return;
        }
        float p = Math.max(0.02f, Math.min(1f, worldAppState.getMiningProgress()));
        miningFill.setLocalScale(p, 1f, 1f);
        int pct = Math.min(100, Math.round(p * 100f));
        miningText.setText("A partir " + worldAppState.getMiningBlockLabel() + "... " + pct + "%");
        miningBarNode.setCullHint(Spatial.CullHint.Inherit);
    }

    private void refreshHealthBar() {
        if (player == null) {
            healthText.setText("VIDA: --/--");
            killsText.setText("Derrotados: 0");
            return;
        }

        int hp = player.getHealth();
        int maxHp = player.getMaxHealth();
        lastToolTierShown = player.getEquippedToolTier();

        float ratio = maxHp > 0 ? (float) hp / maxHp : 0f;
        healthText.setText("VIDA: " + hp + " / " + maxHp);
        killsText.setText(sanitizeForFont("Derrotados: " + player.getEnemiesDefeated()
                + "  |  " + player.getEquippedToolName()
                + " (" + player.getEffectiveAttackDamage() + " dmg)"));

        float newW = Math.max(220f, killsText.getLineWidth() + 24f);
        killsBg.setMesh(new Quad(newW, BAR_HEIGHT + 8f));

        if (ratio <= 0f) {
            healthFill.setCullHint(Spatial.CullHint.Always);
            deathNode.setCullHint(Spatial.CullHint.Inherit);
        } else {
            healthFill.setCullHint(Spatial.CullHint.Inherit);
            healthFill.setLocalScale(ratio, 1f, 1f);
            deathNode.setCullHint(Spatial.CullHint.Always);

            if (ratio > 0.6f) {
                healthFillMaterial.setColor("Color", HP_HIGH);
            } else if (ratio > 0.3f) {
                healthFillMaterial.setColor("Color", HP_MED);
            } else {
                healthFillMaterial.setColor("Color", HP_LOW);
            }
        }
    }

    private void updateMessages(float tpf) {
        Iterator<TimedMessage> it = messages.iterator();
        while (it.hasNext()) {
            TimedMessage tm = it.next();
            tm.remaining -= tpf;
            if (tm.remaining <= 0f) {
                it.remove();
                messagesDirty = true;
            }
        }
        if (!messagesDirty) {
            return;
        }
        messagesDirty = false;
        rebuildMessagesUi();
    }

    private void rebuildMessagesUi() {
        messagesNode.detachAllChildren();
        if (messages.isEmpty()) {
            return;
        }

        float lineHeight = 22f;
        float padding = 10f;
        float maxTextWidth = 360f;
        List<BitmapText> renderedLines = new ArrayList<>(messages.size());

        for (TimedMessage tm : messages) {
            BitmapText line = new BitmapText(font);
            line.setText(tm.text);
            line.setSize(16f);
            line.setColor(ColorRGBA.White);
            maxTextWidth = Math.max(maxTextWidth, line.getLineWidth());
            renderedLines.add(line);
        }

        float maxAllowedWidth = Math.max(360f, lastScreenW - BAR_MARGIN * 2f);
        float boxWidth = Math.min(maxAllowedWidth, maxTextWidth + padding * 2f);
        float boxHeight = renderedLines.size() * lineHeight + padding * 2f;
        float startX = BAR_MARGIN;
        float startY = lastScreenH - BAR_MARGIN - BAR_HEIGHT - 16f - boxHeight;

        Geometry bg = createQuad("MessagesBg", boxWidth, boxHeight, BG_COLOR);
        bg.setLocalTranslation(startX, startY, 0f);
        messagesNode.attachChild(bg);

        for (int i = 0; i < renderedLines.size(); i++) {
            BitmapText line = renderedLines.get(i);
            line.setLocalTranslation(startX + padding, startY + boxHeight - padding - i * lineHeight, 1f);
            messagesNode.attachChild(line);
        }
    }

    private Geometry createQuad(String name, float width, float height, ColorRGBA color) {
        Geometry g = new Geometry(name, new Quad(width, height));
        g.setMaterial(createUnshadedMaterial(color));
        return g;
    }

    private Material createUnshadedMaterial(ColorRGBA color) {
        Material m = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        m.setColor("Color", color.clone());
        m.getAdditionalRenderState().setBlendMode(BlendMode.Alpha);
        return m;
    }

    /**
     * Substitui caracteres com til sem glifo na fonte padrão do jME3 ({@code Default.fnt}),
     * preservando os textos originais na camada de domínio.
     */
    static String sanitizeForFont(String text) {
        if (text == null) {
            return "";
        }
        return text.replace('ã', 'a').replace('Ã', 'A')
                .replace('õ', 'o').replace('Õ', 'O');
    }

    @Override
    protected void cleanup(Application app) {
        if (player != null) {
            player.removeObserver(this);
        }
        hudNode.removeFromParent();
    }

    @Override
    protected void onEnable() { }

    @Override
    protected void onDisable() { }

    private static class TimedMessage {
        final String text;
        float remaining;

        TimedMessage(String text, float remaining) {
            this.text = text;
            this.remaining = remaining;
        }
    }
}

