package jogo.inventory;

import jogo.exceptions.GameExceptions.InventoryException;
import jogo.inventory.ItemType;

public class InventoryDemo {
    public static void main(String[] args) {
        Inventory inv = new Inventory(6);
        try {
            inv.add(ItemType.DIRT, 10);
            inv.add(ItemType.WOOD, 70);
            inv.remove(ItemType.DIRT, 3);
            inv.print();
            inv.remove(ItemType.STONE, 1);   // não tenho pedra: tem de dar erro
        } catch (InventoryException e) {
            System.out.println("Erro: " + e.getMessage());
        }
    }
}