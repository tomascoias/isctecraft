package jogo.voxel.blocks;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.texture.Texture2D;
import jogo.util.ProcTextures;
import jogo.voxel.VoxelBlockType;

public class SandBlockType extends VoxelBlockType {

    public SandBlockType() {
        super("sand");
    }

    @Override
    public Material getMaterial(AssetManager assetManager) {

        Texture2D tex = ProcTextures.randomBlocks(
                128, 128, 16, 42,
                new ColorRGBA(0.85f, 0.75f, 0.48f, 1f),
                new ColorRGBA(0.72f, 0.61f, 0.36f, 1f)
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