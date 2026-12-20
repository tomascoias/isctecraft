package jogo.voxel.blocks;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.texture.Texture2D;

import jogo.util.ProcTextures;
import jogo.voxel.VoxelBlockType;

/**
 * Bloco que representa um mushroom no mundo.
 */
public class MushroomBlockType extends VoxelBlockType {

    public MushroomBlockType() {
        super("mushroom");
    }

    @Override
    public Material getMaterial(AssetManager assetManager) {

        Texture2D texture = ProcTextures.randomBlocks(
                128, 128, 16, 20,
                new ColorRGBA(0.75f, 0.15f, 0.12f, 1f),
                new ColorRGBA(0.95f, 0.75f, 0.65f, 1f)
        );

        Material material = new Material(
                assetManager,
                "Common/MatDefs/Light/Lighting.j3md"
        );

        material.setTexture("DiffuseMap", texture);
        material.setBoolean("UseMaterialColors", true);
        material.setColor("Diffuse", ColorRGBA.White);
        material.setColor("Specular", ColorRGBA.White.mult(0.02f));
        material.setFloat("Shininess", 32f);

        return material;
    }

    @Override
    public boolean isSolid() {
        return false;
    }
}