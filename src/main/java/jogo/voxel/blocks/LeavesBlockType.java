package jogo.voxel.blocks;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.texture.Texture2D;
import jogo.util.ProcTextures;
import jogo.voxel.VoxelBlockType;

/**
 * Bloco de folhas: bloco verde que representa a copa das árvores.
 */
public class LeavesBlockType extends VoxelBlockType {

    public LeavesBlockType() {
        super("leaves");
    }

    @Override
    public Material getMaterial(AssetManager assetManager) {

        Texture2D tex = ProcTextures.randomBlocks(128, 128, 16, 25,
                new ColorRGBA(0.20f, 0.55f, 0.15f, 1f),
                new ColorRGBA(0.10f, 0.40f, 0.08f, 1f));

        Material m = new Material(assetManager,
                "Common/MatDefs/Light/Lighting.j3md");

        m.setTexture("DiffuseMap", tex);
        m.setBoolean("UseMaterialColors", true);
        m.setColor("Diffuse", ColorRGBA.White);
        m.setColor("Specular", ColorRGBA.White.mult(0.02f));
        m.setFloat("Shininess", 32f);

        return m;
    }
}
