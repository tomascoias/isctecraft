package jogo.gameobject.item;

import jogo.exceptions.GameExceptions.InventoryException;
import jogo.inventory.Inventory;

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
            playerInventory.add("stone", 5);
            System.out.println("Recebeste 5 pedras!");
            playerInventory.print();
        } catch (InventoryException e) {
            System.out.println("Não consegui dar itens: " + e.getMessage());
        }
    }
}