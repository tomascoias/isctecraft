package jogo.gameobject.item;

import jogo.crafting.RecipeBook;
import jogo.engine.CraftingScreen;
import jogo.inventory.Inventory;

/**
 * Mesa de crafting no mundo: ao interagir (tecla E), abre o ecrã de receitas
 * associado ao livro de receitas e ao inventário do jogador.
 *
 * @author João Milca
 * @see RecipeBook
 * @see CraftingScreen
 */
public class CraftingTable extends Item {

    private final RecipeBook recipeBook;
    private final Inventory playerInventory;
    private final CraftingScreen screen;

    /**
     * Cria uma mesa de crafting ligada aos sistemas de receitas e inventário.
     *
     * @param recipeBook Livro de receitas disponíveis.
     * @param playerInventory Inventário do jogador.
     * @param screen Interface abstrata do ecrã de crafting.
     * @throws NullPointerException Se algum dos argumentos for nulo.
     */
    public CraftingTable(RecipeBook recipeBook, Inventory playerInventory, CraftingScreen screen) {
        super("Crafting Table");
        if (recipeBook == null) {
            throw new NullPointerException("O RecipeBook não pode ser nulo.");
        }
        if (playerInventory == null) {
            throw new NullPointerException("O inventário do jogador não pode ser nulo.");
        }
        if (screen == null) {
            throw new NullPointerException("O CraftingScreen não pode ser nulo.");
        }
        this.recipeBook = recipeBook;
        this.playerInventory = playerInventory;
        this.screen = screen;
    }

    /**
     * Abre o ecrã de crafting com as receitas e o inventário atual do jogador.
     */
    @Override
    public void onInteract() {
        screen.open(recipeBook, playerInventory);
    }

    @Override
    public String toString() {
        return getName() + " (" + recipeBook.getAll().size() + " receitas)";
    }
}
