package jogo.crafting;

import jogo.exceptions.GameExceptions.CraftingException;
import jogo.exceptions.GameExceptions.InventoryException;
import jogo.exceptions.GameExceptions.InventoryFullException;
import jogo.exceptions.GameExceptions.MissingIngredientsException;
import jogo.inventory.Inventory;
import jogo.inventory.ItemType;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Uma receita de crafting: um conjunto de ingredientes que se transforma
 * numa certa quantidade de um item resultado.
 */
public class Recipe {

    private final ItemType result;
    private final int resultAmount;
    private final Map<ItemType, Integer> ingredients = new EnumMap<>(ItemType.class);

    public Recipe(ItemType result, int resultAmount) {
        this.result = result;
        this.resultAmount = resultAmount;
    }

    public Recipe addIngredient(ItemType type, int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("A quantidade tem de ser positiva: " + amount);
        }
        ingredients.put(type, amount);
        return this;
    }

    public ItemType getResult() {
        return result;
    }

    public int getResultAmount() {
        return resultAmount;
    }

    public Map<ItemType, Integer> getIngredients() {
        return new EnumMap<>(ingredients);
    }

    public boolean canCraft(Inventory inventory) {
        for (Map.Entry<ItemType, Integer> entry : ingredients.entrySet()) {
            if (inventory.count(entry.getKey()) < entry.getValue()) {
                return false;
            }
        }
        return true;
    }

    public void craft(Inventory inventory) throws CraftingException, InventoryException {
        checkIngredients(inventory);
        removeIngredients(inventory);
        try {
            inventory.add(result, resultAmount);
        } catch (InventoryFullException e) {
            returnIngredients(inventory);   // desfaz: o jogador não perde nada
            throw e;
        }
    }

    private void checkIngredients(Inventory inventory) throws MissingIngredientsException {
        List<String> missing = new ArrayList<>();
        for (Map.Entry<ItemType, Integer> entry : ingredients.entrySet()) {
            int have = inventory.count(entry.getKey());
            if (have < entry.getValue()) {
                missing.add(entry.getValue() + "x " + entry.getKey().getDisplayName() + " (tens " + have + ")");
            }
        }
        if (!missing.isEmpty()) {
            throw new MissingIngredientsException("Faltam ingredientes para "
                    + result.getDisplayName() + ": " + String.join(", ", missing));
        }
    }

    private void removeIngredients(Inventory inventory) throws InventoryException {
        for (Map.Entry<ItemType, Integer> entry : ingredients.entrySet()) {
            inventory.remove(entry.getKey(), entry.getValue());
        }
    }

    private void returnIngredients(Inventory inventory) throws InventoryException {
        for (Map.Entry<ItemType, Integer> entry : ingredients.entrySet()) {
            inventory.add(entry.getKey(), entry.getValue());
        }
    }

    @Override
    public String toString() {
        List<String> parts = new ArrayList<>();
        for (Map.Entry<ItemType, Integer> entry : ingredients.entrySet()) {
            parts.add(entry.getValue() + "x " + entry.getKey().getDisplayName());
        }
        return String.join(" + ", parts) + " -> " + resultAmount + "x " + result.getDisplayName();
    }
}