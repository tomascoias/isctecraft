package jogo.appstate;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.AssetManager;
import com.jme3.input.InputManager;
import com.jme3.input.controls.ActionListener;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.shape.Box;
import jogo.gameobject.character.Player;

/**
 * AppState visual que desenha o braço em primeira pessoa (estilo Minecraft) preso à câmara,
 * exibe automaticamente a Picareta de Madeira ou de Pedra assim que é fabricada,
 * e anima golpes contínuos enquanto se mina um bloco ou se interage (E).
 */
public class FirstPersonArmAppState extends BaseAppState implements ActionListener {

    private static final float SWING_DURATION = 0.22f;

    private final Node rootNode;
    private final AssetManager assetManager;
    private final Camera cam;
    private final InputAppState input;
    private final PlayerAppState playerAppState;

    private Node armNode;
    private Node pickaxeNode;
    private Material pickaxeHeadMat;
    private InputManager inputManager;
    private float swingTimer = 0f;
    private float walkBobTimer = 0f;
    private int lastToolTier = -1;

    private static final ColorRGBA WOOD_HEAD_COLOR = new ColorRGBA(0.68f, 0.48f, 0.24f, 1f);
    private static final ColorRGBA STONE_HEAD_COLOR = new ColorRGBA(0.62f, 0.64f, 0.68f, 1f);

    public FirstPersonArmAppState(Node rootNode, AssetManager assetManager, Camera cam,
                                  InputAppState input, PlayerAppState playerAppState) {
        this.rootNode = rootNode;
        this.assetManager = assetManager;
        this.cam = cam;
        this.input = input;
        this.playerAppState = playerAppState;
    }

    @Override
    protected void initialize(Application app) {
        armNode = new Node("FirstPersonArm");

        // Manga da camisola
        Geometry sleeve = new Geometry("Arm_Sleeve", new Box(0.056f, 0.056f, 0.11f));
        sleeve.setLocalTranslation(0f, 0f, -0.09f);
        sleeve.setMaterial(createMaterial(new ColorRGBA(0.18f, 0.48f, 0.80f, 1f)));
        armNode.attachChild(sleeve);

        // Antebraço e mão
        Geometry hand = new Geometry("Arm_Hand", new Box(0.052f, 0.052f, 0.14f));
        hand.setLocalTranslation(0f, 0f, 0.13f);
        hand.setMaterial(createMaterial(new ColorRGBA(0.88f, 0.70f, 0.54f, 1f)));
        armNode.attachChild(hand);

        // Picareta 3D em blocos presa na mão (mostrada automaticamente quando craftada)
        pickaxeNode = new Node("EquippedPickaxe");
        Geometry handle = new Geometry("Pickaxe_Handle", new Box(0.018f, 0.16f, 0.018f));
        handle.setLocalTranslation(0f, 0.11f, 0.22f);
        handle.setMaterial(createMaterial(new ColorRGBA(0.45f, 0.28f, 0.12f, 1f)));
        pickaxeNode.attachChild(handle);

        pickaxeHeadMat = createMaterial(WOOD_HEAD_COLOR);
        Geometry headMain = new Geometry("Pickaxe_Head", new Box(0.022f, 0.026f, 0.14f));
        headMain.setLocalTranslation(0f, 0.26f, 0.22f);
        headMain.setMaterial(pickaxeHeadMat);
        pickaxeNode.attachChild(headMain);

        Geometry tipFront = new Geometry("Pickaxe_TipF", new Box(0.020f, 0.024f, 0.03f));
        tipFront.setLocalTranslation(0f, 0.235f, 0.36f);
        tipFront.setMaterial(pickaxeHeadMat);
        pickaxeNode.attachChild(tipFront);

        Geometry tipBack = new Geometry("Pickaxe_TipB", new Box(0.020f, 0.024f, 0.03f));
        tipBack.setLocalTranslation(0f, 0.235f, 0.08f);
        tipBack.setMaterial(pickaxeHeadMat);
        pickaxeNode.attachChild(tipBack);

        pickaxeNode.setCullHint(Spatial.CullHint.Always);
        armNode.attachChild(pickaxeNode);

        rootNode.attachChild(armNode);

        inputManager = app.getInputManager();
        inputManager.addListener(this, "Break", "Interact");
    }

    /**
     * Inicia a animação de golpe/estender do braço.
     */
    public void triggerSwing() {
        swingTimer = SWING_DURATION;
    }

    @Override
    public void onAction(String name, boolean isPressed, float tpf) {
        if (!isPressed) {
            return;
        }
        if (input != null && !input.isMouseCaptured()) {
            return;
        }
        if (playerAppState != null && playerAppState.getPlayer() != null && !playerAppState.getPlayer().isAlive()) {
            return;
        }
        if ("Break".equals(name) || "Interact".equals(name)) {
            triggerSwing();
        }
    }

    @Override
    public void update(float tpf) {
        if (armNode == null || cam == null) {
            return;
        }

        Player player = playerAppState != null ? playerAppState.getPlayer() : null;
        boolean visible = (input == null || input.isMouseCaptured())
                && (player == null || player.isAlive());
        if (!visible) {
            armNode.setCullHint(Spatial.CullHint.Always);
            return;
        }
        armNode.setCullHint(Spatial.CullHint.Inherit);

        // Atualiza a picareta visível na mão conforme o inventário do jogador
        if (player != null) {
            int tier = player.getEquippedToolTier();
            if (tier != lastToolTier) {
                lastToolTier = tier;
                if (tier == 0) {
                    pickaxeNode.setCullHint(Spatial.CullHint.Always);
                } else {
                    ColorRGBA headColor = (tier == 2) ? STONE_HEAD_COLOR : WOOD_HEAD_COLOR;
                    pickaxeHeadMat.setColor("Diffuse", headColor.clone());
                    pickaxeHeadMat.setColor("Ambient", headColor.mult(1.3f));
                    pickaxeNode.setCullHint(Spatial.CullHint.Inherit);
                }
            }
        }

        // Enquanto o botão esquerdo estiver premido (a minar), repete continuamente a animação de bater
        if (input != null && input.isBreakHeld() && swingTimer <= 0.01f) {
            swingTimer = SWING_DURATION;
        }

        // Oscilação subtil ao caminhar
        boolean walking = input != null && input.getMovementXZ().lengthSquared() > 0f;
        if (walking) {
            walkBobTimer += tpf * (input.isSprinting() ? 12f : 8.5f);
        } else {
            walkBobTimer += tpf * 1.5f;
        }
        float bobAmp = walking ? 0.014f : 0.003f;
        float bobX = FastMath.cos(walkBobTimer) * bobAmp;
        float bobY = Math.abs(FastMath.sin(walkBobTimer)) * bobAmp;

        // Curva suave de estender/bater (0 -> 1 -> 0)
        float swing = 0f;
        if (swingTimer > 0f) {
            swingTimer = Math.max(0f, swingTimer - tpf);
            float progress = 1f - (swingTimer / SWING_DURATION);
            swing = FastMath.sin(progress * FastMath.PI);
        }

        Vector3f forward = cam.getDirection().normalize();
        Vector3f right = cam.getLeft().negate().normalize();
        Vector3f up = cam.getUp().normalize();

        Vector3f armPos = cam.getLocation().clone()
                .addLocal(right.mult(0.27f - 0.11f * swing + bobX))
                .addLocal(up.mult(-0.22f - 0.06f * swing - bobY))
                .addLocal(forward.mult(0.38f + 0.18f * swing));
        armNode.setLocalTranslation(armPos);

        Quaternion localRot = new Quaternion().fromAngles(
                -0.18f - 0.72f * swing,
                -0.28f + 0.42f * swing,
                0.08f - 0.28f * swing
        );
        armNode.setLocalRotation(cam.getRotation().mult(localRot));
    }

    private Material createMaterial(ColorRGBA color) {
        Material m = new Material(assetManager, "Common/MatDefs/Light/Lighting.j3md");
        m.setBoolean("UseMaterialColors", true);
        m.setColor("Diffuse", color.clone());
        m.setColor("Ambient", color.mult(1.3f));
        m.setColor("Specular", ColorRGBA.White.mult(0.05f));
        m.setFloat("Shininess", 4f);
        return m;
    }

    @Override
    protected void cleanup(Application app) {
        if (inputManager != null) {
            inputManager.removeListener(this);
        }
        if (armNode != null) {
            armNode.removeFromParent();
            armNode = null;
        }
    }

    @Override
    protected void onEnable() { }

    @Override
    protected void onDisable() { }
}
