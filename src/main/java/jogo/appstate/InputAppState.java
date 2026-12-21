package jogo.appstate;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.input.KeyInput;
import com.jme3.input.MouseInput;
import com.jme3.input.controls.ActionListener;
import com.jme3.input.controls.AnalogListener;
import com.jme3.input.controls.KeyTrigger;
import com.jme3.input.controls.MouseAxisTrigger;
import com.jme3.input.controls.MouseButtonTrigger;
import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;

public class InputAppState extends BaseAppState implements ActionListener, AnalogListener {

    private boolean forward, backward, left, right;
    private boolean sprint;
    private boolean jumpHeld;
    private boolean breakHeld;
    private volatile boolean jumpRequested;
    private volatile boolean breakRequested;
    private volatile boolean toggleShadingRequested;
    private volatile boolean respawnRequested;
    private volatile boolean interactRequested;
    private volatile boolean consumeSoupRequested;
    private volatile boolean dropRequested;
    private volatile boolean saveRequested;
    private volatile boolean loadRequested;
    private volatile boolean highscoreRequested;
    private float mouseDX, mouseDY;
    private boolean mouseCaptured = true;
    private int selectedInventorySlot = 0;

    @Override
    protected void initialize(Application app) {
        var im = app.getInputManager();
        // Movement keys
        im.addMapping("MoveForward", new KeyTrigger(KeyInput.KEY_W));
        im.addMapping("MoveBackward", new KeyTrigger(KeyInput.KEY_S));
        im.addMapping("MoveLeft", new KeyTrigger(KeyInput.KEY_A));
        im.addMapping("MoveRight", new KeyTrigger(KeyInput.KEY_D));
        im.addMapping("Jump", new KeyTrigger(KeyInput.KEY_SPACE));
        im.addMapping("Sprint", new KeyTrigger(KeyInput.KEY_LSHIFT));
        // Mouse look
        im.addMapping("MouseX+", new MouseAxisTrigger(MouseInput.AXIS_X, false));
        im.addMapping("MouseX-", new MouseAxisTrigger(MouseInput.AXIS_X, true));
        im.addMapping("MouseY+", new MouseAxisTrigger(MouseInput.AXIS_Y, false));
        im.addMapping("MouseY-", new MouseAxisTrigger(MouseInput.AXIS_Y, true));
        // Toggle capture (use TAB, ESC exits app by default)
        im.addMapping("ToggleMouse", new KeyTrigger(KeyInput.KEY_TAB));
        // Break voxel (left mouse)
        im.addMapping("Break", new MouseButtonTrigger(com.jme3.input.MouseInput.BUTTON_LEFT));
        // Toggle shading (L)
        im.addMapping("ToggleShading", new KeyTrigger(KeyInput.KEY_L));
        // Respawn (R)
        im.addMapping("Respawn", new KeyTrigger(KeyInput.KEY_R));
        // Interact (E)
        im.addMapping("Interact", new KeyTrigger(KeyInput.KEY_E));
        // Consume Mushroom Soup (H)
        im.addMapping("ConsumeSoup", new KeyTrigger(KeyInput.KEY_H));
        // Drop Item e seleção de slot (1-6)
        im.addMapping("DropItem", new KeyTrigger(KeyInput.KEY_Q));
        im.addMapping("SelectSlot1", new KeyTrigger(KeyInput.KEY_1));
        im.addMapping("SelectSlot2", new KeyTrigger(KeyInput.KEY_2));
        im.addMapping("SelectSlot3", new KeyTrigger(KeyInput.KEY_3));
        im.addMapping("SelectSlot4", new KeyTrigger(KeyInput.KEY_4));
        im.addMapping("SelectSlot5", new KeyTrigger(KeyInput.KEY_5));
        im.addMapping("SelectSlot6", new KeyTrigger(KeyInput.KEY_6));
        // Acrescenta "QuickSave", "QuickLoad", "Highscore"
        im.addMapping("QuickSave", new KeyTrigger(KeyInput.KEY_F5));
        im.addMapping("QuickLoad", new KeyTrigger(KeyInput.KEY_F9));
        im.addMapping("Highscore", new KeyTrigger(KeyInput.KEY_K));
        im.addListener(this, "MoveForward", "MoveBackward", "MoveLeft", "MoveRight", "Jump", "Sprint",
                "ToggleMouse", "Break", "ToggleShading", "Respawn", "Interact", "ConsumeSoup", "DropItem",
                "SelectSlot1", "SelectSlot2", "SelectSlot3", "SelectSlot4", "SelectSlot5", "SelectSlot6",
                "QuickSave", "QuickLoad", "Highscore");
        im.addListener(this, "MouseX+", "MouseX-", "MouseY+", "MouseY-");
    }

    @Override
    protected void cleanup(Application app) {
        var im = app.getInputManager();
        im.deleteMapping("MoveForward");
        im.deleteMapping("MoveBackward");
        im.deleteMapping("MoveLeft");
        im.deleteMapping("MoveRight");
        im.deleteMapping("Jump");
        im.deleteMapping("Sprint");
        im.deleteMapping("MouseX+");
        im.deleteMapping("MouseX-");
        im.deleteMapping("MouseY+");
        im.deleteMapping("MouseY-");
        im.deleteMapping("ToggleMouse");
        im.deleteMapping("Break");
        im.deleteMapping("ToggleShading");
        im.deleteMapping("Respawn");
        im.deleteMapping("Interact");
        im.deleteMapping("ConsumeSoup");
        im.deleteMapping("DropItem");
        im.deleteMapping("SelectSlot1");
        im.deleteMapping("SelectSlot2");
        im.deleteMapping("SelectSlot3");
        im.deleteMapping("SelectSlot4");
        im.deleteMapping("SelectSlot5");
        im.deleteMapping("SelectSlot6");
        im.deleteMapping("QuickSave");
        im.deleteMapping("QuickLoad");
        im.deleteMapping("Highscore");
        im.removeListener(this);
    }

    @Override
    protected void onEnable() {
        setMouseCaptured(true);
    }

    @Override
    protected void onDisable() { }

    @Override
    public void onAction(String name, boolean isPressed, float tpf) {
        switch (name) {
            case "MoveForward" -> forward = isPressed;
            case "MoveBackward" -> backward = isPressed;
            case "MoveLeft" -> left = isPressed;
            case "MoveRight" -> right = isPressed;
            case "Sprint" -> sprint = isPressed;
            case "Jump" -> {
                jumpHeld = isPressed;
                if (isPressed) jumpRequested = true;
            }
            case "ToggleMouse" -> {
                if (isPressed) setMouseCaptured(!mouseCaptured);
            }
            case "Break" -> {
                breakHeld = isPressed && mouseCaptured;
                if (isPressed && mouseCaptured) breakRequested = true;
            }
            case "ToggleShading" -> {
                if (isPressed) toggleShadingRequested = true;
            }
            case "Respawn" -> {
                if (isPressed) respawnRequested = true;
            }
            case "Interact" -> {
                if (isPressed && mouseCaptured) interactRequested = true;
            }
            case "ConsumeSoup" -> {
                if (isPressed && mouseCaptured) consumeSoupRequested = true;
            }
            case "DropItem" -> {
                if (isPressed && mouseCaptured) dropRequested = true;
            }
            case "SelectSlot1" -> { if (isPressed && mouseCaptured) selectedInventorySlot = 0; }
            case "SelectSlot2" -> { if (isPressed && mouseCaptured) selectedInventorySlot = 1; }
            case "SelectSlot3" -> { if (isPressed && mouseCaptured) selectedInventorySlot = 2; }
            case "SelectSlot4" -> { if (isPressed && mouseCaptured) selectedInventorySlot = 3; }
            case "SelectSlot5" -> { if (isPressed && mouseCaptured) selectedInventorySlot = 4; }
            case "SelectSlot6" -> { if (isPressed && mouseCaptured) selectedInventorySlot = 5; }
            case "QuickSave" -> {
                if (isPressed) saveRequested = true;
            }
            case "QuickLoad" -> {
                if (isPressed) loadRequested = true;
            }
            case "Highscore" -> {
                if (isPressed) highscoreRequested = true;
            }
        }
    }

    @Override
    public void onAnalog(String name, float value, float tpf) {
        if (!mouseCaptured) return;
        switch (name) {
            case "MouseX+" -> mouseDX += value;
            case "MouseX-" -> mouseDX -= value;
            case "MouseY+" -> mouseDY += value;
            case "MouseY-" -> mouseDY -= value;
        }
    }

    public Vector3f getMovementXZ() {
        float fb = (forward ? 1f : 0f) + (backward ? -1f : 0f);
        float lr = (right ? 1f : 0f) + (left ? -1f : 0f);
        return new Vector3f(lr, 0f, -fb); // -fb so forward maps to -Z in JME default
    }

    public boolean isSprinting() {
        return sprint;
    }

    public boolean isJumpHeld() {
        return jumpHeld;
    }

    public boolean isBreakHeld() {
        return breakHeld;
    }

    public boolean consumeJumpRequested() {
        boolean jr = jumpRequested;
        jumpRequested = false;
        return jr;
    }

    public boolean consumeBreakRequested() {
        boolean r = breakRequested;
        breakRequested = false;
        return r;
    }

    public boolean consumeToggleShadingRequested() {
        boolean r = toggleShadingRequested;
        toggleShadingRequested = false;
        return r;
    }

    public boolean consumeRespawnRequested() {
        boolean r = respawnRequested;
        respawnRequested = false;
        return r;
    }

    public boolean consumeInteractRequested() {
        boolean r = interactRequested;
        interactRequested = false;
        return r;
    }

    public boolean consumeSoupRequested() {
        boolean r = consumeSoupRequested;
        consumeSoupRequested = false;
        return r;
    }

    public boolean consumeDropRequested() {
        boolean r = dropRequested;
        dropRequested = false;
        return r;
    }

    public boolean consumeSaveRequested() {
        boolean r = saveRequested;
        saveRequested = false;
        return r;
    }

    public boolean consumeLoadRequested() {
        boolean r = loadRequested;
        loadRequested = false;
        return r;
    }

    public boolean consumeHighscoreRequested() {
        boolean r = highscoreRequested;
        highscoreRequested = false;
        return r;
    }

    public Vector2f consumeMouseDelta() {
        Vector2f d = new Vector2f(mouseDX, mouseDY);
        mouseDX = 0f;
        mouseDY = 0f;
        return d;
    }

    public void setMouseCaptured(boolean captured) {
        this.mouseCaptured = captured;
        var im = getApplication().getInputManager();
        im.setCursorVisible(!captured);
        // Clear accumulated deltas and held actions when switching capture state
        mouseDX = 0f;
        mouseDY = 0f;
        if (!captured) {
            forward = backward = left = right = sprint = jumpHeld = breakHeld = false;
        }
    }

    public int getSelectedInventorySlot() {
        return selectedInventorySlot;
    }

    public boolean isMouseCaptured() {
        return mouseCaptured;
    }
}

