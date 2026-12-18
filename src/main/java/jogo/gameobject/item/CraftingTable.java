package jogo.gameobject.item;

import jogo.crafting.RecipeBook;
import jogo.engine.CraftingScreen;
import jogo.inventory.Inventory;

/** Mesa de crafting: ao interagir (tecla E) abre o menu de receitas. */
public class CraftingTable extends Item {

    private final RecipeBook recipeBook;
    private final Inventory playerInventory;
    private final CraftingScreen screen;

    public CraftingTable(RecipeBook recipeBook, Inventory playerInventory, CraftingScreen screen) {
        super("Crafting Table");
        this.recipeBook = recipeBook;
        this.playerInventory = playerInventory;
        this.screen = screen;
    }

    @Override
    public void onInteract() {
        screen.open(recipeBook, playerInventory);
    }
}