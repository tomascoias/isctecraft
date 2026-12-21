package jogo.inventory;

import jogo.exceptions.GameExceptions.InventoryException;
import jogo.exceptions.GameExceptions.InventoryFullException;
import jogo.exceptions.GameExceptions.NotEnoughItemsException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes unitários do inventário: pilhas, capacidade, remoção, encapsulamento e exceções.
 */
class InventoryTest {

    @Test
    void addedItemsAreCounted() throws InventoryException {
        Inventory inventory = new Inventory(6);
        inventory.add(ItemType.DIRT, 10);
        assertEquals(10, inventory.count(ItemType.DIRT));
        assertEquals(0, inventory.count(ItemType.STONE));
    }

    @Test
    void itemsOfTheSameTypeShareAStackUntilItIsFull() throws InventoryException {
        Inventory inventory = new Inventory(6);
        inventory.add(ItemType.DIRT, 10);
        inventory.add(ItemType.DIRT, 5);
        assertEquals(1, inventory.getSlots().size());
        assertEquals(15, inventory.getSlots().get(0).getQuantity());
    }

    @Test
    void overflowingAStackCreatesANewSlot() throws InventoryException {
        Inventory inventory = new Inventory(6);
        inventory.add(ItemType.WOOD, 70);
        List<ItemStack> slots = inventory.getSlots();
        assertEquals(2, slots.size());
        assertEquals(ItemStack.MAX_STACK, slots.get(0).getQuantity());
        assertEquals(6, slots.get(1).getQuantity());
    }

    @Test
    void addingBeyondCapacityThrowsAndChangesNothing() throws InventoryException {
        Inventory inventory = new Inventory(1);
        inventory.add(ItemType.STONE, ItemStack.MAX_STACK);

        assertThrows(InventoryFullException.class, () -> inventory.add(ItemType.DIRT, 1));

        assertEquals(0, inventory.count(ItemType.DIRT));
        assertEquals(ItemStack.MAX_STACK, inventory.count(ItemType.STONE));
        assertEquals(1, inventory.getSlots().size());
    }

    @Test
    void aFailedBulkAddDoesNotKeepPartOfTheItems() throws InventoryException {
        Inventory inventory = new Inventory(1);
        assertThrows(InventoryFullException.class, () -> inventory.add(ItemType.WOOD, 65));
        assertEquals(0, inventory.count(ItemType.WOOD));
    }

    @Test
    void removeSubtractsAndDropsEmptySlots() throws InventoryException {
        Inventory inventory = new Inventory(6);
        inventory.add(ItemType.STONE, 3);
        inventory.remove(ItemType.STONE, 3);
        assertEquals(0, inventory.count(ItemType.STONE));
        assertTrue(inventory.getSlots().isEmpty());
    }

    @Test
    void removeWorksAcrossSeveralStacks() throws InventoryException {
        Inventory inventory = new Inventory(6);
        inventory.add(ItemType.WOOD, 70);
        inventory.remove(ItemType.WOOD, 66);
        assertEquals(4, inventory.count(ItemType.WOOD));
        assertEquals(1, inventory.getSlots().size());
    }

    @Test
    void removingMoreThanTheInventoryHasThrowsAndChangesNothing() throws InventoryException {
        Inventory inventory = new Inventory(6);
        inventory.add(ItemType.STONE, 2);

        assertThrows(NotEnoughItemsException.class, () -> inventory.remove(ItemType.STONE, 3));

        assertEquals(2, inventory.count(ItemType.STONE));
    }

    @Test
    void getSlotsReturnsACopyThatCannotBreakTheInventory() throws InventoryException {
        Inventory inventory = new Inventory(6);
        inventory.add(ItemType.DIRT, 4);
        inventory.getSlots().clear();   // mexer na cópia não pode afetar o inventário
        assertEquals(4, inventory.count(ItemType.DIRT));
    }

    @Test
    void itemStackReportsFreeSpaceAndEmptiness() {
        ItemStack stack = new ItemStack(ItemType.DIRT, 10);
        assertEquals(ItemStack.MAX_STACK - 10, stack.freeSpace());
        assertFalse(stack.isEmpty());
        stack.remove(10);
        assertTrue(stack.isEmpty());
        assertTrue(new ItemStack(ItemType.DIRT, 5).toString().contains("5"));
    }

    // Largar uma Unidade de Item ou a Stack
    @Test
    void dropLastTakesOneUnitFromTheLastSlot() throws InventoryException {
        Inventory inventory = new Inventory(6);
        inventory.add(ItemType.DIRT, 3);
        inventory.add(ItemType.STONE, 4);

        ItemStack dropped = inventory.dropLast(false);

        assertEquals(ItemType.STONE, dropped.getType());
        assertEquals(1, dropped.getQuantity());
        assertEquals(3, inventory.count(ItemType.STONE));
        assertEquals(3, inventory.count(ItemType.DIRT));
    }

    @Test
    void dropLastWholeStackFreesTheSlot() throws InventoryException {
        Inventory inventory = new Inventory(6);
        inventory.add(ItemType.DIRT, 3);
        inventory.add(ItemType.STONE, 4);

        ItemStack dropped = inventory.dropLast(true);

        assertEquals(4, dropped.getQuantity());
        assertEquals(0, inventory.count(ItemType.STONE));
        assertEquals(1, inventory.getSlots().size());
    }

    @Test
    void dropLastOnAnEmptyInventoryReturnsNull() {
        assertNull(new Inventory(6).dropLast(false));
    }
}
