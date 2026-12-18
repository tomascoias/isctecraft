package jogo.gameobject.item;

import jogo.exceptions.GameExceptions.InventoryException;
import jogo.inventory.Inventory;
import jogo.inventory.ItemType;

/**
 * Baú de tesouro colocado no mundo que entrega uma recompensa ao inventário
 * do jogador na primeira interação com a tecla E, alterando o seu estado para aberto.
 *
 * @author João Milca
 * @see Inventory
 * @see ItemType
 */
public class Chest extends Item {

    private static final ItemType DEFAULT_REWARD = ItemType.STONE;
    private static final int DEFAULT_AMOUNT = 5;

    private final Inventory playerInventory;
    private final ItemType rewardType;
    private final int rewardAmount;
    private boolean opened;

    /**
     * Cria um baú com a recompensa padrão (5 unidades de Pedra).
     *
     * @param playerInventory Inventário do jogador que receberá os itens.
     * @throws NullPointerException Se o inventário for nulo.
     */
    public Chest(Inventory playerInventory) {
        this(playerInventory, DEFAULT_REWARD, DEFAULT_AMOUNT);
    }

    /**
     * Cria um baú com uma recompensa personalizada.
     *
     * @param playerInventory Inventário do jogador que receberá os itens.
     * @param rewardType Tipo de item contido no baú.
     * @param rewardAmount Quantidade de itens contida no baú (deve ser positiva).
     * @throws NullPointerException Se o inventário ou o tipo de recompensa forem nulos.
     * @throws IllegalArgumentException Se a quantidade da recompensa não for positiva.
     */
    public Chest(Inventory playerInventory, ItemType rewardType, int rewardAmount) {
        super("Chest");
        if (playerInventory == null) {
            throw new NullPointerException("O inventário do jogador não pode ser nulo.");
        }
        if (rewardType == null) {
            throw new NullPointerException("O tipo de recompensa não pode ser nulo.");
        }
        if (rewardAmount <= 0) {
            throw new IllegalArgumentException("A quantidade da recompensa deve ser positiva: " + rewardAmount);
        }
        this.playerInventory = playerInventory;
        this.rewardType = rewardType;
        this.rewardAmount = rewardAmount;
        this.opened = false;
    }

    /**
     * Indica se o baú já foi aberto.
     *
     * @return {@code true} se o baú já foi aberto e esvaziado.
     */
    public boolean isOpened() {
        return opened;
    }

    /**
     * Devolve o tipo de item guardado no baú.
     *
     * @return Tipo de item da recompensa.
     */
    public ItemType getRewardType() {
        return rewardType;
    }

    /**
     * Devolve a quantidade de itens guardada no baú.
     *
     * @return Quantidade da recompensa.
     */
    public int getRewardAmount() {
        return rewardAmount;
    }

    /**
     * Abre o baú na primeira interação e transfere a recompensa para o inventário.
     * Se o inventário estiver cheio, o baú permanece fechado para não perder itens.
     */
    @Override
    public void onInteract() {
        if (opened) {
            System.out.println("O baú já está vazio.");
            return;
        }
        try {
            playerInventory.add(rewardType, rewardAmount);
            opened = true;
            System.out.println("Abriste o baú e recebeste " + rewardAmount + "x "
                    + rewardType.getDisplayName() + "!");
            playerInventory.print();
        } catch (InventoryException e) {
            System.out.println("Não foi possível abrir o baú: " + e.getMessage());
        }
    }

    @Override
    public String toString() {
        return getName() + " [" + (opened ? "aberto" : rewardAmount + "x " + rewardType.getDisplayName()) + "]";
    }
}
