package jogo.voxel.blocks;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.texture.Texture2D;
import jogo.util.ProcTextures;
import jogo.voxel.VoxelBlockType;

/**
 * Bloco de madeira: sólido, com textura de veios castanhos.
 */
public class WoodBlockType extends VoxelBlockType {

    public WoodBlockType() {
        super("wood");
    }

    @Override
    public Material getMaterial(AssetManager assetManager) {
        // listras verticais castanhas imitam os veios da madeira
        Texture2D tex = ProcTextures.stripes(128, 128, 8,
                new ColorRGBA(0.55f, 0.38f, 0.18f, 1f),
                new ColorRGBA(0.40f, 0.26f, 0.12f, 1f),
                true);

        Material m = new Material(assetManager, "Common/MatDefs/Light/Lighting.j3md");
        m.setTexture("DiffuseMap", tex);
        m.setBoolean("UseMaterialColors", true);
        m.setColor("Diffuse", ColorRGBA.White);
        m.setColor("Specular", ColorRGBA.White.mult(0.02f));
        m.setFloat("Shininess", 32f);
        return m;
    }
}