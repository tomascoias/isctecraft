
package jogo.voxel.blocks;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.texture.Texture2D;
import jogo.util.ProcTextures;
import jogo.voxel.VoxelBlockType;

/**
 * Bloco de relva: representa a superfície verde do terreno.
 */
public class GrassBlockType extends VoxelBlockType {

    public GrassBlockType() {
        super("grass");
    }

    @Override
    public Material getMaterial(AssetManager assetManager) {

        // Textura com diferentes tons de verde
        Texture2D tex = ProcTextures.randomBlocks(
                128, 128, 16, 0.25, 73,
                new ColorRGBA(0.25f, 0.55f, 0.16f, 1f),
                new ColorRGBA(0.18f, 0.45f, 0.10f, 1f)
        );

        Material m = new Material(
                assetManager,
                "Common/MatDefs/Light/Lighting.j3md"
        );

        m.setTexture("DiffuseMap", tex);
        m.setBoolean("UseMaterialColors", true);
        m.setColor("Diffuse", ColorRGBA.White);
        m.setColor("Specular", ColorRGBA.White.mult(0.02f));
        m.setFloat("Shininess", 32f);

        return m;
    }
}
