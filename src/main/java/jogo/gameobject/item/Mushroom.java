package jogo.gameobject.item;

import jogo.engine.GameRegistry;
import jogo.exceptions.GameExceptions.InventoryFullException;
import jogo.inventory.Inventory;
import jogo.inventory.ItemType;

public class Mushroom extends Item{
    private final Inventory playerInventory;
    private final GameRegistry registry;

    public Mushroom(Inventory playerInventory, GameRegistry registry){
        super("Mushrowm");
        this.playerInventory = playerInventory;
        this.registry = registry;
    }

    @Override
    public void onInteract(){
        try {
            playerInventory.add(ItemType.MUSHROOM, 1);
            registry.remove(this);
            System.out.println("Apanhaste 1x " + ItemType.MUSHROOM.getDisplayName());
        } catch (InventoryFullException e) {
            System.out.println("Inventário cheio!");
        }
    }
}
