package jogo.crafting;

import jogo.exceptions.GameExceptions.CraftingException;
import jogo.exceptions.GameExceptions.InventoryException;
import jogo.exceptions.GameExceptions.InventoryFullException;
import jogo.exceptions.GameExceptions.MissingIngredientsException;
import jogo.exceptions.GameExceptions.UnknownRecipeException;
import jogo.inventory.Inventory;
import jogo.inventory.ItemStack;
import jogo.inventory.ItemType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes unitários do crafting: receitas, fabrico, validações e exceções.
 */
class RecipeBookTest {

    private final RecipeBook book = RecipeBook.createDefault();

    @Test
    void defaultBookHasAtLeastFourRecipes() {
        assertTrue(book.getAll().size() >= 4);
    }

    @Test
    void woodBecomesPlanks() throws InventoryException, CraftingException {
        Inventory inventory = new Inventory(6);
        inventory.add(ItemType.WOOD, 1);

        book.craft(ItemType.PLANKS, inventory);

        assertEquals(0, inventory.count(ItemType.WOOD));
        assertEquals(4, inventory.count(ItemType.PLANKS));
    }

    @Test
    void recipesCanBeChainedUntilAPickaxe() throws InventoryException, CraftingException {
        Inventory inventory = new Inventory(6);
        inventory.add(ItemType.WOOD, 2);

        book.craft(ItemType.PLANKS, inventory);          // 1 madeira -> 4 tábuas
        book.craft(ItemType.PLANKS, inventory);          // 1 madeira -> 4 tábuas (8 no total)
        book.craft(ItemType.STICK, inventory);           // 2 tábuas -> 4 paus
        book.craft(ItemType.WOODEN_PICKAXE, inventory);  // 3 tábuas + 2 paus

        assertEquals(1, inventory.count(ItemType.WOODEN_PICKAXE));
        assertEquals(3, inventory.count(ItemType.PLANKS));
        assertEquals(2, inventory.count(ItemType.STICK));
    }

    @Test
    void mushroomSoupNeedsThreeMushrooms() throws InventoryException, CraftingException {
        Inventory inventory = new Inventory(6);
        inventory.add(ItemType.MUSHROOM, 3);
        book.craft(ItemType.MUSHROOM_SOUP, inventory);
        assertEquals(1, inventory.count(ItemType.MUSHROOM_SOUP));
        assertEquals(0, inventory.count(ItemType.MUSHROOM));
    }

    @Test
    void missingIngredientsThrowAndTheMessageSaysWhatIsMissing() throws InventoryException {
        Inventory inventory = new Inventory(6);
        inventory.add(ItemType.PLANKS, 1);

        MissingIngredientsException e = assertThrows(MissingIngredientsException.class,
                () -> book.craft(ItemType.STICK, inventory));

        assertTrue(e.getMessage().contains("Tábuas"));
        assertEquals(1, inventory.count(ItemType.PLANKS));   // nada foi gasto
        assertEquals(0, inventory.count(ItemType.STICK));
    }

    @Test
    void askingForAnItemWithoutRecipeThrows() {
        assertThrows(UnknownRecipeException.class, () -> book.craft(ItemType.WOOD, new Inventory(6)));
    }

    @Test
    void ifTheResultDoesNotFitTheIngredientsAreGivenBack() throws InventoryException {
        Inventory inventory = new Inventory(1);
        inventory.add(ItemType.WOOD, ItemStack.MAX_STACK);   // o único slot está cheio de madeira

        assertThrows(InventoryFullException.class, () -> book.craft(ItemType.PLANKS, inventory));

        assertEquals(ItemStack.MAX_STACK, inventory.count(ItemType.WOOD));   // a madeira voltou
        assertEquals(0, inventory.count(ItemType.PLANKS));
    }

    @Test
    void canCraftReflectsTheInventory() throws InventoryException, CraftingException {
        Inventory inventory = new Inventory(6);
        Recipe planks = book.get(ItemType.PLANKS);
        assertFalse(planks.canCraft(inventory));
        inventory.add(ItemType.WOOD, 1);
        assertTrue(planks.canCraft(inventory));
    }

    @Test
    void addIngredientRejectsNonPositiveAmounts() {
        Recipe recipe = new Recipe(ItemType.PLANKS, 4);
        assertThrows(IllegalArgumentException.class, () -> recipe.addIngredient(ItemType.WOOD, 0));
        assertThrows(IllegalArgumentException.class, () -> recipe.addIngredient(ItemType.WOOD, -2));
    }

    @Test
    void getAllAndGetIngredientsReturnCopies() throws UnknownRecipeException {
        int before = book.getAll().size();
        List<Recipe> copy = book.getAll();
        copy.clear();
        assertEquals(before, book.getAll().size());

        Recipe planks = book.get(ItemType.PLANKS);
        planks.getIngredients().clear();
        assertFalse(planks.getIngredients().isEmpty());
    }
}
