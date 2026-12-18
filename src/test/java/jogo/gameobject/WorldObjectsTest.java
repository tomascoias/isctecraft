package jogo.gameobject;

import jogo.engine.GameRegistry;
import jogo.exceptions.GameExceptions.InventoryException;
import jogo.gameobject.character.Player;
import jogo.gameobject.item.Campfire;
import jogo.gameobject.item.Chest;
import jogo.gameobject.item.Mushroom;
import jogo.gameobject.item.SignPost;
import jogo.gameobject.item.Torch;
import jogo.gameobject.item.WorldObjectFactory;
import jogo.inventory.Inventory;
import jogo.inventory.ItemType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes unitários JUnit 5 para os objetos do mundo ({@link Chest}, {@link Mushroom},
 * {@link Campfire}, {@link Torch}, {@link SignPost}) e {@link WorldObjectFactory}.
 *
 * @author João Milca
 */
class WorldObjectsTest {

    @Test
    void chestGivesRewardOnlyOnceAndStaysClosedIfFull() throws InventoryException {
        Inventory fullInv = new Inventory(1);
        fullInv.add(ItemType.WOOD, 64);

        Chest chest = WorldObjectFactory.createChest(fullInv);
        chest.onInteract();
        assertFalse(chest.isOpened()); // não abriu porque inventário estava cheio

        Inventory inv = new Inventory(6);
        Chest chest2 = WorldObjectFactory.createChest(inv);
        chest2.onInteract();
        assertTrue(chest2.isOpened());
        assertEquals(5, inv.count(ItemType.STONE));

        chest2.onInteract(); // segunda interação não dá mais itens
        assertEquals(5, inv.count(ItemType.STONE));
    }

    @Test
    void mushroomCollectsAndHealsWithoutInfiniteUses() {
        Inventory inv = new Inventory(6);
        GameRegistry registry = new GameRegistry();
        Player player = new Player();
        player.setHealth(60);

        Mushroom mushroom = WorldObjectFactory.createMushroom(inv, registry);
        registry.add(mushroom);

        mushroom.onInteract();
        assertTrue(mushroom.isCollected());
        assertEquals(1, inv.count(ItemType.MUSHROOM));
        assertFalse(registry.getAll().contains(mushroom));

        // 1.ª utilização consome o cogumelo do inventário e cura +15
        assertTrue(mushroom.use(player));
        assertEquals(75, player.getHealth());
        assertEquals(0, inv.count(ItemType.MUSHROOM));

        // 2.ª utilização tem de falhar (sem cura infinita)
        assertFalse(mushroom.use(player));
        assertEquals(75, player.getHealth());
    }

    @Test
    void campfireRequiresWoodToLightAndHealsWhenLit() throws InventoryException {
        Inventory inv = new Inventory(6);
        Player player = new Player();
        player.setHealth(70);

        Campfire campfire = WorldObjectFactory.createCampfire(inv);
        campfire.onInteract(); // sem madeira
        assertFalse(campfire.isLit());
        assertFalse(campfire.use(player));

        inv.add(ItemType.WOOD, 1);
        campfire.onInteract(); // consome 1 madeira e acende
        assertTrue(campfire.isLit());
        assertEquals(0, inv.count(ItemType.WOOD));

        assertTrue(campfire.use(player));
        assertEquals(90, player.getHealth());
    }

    @Test
    void torchTracksDurabilityAndHandlesNullTarget() {
        Player player = new Player();
        Torch torch = WorldObjectFactory.createTorch(1);

        assertFalse(torch.use(null));
        assertEquals(1, torch.getDurability()); // alvo nulo não gasta durabilidade

        assertTrue(torch.use(player));
        assertTrue(torch.isLit());
        assertEquals(0, torch.getDurability());

        assertFalse(torch.use(player)); // durabilidade esgotada
    }

    @Test
    void signPostCountsReads() {
        SignPost sign = WorldObjectFactory.createSignPost("Aviso de teste");
        assertEquals(0, sign.getReadCount());
        sign.onInteract();
        sign.onInteract();
        assertEquals(2, sign.getReadCount());
    }
}
