package jogo.appstate;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.AssetManager;
import com.jme3.font.BitmapFont;
import com.jme3.font.BitmapText;
import com.jme3.input.InputManager;
import com.jme3.input.MouseInput;
import com.jme3.input.controls.ActionListener;
import com.jme3.input.controls.MouseButtonTrigger;
import com.jme3.material.Material;
import com.jme3.material.RenderState.BlendMode;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector2f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Quad;
import jogo.crafting.Recipe;
import jogo.crafting.RecipeBook;
import jogo.engine.CraftingScreen;
import jogo.exceptions.GameExceptions.CraftingException;
import jogo.exceptions.GameExceptions.InventoryException;
import jogo.inventory.Inventory;
import jogo.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Menu de crafting desenhado no ecrã */
public class CraftingMenuAppState extends BaseAppState implements CraftingScreen, ActionListener {

    private static final String CLICK_MAPPING = "CraftingMenuClick";
    private static final float PANEL_WIDTH = 860f;
    private static final float ROW_HEIGHT = 44f;
    private static final float LINE_HEIGHT = 24f;
    private static final float TEXT_SIZE = 18f;
    private static final ColorRGBA PANEL_COLOR = new ColorRGBA(0.08f, 0.08f, 0.1f, 0.92f);
    private static final ColorRGBA BUTTON_ON = new ColorRGBA(0.2f, 0.6f, 0.25f, 1f);
    private static final ColorRGBA BUTTON_OFF = new ColorRGBA(0.35f, 0.35f, 0.38f, 1f);
    private static final ColorRGBA BUTTON_CLOSE = new ColorRGBA(0.6f, 0.2f, 0.2f, 1f);

    private final InputAppState input;
    private final Node menuNode = new Node("CraftingMenu");
    private final List<MenuButton> buttons = new ArrayList<>();

    private SimpleApplication app;
    private AssetManager assetManager;
    private InputManager inputManager;
    private BitmapFont font;

    private RecipeBook recipeBook;
    private Inventory inventory;
    private boolean open = false;
    private String message = "";
    private ColorRGBA messageColor = ColorRGBA.White;

    public CraftingMenuAppState(InputAppState input) {
        this.input = input;
    }

    @Override
    protected void initialize(Application application) {
        app = (SimpleApplication) application;
        assetManager = app.getAssetManager();
        inputManager = app.getInputManager();
        font = assetManager.loadFont("Interface/Fonts/Default.fnt");
        inputManager.addMapping(CLICK_MAPPING, new MouseButtonTrigger(MouseInput.BUTTON_LEFT));
        inputManager.addListener(this, CLICK_MAPPING);
    }

    @Override
    protected void cleanup(Application application) {
        inputManager.deleteMapping(CLICK_MAPPING);
        inputManager.removeListener(this);
        menuNode.removeFromParent();
    }

    @Override
    protected void onEnable() {
        app.getGuiNode().attachChild(menuNode);
    }

    @Override
    protected void onDisable() {
        menuNode.removeFromParent();
    }

    @Override
    public void update(float tpf) {
        if (open && input.isMouseCaptured()) {
            hide();   // o jogador carregou em Tab: o rato voltou ao jogo
        }
    }


    @Override
    public void open(RecipeBook recipeBook, Inventory inventory) {
        this.recipeBook = recipeBook;
        this.inventory = inventory;
        this.message = "Clica em Craft para fabricar.";
        this.messageColor = ColorRGBA.White;
        this.open = true;
        input.setMouseCaptured(false);
        rebuild();
    }

    private void close() {
        hide();
        input.setMouseCaptured(true);
    }

    private void hide() {
        open = false;
        buttons.clear();
        menuNode.detachAllChildren();
    }


    @Override
    public void onAction(String name, boolean isPressed, float tpf) {
        if (!open || !isPressed) {
            return;
        }
        MenuButton clicked = findButtonAt(inputManager.getCursorPosition());
        if (clicked != null) {
            clicked.click();
        }
    }

    private MenuButton findButtonAt(Vector2f cursor) {
        for (MenuButton button : buttons) {
            if (button.contains(cursor)) {
                return button;
            }
        }
        return null;
    }

    private void craft(Recipe recipe) {
        try {
            recipeBook.craft(recipe.getResult(), inventory);
            message = "Fabricaste " + recipe.getResultAmount() + "x " + recipe.getResult().getDisplayName();
            messageColor = ColorRGBA.Green;
        } catch (CraftingException | InventoryException e) {
            message = e.getMessage();
            messageColor = ColorRGBA.Red;
        }
        System.out.println(message);
        rebuild();   // atualiza cores dos botões e o inventário
    }

    /** Desenha o MENU */

    private void rebuild() {
        menuNode.detachAllChildren();
        buttons.clear();

        List<Recipe> recipes = recipeBook.getAll();
        List<ItemStack> slots = inventory.getSlots();
        float listHeight = Math.max(recipes.size() * ROW_HEIGHT, (slots.size() + 1) * LINE_HEIGHT);
        float height = 160f + listHeight;
        float left = (app.getCamera().getWidth() - PANEL_WIDTH) / 2f;
        float bottom = (app.getCamera().getHeight() - height) / 2f;
        float top = bottom + height;

        addRect(left, bottom, PANEL_WIDTH, height, PANEL_COLOR, 0f);
        addText("MESA DE CRAFTING", left + 20, top - 15, TEXT_SIZE * 1.4f, ColorRGBA.Yellow);
        addRecipeRows(recipes, left, top - 70);
        addInventoryColumn(slots, left + 620, top - 70);
        addText(message, left + 20, bottom + 75, TEXT_SIZE, messageColor);
        addButton("Fechar", left + PANEL_WIDTH - 140, bottom + 15, 120, 40, BUTTON_CLOSE, this::close);
    }

    private void addRecipeRows(List<Recipe> recipes, float left, float firstRowTop) {
        for (int i = 0; i < recipes.size(); i++) {
            Recipe recipe = recipes.get(i);
            float rowTop = firstRowTop - i * ROW_HEIGHT;
            boolean craftable = recipe.canCraft(inventory);
            addText(recipe.toString(), left + 20, rowTop - 10, TEXT_SIZE,
                    craftable ? ColorRGBA.White : ColorRGBA.Gray);
            addButton("Craft", left + 500, rowTop - 36, 100, 34,
                    craftable ? BUTTON_ON : BUTTON_OFF, () -> craft(recipe));
        }
    }

    private void addInventoryColumn(List<ItemStack> slots, float x, float firstLineTop) {
        addText("Inventário", x, firstLineTop, TEXT_SIZE, ColorRGBA.Yellow);
        float y = firstLineTop;
        for (ItemStack stack : slots) {
            y -= LINE_HEIGHT;
            addText(stack.toString(), x, y, TEXT_SIZE, ColorRGBA.White);
        }
        if (slots.isEmpty()) {
            addText("(vazio)", x, y - LINE_HEIGHT, TEXT_SIZE, ColorRGBA.Gray);
        }
    }

    private void addButton(String label, float x, float y, float width, float height,
                           ColorRGBA color, Runnable action) {
        addRect(x, y, width, height, color, 1f);
        BitmapText text = addText(label, x, y + height - 9, TEXT_SIZE, ColorRGBA.White);
        text.setLocalTranslation(x + (width - text.getLineWidth()) / 2f, y + height - 9, 2f);
        buttons.add(new MenuButton(x, y, width, height, action));
    }

    private void addRect(float x, float y, float width, float height, ColorRGBA color, float z) {
        Geometry rect = new Geometry("rect", new Quad(width, height));
        Material material = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        material.setColor("Color", color);
        material.getAdditionalRenderState().setBlendMode(BlendMode.Alpha);
        rect.setMaterial(material);
        rect.setLocalTranslation(x, y, z);
        menuNode.attachChild(rect);
    }

    private BitmapText addText(String text, float x, float yTop, float size, ColorRGBA color) {
        BitmapText label = new BitmapText(font);
        label.setText(HudAppState.sanitizeForFont(text));
        label.setSize(size);
        label.setColor(color);
        label.setLocalTranslation(x, yTop, 2f);
        menuNode.attachChild(label);
        return label;
    }

    private static class MenuButton {
        private final float x;
        private final float y;
        private final float width;
        private final float height;
        private final Runnable action;

        MenuButton(float x, float y, float width, float height, Runnable action) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.action = action;
        }

        boolean contains(Vector2f p) {
            return p.x >= x && p.x <= x + width && p.y >= y && p.y <= y + height;
        }

        void click() {
            action.run();
        }
    }
}

