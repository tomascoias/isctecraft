package jogo.inventory;

import jogo.exceptions.GameExceptions.InventoryException;

public class InventoryDemo {
    public static void main(String[] args) {
        Inventory inv = new Inventory(6);
        try {
            inv.add("dirt", 10);
            inv.add("wood", 70);
            inv.remove("dirt", 3);
            inv.print();
            inv.remove("stone", 1);   // não tenho pedra: tem de dar erro
        } catch (InventoryException e) {
            System.out.println("Erro: " + e.getMessage());
        }
    }
}