package jogo.gameobject.item;

import jogo.crafting.RecipeBook;
import jogo.engine.CraftingScreen;
import jogo.engine.GameRegistry;
import jogo.inventory.Inventory;
import jogo.inventory.ItemType;

/**
 * Fábrica responsável por centralizar a criação de objetos interativos do mundo
 * (Padrão de Desenho Factory), isolando a instanciação da lógica principal do jogo.
 *
 * @author João Milca
 * @see Item
 */
public final class WorldObjectFactory {

    private WorldObjectFactory() {}

    /**
     * Cria um baú com a recompensa padrão (5x Pedra).
     *
     * @param inventory Inventário do jogador.
     * @return Nova instância de {@link Chest}.
     */
    public static Chest createChest(Inventory inventory) {
        return new Chest(inventory);
    }

    /**
     * Cria um baú com recompensa personalizada.
     *
     * @param inventory Inventário do jogador.
     * @param rewardType Tipo de item da recompensa.
     * @param amount Quantidade da recompensa.
     * @return Nova instância de {@link Chest}.
     */
    public static Chest createChest(Inventory inventory, ItemType rewardType, int amount) {
        return new Chest(inventory, rewardType, amount);
    }

    /**
     * Cria uma mesa de crafting ligada ao livro de receitas e ao inventário.
     *
     * @param recipeBook Livro de receitas.
     * @param inventory Inventário do jogador.
     * @param screen Interface do ecrã de crafting.
     * @return Nova instância de {@link CraftingTable}.
     */
    public static CraftingTable createCraftingTable(RecipeBook recipeBook, Inventory inventory, CraftingScreen screen) {
        return new CraftingTable(recipeBook, inventory, screen);
    }

    /**
     * Cria um cogumelo colecionável no mundo.
     *
     * @param inventory Inventário do jogador.
     * @param registry Registo de objetos do mundo.
     * @return Nova instância de {@link Mushroom}.
     */
    public static Mushroom createMushroom(Inventory inventory, GameRegistry registry) {
        return new Mushroom(inventory, registry);
    }

    /**
     * Cria uma fogueira inicialmente apagada.
     *
     * @param inventory Inventário do jogador.
     * @return Nova instância de {@link Campfire}.
     */
    public static Campfire createCampfire(Inventory inventory) {
        return new Campfire(inventory);
    }

    /**
     * Cria uma tocha com durabilidade padrão.
     *
     * @return Nova instância de {@link Torch}.
     */
    public static Torch createTorch() {
        return new Torch();
    }

    /**
     * Cria uma tocha com durabilidade máxima personalizada.
     *
     * @param maxDurability Durabilidade máxima.
     * @return Nova instância de {@link Torch}.
     */
    public static Torch createTorch(int maxDurability) {
        return new Torch(maxDurability);
    }

    /**
     * Cria uma placa informativa com a mensagem indicada.
     *
     * @param message Texto da placa.
     * @return Nova instância de {@link SignPost}.
     */
    public static SignPost createSignPost(String message) {
        return new SignPost(message);
    }
}
