package jogo.gameobject.item;

import jogo.engine.GameRegistry;
import jogo.exceptions.GameExceptions.InventoryFullException;
import jogo.inventory.Inventory;
import jogo.inventory.ItemType;

/** Item largado pelo jogador no chão, ao interagir (tecla E) volta para o inventário. */
public class DroppedItem extends Item {

    private final ItemType itemType;
    private final int amount;
    private final Inventory playerInventory;
    private final GameRegistry registry;

    public DroppedItem(ItemType itemType, int amount, Inventory playerInventory, GameRegistry registry) {
        super( itemType.getDisplayName() + "Drop");
        if (amount <= 0) {
            throw new IllegalArgumentException("A quantidade nao pode ser negativa");
        }
        this.itemType = itemType;
        this.amount = amount;
        this.playerInventory = playerInventory;
        this.registry = registry;
    }

    public ItemType getItemType() { return itemType; }
    public int getAmount() { return amount; }

    @Override
    public void onInteract() {
        try {
            playerInventory.add(itemType, amount);
            registry.remove(this);
            notifyPlayer("Apanhaste " + amount + "x " + itemType.getDisplayName());
        } catch (InventoryFullException e) {
            notifyPlayer("Inventário cheio!");
        }
    }
}