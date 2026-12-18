package jogo.gameobject.item;

import jogo.engine.GameRegistry;
import jogo.exceptions.GameExceptions.InventoryFullException;
import jogo.exceptions.GameExceptions.NotEnoughItemsException;
import jogo.gameobject.Usable;
import jogo.gameobject.character.Character;
import jogo.inventory.Inventory;
import jogo.inventory.ItemType;

/**
 * Cogumelo colecionável presente no mundo.
 * Ao interagir (tecla E), é recolhido para o inventário e removido do mundo.
 * Também pode ser utilizado ({@link Usable}) para restaurar pontos de vida,
 * consumindo o próprio cogumelo do mundo ou 1 unidade do inventário (evitando cura infinita).
 *
 * @author João Milca
 * @see Usable
 * @see Inventory
 */
public class Mushroom extends Item implements Usable {

    private static final int HEAL_AMOUNT = 15;
    private static final int MAX_HEALTH = 100;

    private final Inventory playerInventory;
    private final GameRegistry registry;
    private boolean collected;

    /**
     * Cria um cogumelo no mundo.
     *
     * @param playerInventory Inventário do jogador onde o cogumelo será guardado.
     * @param registry Registo de objetos do mundo para remoção após recolha.
     * @throws NullPointerException Se o inventário ou o registo forem nulos.
     */
    public Mushroom(Inventory playerInventory, GameRegistry registry) {
        super("Mushroom");
        if (playerInventory == null) {
            throw new NullPointerException("O inventário do jogador não pode ser nulo.");
        }
        if (registry == null) {
            throw new NullPointerException("O registo do mundo não pode ser nulo.");
        }
        this.playerInventory = playerInventory;
        this.registry = registry;
        this.collected = false;
    }

    /**
     * Indica se este cogumelo já foi recolhido ou consumido do mundo.
     *
     * @return {@code true} se já não estiver disponível no mundo.
     */
    public boolean isCollected() {
        return collected;
    }

    /**
     * Devolve a quantidade de vida restaurada ao utilizar este cogumelo.
     *
     * @return Pontos de vida restaurados.
     */
    public int getHealAmount() {
        return HEAL_AMOUNT;
    }

    /**
     * Recolhe o cogumelo para o inventário e remove-o do registo do mundo.
     * Se o inventário estiver cheio, permanece no mundo.
     */
    @Override
    public void onInteract() {
        if (collected) {
            return;
        }
        try {
            playerInventory.add(ItemType.MUSHROOM, 1);
            collected = true;
            registry.remove(this);
            System.out.println("Apanhaste 1x " + ItemType.MUSHROOM.getDisplayName() + "!");
        } catch (InventoryFullException e) {
            System.out.println("Inventário cheio! Não foi possível apanhar o cogumelo.");
        }
    }

    /**
     * Consome um cogumelo para restaurar pontos de vida à personagem alvo.
     * Se ainda estiver no mundo, consome-o diretamente e remove-o do registo;
     * se já tiver sido recolhido, consome 1 unidade de {@link ItemType#MUSHROOM} do inventário.
     *
     * @param target Personagem que consome o cogumelo.
     * @return {@code true} se a vida foi restaurada; {@code false} caso contrário.
     */
    @Override
    public boolean use(Character target) {
        if (!canUse(target)) {
            return false;
        }
        if (collected) {
            try {
                playerInventory.remove(ItemType.MUSHROOM, 1);
            } catch (NotEnoughItemsException e) {
                System.out.println("Não tens cogumelos disponíveis no inventário.");
                return false;
            }
        } else {
            collected = true;
            registry.remove(this);
        }

        int newHealth = Math.min(MAX_HEALTH, target.getHealth() + HEAL_AMOUNT);
        int gained = newHealth - target.getHealth();
        target.setHealth(newHealth);
        System.out.println(target.getName() + " comeu um Cogumelo e recuperou " + gained
                + " de vida (vida atual: " + newHealth + ").");
        return true;
    }

    /**
     * Verifica se o cogumelo pode ser usado: a personagem deve existir, ter vida inferior
     * ao máximo e o cogumelo tem de estar disponível no mundo ou no inventário.
     *
     * @param target Personagem alvo.
     * @return {@code true} se puder ser consumido.
     */
    @Override
    public boolean canUse(Character target) {
        if (target == null || target.getHealth() >= MAX_HEALTH) {
            return false;
        }
        return !collected || playerInventory.has(ItemType.MUSHROOM, 1);
    }

    @Override
    public String getUseDescription() {
        return "Consome 1 Cogumelo e restaura " + HEAL_AMOUNT + " pontos de vida (máximo " + MAX_HEALTH + ").";
    }

    @Override
    public String toString() {
        return getName() + " [" + (collected ? "recolhido" : "no mundo") + "]";
    }
}
