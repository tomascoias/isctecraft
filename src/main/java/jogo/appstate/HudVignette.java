package jogo.appstate;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.material.RenderState.BlendMode;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.shape.Quad;
import jogo.gameobject.character.Player;

/**
 * Componente auxiliar do HUD responsável pela vinheta de bordas do ecrã:
 * vermelho baço ao sofrer dano (hit check), pulso subtil com vida baixa e destaque verde ao curar.
 */
class HudVignette {

    private static final float DAMAGE_FLASH_DURATION = 0.65f;
    private static final float HEAL_FLASH_DURATION = 0.45f;
    private static final int LOW_HP_THRESHOLD = 30;

    private final Node node = new Node("HudVignette");
    private final Material outerMat;
    private final Material midMat;
    private final Material innerMat;

    private float damageFlashTimer = 0f;
    private float healFlashTimer = 0f;
    private float lowHpPulseTime = 0f;

    HudVignette(AssetManager assetManager) {
        this.outerMat = createAlphaMaterial(assetManager);
        this.midMat = createAlphaMaterial(assetManager);
        this.innerMat = createAlphaMaterial(assetManager);
        node.setCullHint(Spatial.CullHint.Always);
    }

    Node getNode() {
        return node;
    }

    void triggerDamageFlash() {
        damageFlashTimer = DAMAGE_FLASH_DURATION;
        healFlashTimer = 0f;
    }

    void triggerHealFlash() {
        healFlashTimer = HEAL_FLASH_DURATION;
    }

    void layout(int screenW, int screenH) {
        node.detachAllChildren();
        if (screenW <= 0 || screenH <= 0) {
            return;
        }
        float minDim = Math.min(screenW, screenH);
        float t1 = Math.max(22f, minDim * 0.045f);
        float t2 = Math.max(26f, minDim * 0.055f);
        float t3 = Math.max(30f, minDim * 0.065f);

        addRing("VignetteOuter", 0f, t1, screenW, screenH, outerMat);
        addRing("VignetteMid", t1, t2, screenW, screenH, midMat);
        addRing("VignetteInner", t1 + t2, t3, screenW, screenH, innerMat);
    }

    void update(float tpf, Player player) {
        if (damageFlashTimer > 0f) {
            damageFlashTimer = Math.max(0f, damageFlashTimer - tpf);
        }
        if (healFlashTimer > 0f) {
            healFlashTimer = Math.max(0f, healFlashTimer - tpf);
        }

        float redIntensity = 0f;
        if (damageFlashTimer > 0f) {
            float norm = damageFlashTimer / DAMAGE_FLASH_DURATION;
            redIntensity = norm * norm;
        }

        boolean dead = player != null && !player.isAlive();
        boolean lowHp = player != null && player.isAlive() && player.getHealth() <= LOW_HP_THRESHOLD;
        if (dead) {
            redIntensity = Math.max(redIntensity, 0.75f);
        } else if (lowHp) {
            lowHpPulseTime += tpf * 4.5f;
            float pulse = 0.28f + 0.20f * (0.5f + 0.5f * FastMath.sin(lowHpPulseTime));
            redIntensity = Math.max(redIntensity, pulse);
        }

        if (redIntensity > 0.01f) {
            applyRingColors(0.58f, 0.04f, 0.05f, 0.46f * redIntensity, 0.26f * redIntensity, 0.11f * redIntensity);
            node.setCullHint(Spatial.CullHint.Inherit);
            return;
        }

        if (healFlashTimer > 0f) {
            float norm = healFlashTimer / HEAL_FLASH_DURATION;
            float greenIntensity = norm * norm;
            applyRingColors(0.10f, 0.65f, 0.26f, 0.34f * greenIntensity, 0.18f * greenIntensity, 0.07f * greenIntensity);
            node.setCullHint(Spatial.CullHint.Inherit);
            return;
        }

        node.setCullHint(Spatial.CullHint.Always);
    }

    private void applyRingColors(float r, float g, float b, float aOut, float aMid, float aIn) {
        outerMat.setColor("Color", new ColorRGBA(r, g, b, aOut));
        midMat.setColor("Color", new ColorRGBA(r, g, b, aMid));
        innerMat.setColor("Color", new ColorRGBA(r, g, b, aIn));
    }

    private void addRing(String prefix, float inset, float thickness, int w, int h, Material mat) {
        float innerW = w - 2f * inset;
        float innerH = h - 2f * inset;
        float sideH = innerH - 2f * thickness;
        if (innerW <= 0f || innerH <= 0f || sideH <= 0f) {
            return;
        }
        attachQuad(prefix + "_T", inset, h - inset - thickness, innerW, thickness, mat);
        attachQuad(prefix + "_B", inset, inset, innerW, thickness, mat);
        attachQuad(prefix + "_L", inset, inset + thickness, thickness, sideH, mat);
        attachQuad(prefix + "_R", w - inset - thickness, inset + thickness, thickness, sideH, mat);
    }

    private void attachQuad(String name, float x, float y, float width, float height, Material mat) {
        Geometry g = new Geometry(name, new Quad(width, height));
        g.setMaterial(mat);
        g.setLocalTranslation(x, y, 0f);
        node.attachChild(g);
    }

    private Material createAlphaMaterial(AssetManager assetManager) {
        Material m = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        m.setColor("Color", new ColorRGBA(0f, 0f, 0f, 0f));
        m.getAdditionalRenderState().setBlendMode(BlendMode.Alpha);
        return m;
    }
}
