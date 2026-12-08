package jogo.gameobject.item;

import jogo.exceptions.GameExceptions.InventoryException;
import jogo.inventory.Inventory;
import jogo.inventory.ItemType;

/** Baú que dá pedra ao jogador quando se interage com ele (tecla E). */
public class Chest extends Item {

    private final Inventory playerInventory;

    public Chest(Inventory playerInventory) {
        super("Chest");
        this.playerInventory = playerInventory;
    }

    @Override
    public void onInteract() {
        try {
            playerInventory.add(ItemType.STONE, 5);
            System.out.println("Recebeste 5x "+ ItemType.STONE.getDisplayName()+"!");
            playerInventory.print();
        } catch (InventoryException e) {
            System.out.println("Não consegui dar itens: " + e.getMessage());
        }
    }
}