package jogo.gameobject.item;

import jogo.exceptions.GameExceptions.NotEnoughItemsException;
import jogo.gameobject.Usable;
import jogo.gameobject.character.Character;
import jogo.inventory.Inventory;
import jogo.inventory.ItemType;

/**
 * Fogueira interativa no mundo.
 * Pode ser acesa com a tecla E consumindo 1 unidade de Madeira do inventário,
 * ou apagada se já estiver acesa. Enquanto acesa, pode ser usada ({@link Usable})
 * para aquecer e recuperar vida a uma personagem.
 *
 * @author João Milca
 * @see Usable
 * @see Inventory
 */
public class Campfire extends Item implements Usable {

    private static final int WOOD_COST = 1;
    private static final int HEAL_AMOUNT = 20;
    private static final int MAX_HEALTH = 100;

    private final Inventory playerInventory;
    private boolean lit;

    /**
     * Cria uma fogueira inicialmente apagada.
     *
     * @param playerInventory Inventário de onde é consumida a madeira para acender a fogueira.
     * @throws NullPointerException Se o inventário for nulo.
     */
    public Campfire(Inventory playerInventory) {
        this(playerInventory, false);
    }

    /**
     * Cria uma fogueira com estado inicial configurável.
     *
     * @param playerInventory Inventário associado ao jogador.
     * @param initiallyLit {@code true} se a fogueira começar acesa.
     * @throws NullPointerException Se o inventário for nulo.
     */
    public Campfire(Inventory playerInventory, boolean initiallyLit) {
        super("Campfire");
        if (playerInventory == null) {
            throw new NullPointerException("O inventário do jogador não pode ser nulo.");
        }
        this.playerInventory = playerInventory;
        this.lit = initiallyLit;
    }

    /**
     * Indica se a fogueira está acesa.
     *
     * @return {@code true} se estiver acesa; {@code false} se estiver apagada.
     */
    public boolean isLit() {
        return lit;
    }

    /**
     * Alterna o estado da fogueira: se estiver apagada, tenta consumir 1x Madeira
     * para a acender; se estiver acesa, apaga-a.
     */
    @Override
    public void onInteract() {
        if (lit) {
            lit = false;
            System.out.println("Apagaste a fogueira.");
            return;
        }
        try {
            playerInventory.remove(ItemType.WOOD, WOOD_COST);
            lit = true;
            System.out.println("Acendeste a fogueira! (-" + WOOD_COST + "x "
                    + ItemType.WOOD.getDisplayName() + ")");
        } catch (NotEnoughItemsException e) {
            System.out.println("Não foi possível acender a fogueira: " + e.getMessage());
        }
    }

    /**
     * Aquece a personagem alvo junto à fogueira acesa, restaurando pontos de vida.
     *
     * @param target Personagem que descansa junto à fogueira.
     * @return {@code true} se a personagem recuperou vida; {@code false} se a fogueira estiver apagada ou a personagem não precisar de cura.
     */
    @Override
    public boolean use(Character target) {
        if (target == null) {
            return false;
        }
        if (!lit) {
            System.out.println("A fogueira está apagada. Acende-a primeiro com Madeira.");
            return false;
        }
        if (target.getHealth() >= MAX_HEALTH) {
            System.out.println(target.getName() + " já está com a vida no máximo.");
            return false;
        }
        int newHealth = Math.min(MAX_HEALTH, target.getHealth() + HEAL_AMOUNT);
        int gained = newHealth - target.getHealth();
        target.setHealth(newHealth);
        System.out.println(target.getName() + " aqueceu-se na fogueira e recuperou " + gained
                + " de vida (vida atual: " + newHealth + ").");
        return true;
    }

    @Override
    public boolean canUse(Character target) {
        return lit && target != null && target.getHealth() < MAX_HEALTH;
    }

    @Override
    public String getUseDescription() {
        return "Quando acesa, restaura " + HEAL_AMOUNT + " pontos de vida (máximo " + MAX_HEALTH + ").";
    }

    @Override
    public String toString() {
        return getName() + " [" + (lit ? "acesa" : "apagada") + "]";
    }
}
