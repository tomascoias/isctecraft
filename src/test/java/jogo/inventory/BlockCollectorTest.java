package jogo.inventory;

import jogo.voxel.VoxelPalette;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes unitários da recolha de blocos: que item cada bloco larga e o comportamento do
 * {@link BlockCollector} (observador de blocos partidos).
 */
class BlockCollectorTest {

    @Test
    void eachBlockDropsTheExpectedItem() {
        assertEquals(ItemType.DIRT, BlockDrops.dropFor(VoxelPalette.DIRT_ID));
        assertEquals(ItemType.DIRT, BlockDrops.dropFor(VoxelPalette.GRASS_ID));
        assertEquals(ItemType.STONE, BlockDrops.dropFor(VoxelPalette.STONE_ID));
        assertEquals(ItemType.WOOD, BlockDrops.dropFor(VoxelPalette.WOOD_ID));
    }

    @Test
    void leavesAndAirDropNothing() {
        assertNull(BlockDrops.dropFor(VoxelPalette.LEAVES_ID));
        assertNull(BlockDrops.dropFor(VoxelPalette.AIR_ID));
    }

    @Test
    void collectorStoresTheDropInTheInventory() {
        Inventory inventory = new Inventory(6);
        BlockCollector collector = new BlockCollector(inventory);

        collector.onBlockBroken(VoxelPalette.STONE_ID);
        collector.onBlockBroken(VoxelPalette.STONE_ID);

        assertEquals(2, inventory.count(ItemType.STONE));
    }

    @Test
    void collectorIgnoresBlocksWithoutDrop() {
        Inventory inventory = new Inventory(6);
        new BlockCollector(inventory).onBlockBroken(VoxelPalette.LEAVES_ID);
        assertTrue(inventory.getSlots().isEmpty());
    }

    @Test
    void collectorDoesNotCrashWhenTheInventoryIsFull() throws Exception {
        Inventory inventory = new Inventory(1);
        inventory.add(ItemType.STONE, ItemStack.MAX_STACK);

        assertDoesNotThrow(() -> new BlockCollector(inventory).onBlockBroken(VoxelPalette.DIRT_ID));

        assertEquals(0, inventory.count(ItemType.DIRT));
    }
}
