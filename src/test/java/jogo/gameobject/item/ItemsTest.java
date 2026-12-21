package jogo.gameobject.item;

import jogo.engine.GameRegistry;
import jogo.engine.HudNotifier;
import jogo.exceptions.GameExceptions.InventoryException;
import jogo.gameobject.Interactable;
import jogo.inventory.Inventory;
import jogo.inventory.ItemStack;
import jogo.inventory.ItemType;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes unitários dos objetos interativos do mundo: baú, cogumelo e placa.
 */
class ItemsTest {

    private final List<String> hudMessages = new ArrayList<>();
    private final HudNotifier hud = hudMessages::add;


    // Placa

    @Test
    void signShowsItsMessage() {
        Sign sign = new Sign("Parte árvores!");
        sign.setHudNotifier(hud);
        sign.onInteract();
        assertTrue(hudMessages.get(0).contains("Parte árvores!"));
    }

    @Test
    void signRejectsMissingOrBlankMessages() {
        assertThrows(IllegalArgumentException.class, () -> new Sign(null));
        assertThrows(IllegalArgumentException.class, () -> new Sign("   "));
    }

    // Cogumelo

    @Test
    void pickingAMushroomMovesItFromTheWorldToTheInventory() {
        GameRegistry registry = new GameRegistry();
        Inventory inventory = new Inventory(6);
        Mushroom mushroom = new Mushroom(inventory, registry);
        registry.add(mushroom);

        mushroom.onInteract();

        assertEquals(1, inventory.count(ItemType.MUSHROOM));
        assertFalse(registry.getAll().contains(mushroom));
    }

    @Test
    void aMushroomStaysOnTheGroundWhenTheInventoryIsFull() throws InventoryException {
        GameRegistry registry = new GameRegistry();
        Inventory full = new Inventory(1);
        full.add(ItemType.STONE, ItemStack.MAX_STACK);
        Mushroom mushroom = new Mushroom(full, registry);
        mushroom.setHudNotifier(hud);
        registry.add(mushroom);

        mushroom.onInteract();

        assertTrue(registry.getAll().contains(mushroom));
        assertEquals(0, full.count(ItemType.MUSHROOM));
        assertEquals(1, hudMessages.size());
    }

    // Baú

    @Test
    void chestGivesStoneToThePlayer() {
        Inventory inventory = new Inventory(6);
        new Chest(inventory, ItemType.STONE, 5).onInteract();   // antes: new Chest(inventory)
        assertEquals(5, inventory.count(ItemType.STONE));
    }

    @Test
    void allItemsAreInteractable() {
        Interactable[] objects = {
                new Door(), new Sign("x"), new Chest(new Inventory(6), ItemType.STONE, 5),
                new Mushroom(new Inventory(6), new GameRegistry())
        };
        for (Interactable object : objects) {
            assertDoesNotThrow(object::onInteract);   // chamado pela interface, sem saber a classe concreta
        }
    }

    // Item quando é largado

    @Test
    void pickingUpADroppedItemReturnsItToTheInventory() {
        GameRegistry registry = new GameRegistry();
        Inventory inventory = new Inventory(6);
        DroppedItem dropped = new DroppedItem(ItemType.STONE, 4, inventory, registry);
        registry.add(dropped);

        dropped.onInteract();

        assertEquals(4, inventory.count(ItemType.STONE));
        assertFalse(registry.getAll().contains(dropped));
    }

    @Test
    void aDroppedItemStaysOnTheGroundWhenTheInventoryIsFull() throws InventoryException {
        GameRegistry registry = new GameRegistry();
        Inventory full = new Inventory(1);
        full.add(ItemType.DIRT, ItemStack.MAX_STACK);
        DroppedItem dropped = new DroppedItem(ItemType.STONE, 1, full, registry);
        registry.add(dropped);

        dropped.onInteract();

        assertTrue(registry.getAll().contains(dropped));
        assertEquals(0, full.count(ItemType.STONE));
    }
}
