package jogo.crafting;

import jogo.exceptions.GameExceptions.CraftingException;
import jogo.exceptions.GameExceptions.InventoryException;
import jogo.inventory.Inventory;
import jogo.inventory.ItemType;

/** Teste rápido do crafting, sem abrir o jogo. */
public class CraftingDemo {

    public static void main(String[] args) throws InventoryException {
        RecipeBook book = RecipeBook.createDefault();

        System.out.println("--- Receitas ---");
        for (Recipe recipe : book.getAll()) {
            System.out.println(recipe);
        }

        System.out.println("--- Fabrico normal ---");
        Inventory inv = new Inventory(6);
        inv.add(ItemType.WOOD, 2);
        tryCraft(book, ItemType.PLANKS, inv);   // 1 madeira -> 4 tábuas
        tryCraft(book, ItemType.STICK, inv);    // 2 tábuas -> 4 paus
        inv.print();

        System.out.println("--- Erro: não existe receita ---");
        tryCraft(book, ItemType.WOOD, inv);

        System.out.println("--- Erro: faltam ingredientes ---");
        tryCraft(book, ItemType.STICK, new Inventory(6));

        System.out.println("--- Erro: sem espaço (o inventário fica como estava) ---");
        Inventory full = new Inventory(1);
        full.add(ItemType.WOOD, 64);
        tryCraft(book, ItemType.PLANKS, full);
        full.print();
    }

    private static void tryCraft(RecipeBook book, ItemType result, Inventory inv) {
        try {
            book.craft(result, inv);
            System.out.println("Fabricado: " + result.getDisplayName());
        } catch (CraftingException | InventoryException e) {
            System.out.println("Erro: " + e.getMessage());
        }
    }
}