package jogo.engine;

import jogo.crafting.RecipeBook;
import jogo.inventory.Inventory;

public interface CraftingScreen {

    /** Abre o menu com as receitas do livro, a partir do inventário. */
    void open(RecipeBook recipeBook, Inventory inventory);
}