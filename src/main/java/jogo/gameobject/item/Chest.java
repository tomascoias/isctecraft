package jogo.gameobject.item;

import jogo.exceptions.GameExceptions.InventoryException;
import jogo.inventory.Inventory;
import jogo.inventory.ItemType;

/** Baú que dá uma quantidade fixa de um item ao jogador quando se interage com ele (tecla E). */
public class Chest extends Item {

    private final Inventory playerInventory;
    private final ItemType itemType;
    private final int amount;

    public Chest(Inventory playerInventory, ItemType itemType, int amount) {
        super("Chest");
        if (itemType == null || amount <= 0) {
            throw new IllegalArgumentException("O baú precisa de um item e de uma quantidade positiva");
        }
        this.playerInventory = playerInventory;
        this.itemType = itemType;
        this.amount = amount;
    }

    public ItemType getItemType() {
        return itemType;
    }

    public int getAmount() {
        return amount;
    }

    @Override
    public void onInteract() {
        try {
            playerInventory.add(itemType, amount);
            notifyPlayer("Recebeste " + amount + "x " + itemType.getDisplayName() + "!");
            playerInventory.print();
        } catch (InventoryException e) {
            notifyPlayer("Não consegui dar itens: " + e.getMessage());
        }
    }
}