package jogo.appstate;

import com.jme3.asset.AssetManager;
import com.jme3.font.BitmapFont;
import com.jme3.font.BitmapText;
import com.jme3.material.Material;
import com.jme3.material.RenderState.BlendMode;
import com.jme3.math.ColorRGBA;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Quad;
import jogo.inventory.Inventory;
import jogo.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Componente auxiliar do HUD que apresenta o mini-painel de inventário em tempo real
 * e a notificação flutuante de recolha de itens (+1 Madeira, +1 Pedra, etc.).
 */
class HudInventoryPanel {

    private static final float POLL_INTERVAL = 0.12f;
    private static final float PICKUP_DURATION = 2.2f;
    private static final ColorRGBA BG_COLOR = new ColorRGBA(0.06f, 0.07f, 0.10f, 0.84f);
    private static final ColorRGBA TITLE_COLOR = new ColorRGBA(1.0f, 0.88f, 0.35f, 1.0f);
    private static final ColorRGBA PICKUP_OK_COLOR = new ColorRGBA(0.42f, 1.0f, 0.48f, 1.0f);
    private static final ColorRGBA PICKUP_ERR_COLOR = new ColorRGBA(1.0f, 0.36f, 0.36f, 1.0f);

    private final AssetManager assetManager;
    private final BitmapFont font;
    private final Node rootNode = new Node("HudInventoryRoot");
    private final Node inventoryNode = new Node("HudInventory");
    private final Node pickupNode = new Node("HudPickupToast");

    private Inventory inventory;
    private int screenW = 1280;
    private float pollTimer = 0f;
    private String lastSignature = null;

    private String pickupText = "";
    private boolean pickupIsError = false;
    private float pickupTimer = 0f;
    private boolean pickupDirty = false;

    HudInventoryPanel(AssetManager assetManager, BitmapFont font) {
        this.assetManager = assetManager;
        this.font = font;
        rootNode.attachChild(inventoryNode);
        rootNode.attachChild(pickupNode);
    }

    Node getNode() {
        return rootNode;
    }

    void setInventory(Inventory inventory) {
        this.inventory = inventory;
        this.lastSignature = null;
    }

    void layout(int screenW) {
        this.screenW = screenW;
        this.pickupDirty = true;
        refreshInventory(true);
    }

    void showPickup(String text, boolean isError) {
        if (text == null || text.isBlank()) {
            return;
        }
        this.pickupText = text;
        this.pickupIsError = isError;
        this.pickupTimer = PICKUP_DURATION;
        this.pickupDirty = true;
        this.lastSignature = null;
    }

    void update(float tpf) {
        updatePickupToast(tpf);
        pollTimer += tpf;
        if (pollTimer >= POLL_INTERVAL || lastSignature == null) {
            pollTimer = 0f;
            refreshInventory(false);
        }
    }

    private void refreshInventory(boolean force) {
        if (inventory == null || font == null) {
            return;
        }
        List<ItemStack> slots = inventory.getSlots();
        StringBuilder sig = new StringBuilder();
        sig.append(slots.size()).append('/').append(inventory.getCapacity()).append('|');
        for (ItemStack s : slots) {
            sig.append(s.getType().name()).append(':').append(s.getQuantity()).append(';');
        }
        String signature = sig.toString();
        if (!force && signature.equals(lastSignature)) {
            return;
        }
        lastSignature = signature;

        inventoryNode.detachAllChildren();

        float padX = 12f;
        float padY = 9f;
        float lineHeight = 20f;

        List<BitmapText> lines = new ArrayList<>();
        BitmapText title = new BitmapText(font);
        title.setText("Inventário (" + slots.size() + "/" + inventory.getCapacity() + ")");
        title.setSize(16f);
        title.setColor(TITLE_COLOR);
        lines.add(title);

        if (slots.isEmpty()) {
            BitmapText empty = new BitmapText(font);
            empty.setText("(vazio - segura botão esq. do rato para partir)");
            empty.setSize(14f);
            empty.setColor(new ColorRGBA(0.78f, 0.78f, 0.82f, 1f));
            lines.add(empty);
        } else {
            for (ItemStack stack : slots) {
                BitmapText itemLine = new BitmapText(font);
                itemLine.setText("- " + stack.getType().getDisplayName() + ": " + stack.getQuantity());
                itemLine.setSize(15f);
                itemLine.setColor(ColorRGBA.White);
                lines.add(itemLine);
            }
        }

        float maxWidth = 220f;
        for (BitmapText l : lines) {
            maxWidth = Math.max(maxWidth, l.getLineWidth());
        }

        float boxW = maxWidth + padX * 2f;
        float boxH = lines.size() * lineHeight + padY * 2f;

        inventoryNode.attachChild(createQuad("InventoryBg", boxW, boxH, BG_COLOR));
        for (int i = 0; i < lines.size(); i++) {
            BitmapText l = lines.get(i);
            l.setLocalTranslation(padX, boxH - padY - i * lineHeight, 1f);
            inventoryNode.attachChild(l);
        }

        inventoryNode.setLocalTranslation(20f, 42f, 2f);
    }

    private void updatePickupToast(float tpf) {
        if (pickupTimer > 0f) {
            pickupTimer = Math.max(0f, pickupTimer - tpf);
            if (pickupTimer <= 0f) {
                pickupNode.detachAllChildren();
                return;
            }
        }
        if (!pickupDirty) {
            return;
        }
        pickupDirty = false;
        pickupNode.detachAllChildren();
        if (pickupTimer <= 0f || pickupText.isBlank() || screenW <= 0) {
            return;
        }

        BitmapText label = new BitmapText(font);
        label.setText(pickupText);
        label.setSize(19f);
        label.setColor(pickupIsError ? PICKUP_ERR_COLOR : PICKUP_OK_COLOR);

        float padX = 16f;
        float padY = 8f;
        float boxW = label.getLineWidth() + padX * 2f;
        float boxH = label.getLineHeight() + padY * 2f;

        pickupNode.attachChild(createQuad("PickupBg", boxW, boxH, BG_COLOR));
        label.setLocalTranslation(padX, label.getLineHeight() + padY, 1f);
        pickupNode.attachChild(label);

        pickupNode.setLocalTranslation((screenW - boxW) / 2f, 54f, 4f);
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
