package jogo.crafting;

import jogo.exceptions.GameExceptions.CraftingException;
import jogo.exceptions.GameExceptions.InventoryException;
import jogo.exceptions.GameExceptions.UnknownRecipeException;
import jogo.inventory.Inventory;
import jogo.inventory.ItemType;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Livro de receitas: guarda todas as receitas do jogo, indexadas pelo item que produzem. */
public class RecipeBook {

    private final Map<ItemType, Recipe> recipes = new EnumMap<>(ItemType.class);

    public void add(Recipe recipe) {
        recipes.put(recipe.getResult(), recipe);
    }

    public Recipe get(ItemType result) throws UnknownRecipeException {
        Recipe recipe = recipes.get(result);
        if (recipe == null) {
            throw new UnknownRecipeException("Não existe receita para " + result.getDisplayName());
        }
        return recipe;
    }

    public void craft(ItemType result, Inventory inventory) throws CraftingException, InventoryException {
        get(result).craft(inventory);
    }

    public List<Recipe> getAll() {
        return new ArrayList<>(recipes.values());
    }

    /** Sitio das Receitas */
    public static RecipeBook createDefault() {
        RecipeBook book = new RecipeBook();

        // Receita de Madeira
        book.add(new Recipe(ItemType.PLANKS, 4)
                .addIngredient(ItemType.WOOD, 1));

        // Receita de Pau
        book.add(new Recipe(ItemType.STICK, 4)
                .addIngredient(ItemType.PLANKS, 2));

        // Receita de Pickaxe de Madeira
        book.add(new Recipe(ItemType.WOODEN_PICKAXE, 1)
                .addIngredient(ItemType.PLANKS, 3)
                .addIngredient(ItemType.STICK, 2));

        // Receita de Pickaxe de Pedra
        book.add(new Recipe(ItemType.STONE_PICKAXE, 1)
                .addIngredient(ItemType.STONE, 3)
                .addIngredient(ItemType.STICK, 2));

        // Receita de Sopa de Cogumelos
        book.add(new Recipe(ItemType.MUSHROOM_SOUP, 1)
                .addIngredient(ItemType.MUSHROOM, 3));

        return book;
    }
}