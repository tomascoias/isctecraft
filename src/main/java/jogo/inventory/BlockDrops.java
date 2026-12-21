package jogo.inventory;

import jogo.voxel.VoxelPalette;

import java.util.HashMap;
import java.util.Map;

public final class BlockDrops {
    private static final Map<Byte, ItemType> DROPS = new HashMap<>();

    static{
        DROPS.put(VoxelPalette.DIRT_ID, ItemType.DIRT);
        DROPS.put(VoxelPalette.GRASS_ID, ItemType.DIRT);
        DROPS.put(VoxelPalette.WOOD_ID, ItemType.WOOD);
        DROPS.put(VoxelPalette.STONE_ID, ItemType.STONE);
        DROPS.put(VoxelPalette.SAND_ID, ItemType.SAND);
        DROPS.put(VoxelPalette.CACTUS_ID, ItemType.CACTUS);
    }

    private BlockDrops(){}

    public static ItemType dropFor(byte blockId){
        return DROPS.get(blockId);
    }
}
