package jogo.inventory;

import jogo.exceptions.GameExceptions.InvalidSlotException;
import jogo.exceptions.GameExceptions.InventoryException;
import jogo.exceptions.GameExceptions.InventoryFullException;
import jogo.exceptions.GameExceptions.NotEnoughItemsException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes unitários JUnit 5 para {@link Inventory}, {@link ItemStack},
 * {@link ItemStackQuantityComparator} e o padrão {@link Observer}.
 *
 * @author João Milca
 */
class InventoryTest {

    @Test
    void addStacksAndSplitsAcrossSlots() throws InventoryException {
        Inventory inv = new Inventory(6);
        inv.add(ItemType.WOOD, 70);

        assertEquals(70, inv.count(ItemType.WOOD));
        assertEquals(2, inv.getUsedSlots());
        assertEquals(4, inv.getFreeSlots());
        assertEquals(64, inv.getSlot(0).getQuantity());
        assertEquals(6, inv.getSlot(1).getQuantity());
    }

    @Test
    void addWhenFullIsAtomicAndThrowsInventoryFullException() throws InventoryException {
        Inventory inv = new Inventory(1);
        inv.add(ItemType.STONE, 60);

        assertThrows(InventoryFullException.class, () -> inv.add(ItemType.STONE, 10));
        assertEquals(60, inv.count(ItemType.STONE)); // estado inalterado
    }

    @Test
    void removeInsufficientThrowsNotEnoughItemsException() throws InventoryException {
        Inventory inv = new Inventory(6);
        inv.add(ItemType.DIRT, 5);

        assertThrows(NotEnoughItemsException.class, () -> inv.remove(ItemType.DIRT, 6));
        assertEquals(5, inv.count(ItemType.DIRT)); // estado inalterado
    }

    @Test
    void invalidSlotThrowsInvalidSlotException() {
        Inventory inv = new Inventory(6);
        assertThrows(InvalidSlotException.class, () -> inv.getSlot(0));
        assertThrows(InvalidSlotException.class, () -> inv.getSlot(-1));
    }

    @Test
    void getSlotsReturnsDefensiveCopies() throws InventoryException {
        Inventory inv = new Inventory(6);
        inv.add(ItemType.WOOD, 10);

        ItemStack copy1 = inv.getSlot(0);
        ItemStack copy2 = inv.getSlot(0);
        assertEquals(copy1, copy2);
        assertNotSame(copy1, copy2); // referências distintas em memória

        copy1.add(5);
        assertEquals(10, inv.count(ItemType.WOOD)); // alteração externa não afeta o inventário
    }

    @Test
    void comparableAndExternalComparatorSortCorrectly() throws InventoryException {
        Inventory inv = new Inventory(6);
        inv.add(ItemType.WOOD, 5);   // Madeira x5
        inv.add(ItemType.DIRT, 30);  // Terra x30
        inv.add(ItemType.STONE, 15); // Pedra x15

        // Ordem natural (Comparable): alfabética (Madeira, Pedra, Terra)
        List<ItemStack> natural = inv.getSortedSlots();
        assertEquals(ItemType.WOOD, natural.get(0).getType());
        assertEquals(ItemType.STONE, natural.get(1).getType());
        assertEquals(ItemType.DIRT, natural.get(2).getType());

        // Comparador externo (Comparator): quantidade decrescente (30, 15, 5)
        List<ItemStack> byQty = inv.getSortedSlots(new ItemStackQuantityComparator());
        assertEquals(ItemType.DIRT, byQty.get(0).getType());
        assertEquals(ItemType.STONE, byQty.get(1).getType());
        assertEquals(ItemType.WOOD, byQty.get(2).getType());
    }

    @Test
    void observerNotifiesOncePerChangeEvenWhenRegisteredTwice() throws InventoryException {
        Inventory inv = new Inventory(6);
        AtomicInteger notifications = new AtomicInteger(0);
        Observer<Inventory> obs = updated -> notifications.incrementAndGet();

        inv.addObserver(obs);
        inv.addObserver(obs); // duplicado ignorado pelo LinkedHashSet

        inv.add(ItemType.STONE, 2);
        assertEquals(1, notifications.get());

        inv.remove(ItemType.STONE, 1);
        assertEquals(2, notifications.get());

        inv.removeObserver(obs);
        inv.clear();
        assertEquals(2, notifications.get());
    }

    @Test
    void invalidArgumentsThrowUncheckedExceptions() {
        assertThrows(IllegalArgumentException.class, () -> new Inventory(0));
        Inventory inv = new Inventory(6);
        assertThrows(NullPointerException.class, () -> inv.add(null, 1));
        assertThrows(IllegalArgumentException.class, () -> inv.add(ItemType.WOOD, 0));

        ItemStack stack = new ItemStack(ItemType.WOOD, 60);
        assertThrows(IllegalStateException.class, () -> stack.add(10));
        assertThrows(IllegalStateException.class, () -> stack.remove(61));
    }
}
