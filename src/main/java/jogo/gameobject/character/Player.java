package jogo.gameobject.character;

import jogo.exceptions.GameExceptions.InventoryException;
import jogo.inventory.Inventory;
import jogo.inventory.ItemType;

/**
 * Representa o jogador principal no modelo de domínio (neutro em relação ao motor).
 * Gere dano de ataque (escalado pelas ferramentas craftadas), eficiência de mineração,
 * consumo de Sopa de Cogumelos para cura e contagem de inimigos derrotados.
 */
public class Player extends Character {

    public static final int DEFAULT_ATTACK_DAMAGE = 25;
    public static final int WOODEN_PICKAXE_DAMAGE = 35;
    public static final int STONE_PICKAXE_DAMAGE = 50;
    public static final int SOUP_HEAL_AMOUNT = 40;

    private final int attackDamage;
    private int enemiesDefeated = 0;
    private Inventory inventory;

    /**
     * Cria o jogador com 100 pontos de vida e dano de ataque predefinido ({@value #DEFAULT_ATTACK_DAMAGE}).
     */
    public Player() {
        this(DEFAULT_MAX_HEALTH, DEFAULT_ATTACK_DAMAGE);
    }

    /**
     * Cria o jogador com vida máxima e dano de ataque personalizados.
     *
     * @param maxHealth    vida máxima do jogador
     * @param attackDamage dano base causado pelo jogador sem ferramentas
     * @throws IllegalArgumentException se {@code maxHealth <= 0} ou {@code attackDamage <= 0}
     */
    public Player(int maxHealth, int attackDamage) {
        super("Player", maxHealth);
        if (attackDamage <= 0) {
            throw new IllegalArgumentException("O dano de ataque tem de ser positivo: " + attackDamage);
        }
        this.attackDamage = attackDamage;
    }

    /**
     * Associa o inventário do jogador em modo apenas-leitura para consultar ferramentas equipadas.
     *
     * @param inventory inventário do jogador
     */
    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    /**
     * Devolve o dano de ataque base do jogador (sem bónus de ferramentas).
     *
     * @return pontos de dano base
     */
    public int getAttackDamage() {
        return attackDamage;
    }

    /**
     * Devolve o nível da melhor picareta presente no inventário associado:
     * {@code 0} = Mão, {@code 1} = Picareta de Madeira, {@code 2} = Picareta de Pedra.
     *
     * @return nível da ferramenta (0, 1 ou 2)
     */
    public int getEquippedToolTier() {
        return getEquippedToolTier(this.inventory);
    }

    /**
     * Devolve o nível da melhor picareta presente no inventário indicado.
     *
     * @param inv inventário a consultar (pode ser {@code null})
     * @return {@code 0} (Mão), {@code 1} (Madeira) ou {@code 2} (Pedra)
     */
    public int getEquippedToolTier(Inventory inv) {
        if (inv == null) {
            return 0;
        }
        if (inv.count(ItemType.STONE_PICKAXE) > 0) {
            return 2;
        }
        if (inv.count(ItemType.WOODEN_PICKAXE) > 0) {
            return 1;
        }
        return 0;
    }

    /**
     * Devolve o nome legível da ferramenta ativa do jogador.
     *
     * @return nome da ferramenta ("Mão", "Picareta de Madeira" ou "Picareta de Pedra")
     */
    public String getEquippedToolName() {
        int tier = getEquippedToolTier();
        if (tier == 2) {
            return ItemType.STONE_PICKAXE.getDisplayName();
        }
        if (tier == 1) {
            return ItemType.WOODEN_PICKAXE.getDisplayName();
        }
        return "Mão";
    }

    /**
     * Calcula o dano efetivo de combate tendo em conta a melhor picareta no inventário.
     *
     * @return dano efetivo aplicado aos inimigos
     */
    public int getEffectiveAttackDamage() {
        return getEffectiveAttackDamage(this.inventory);
    }

    /**
     * Calcula o dano efetivo de combate com base no inventário fornecido.
     *
     * @param inv inventário a consultar
     * @return dano efetivo aplicado aos inimigos
     */
    public int getEffectiveAttackDamage(Inventory inv) {
        int tier = getEquippedToolTier(inv);
        if (tier == 2) {
            return Math.max(attackDamage, STONE_PICKAXE_DAMAGE);
        }
        if (tier == 1) {
            return Math.max(attackDamage, WOODEN_PICKAXE_DAMAGE);
        }
        return attackDamage;
    }

    /**
     * Calcula o multiplicador de velocidade de mineração conforme a melhor picareta no inventário.
     *
     * @return multiplicador ({@code 1.0f} à mão, {@code 1.9f} Madeira, {@code 3.0f} Pedra)
     */
    public float getMiningSpeedMultiplier() {
        return getMiningSpeedMultiplier(this.inventory);
    }

    /**
     * Calcula o multiplicador de velocidade de mineração com base no inventário indicado.
     *
     * @param inv inventário a consultar
     * @return multiplicador de velocidade de mineração
     */
    public float getMiningSpeedMultiplier(Inventory inv) {
        int tier = getEquippedToolTier(inv);
        if (tier == 2) {
            return 3.0f;
        }
        if (tier == 1) {
            return 1.9f;
        }
        return 1.0f;
    }

    /**
     * Devolve o número total de inimigos derrotados pelo jogador nesta sessão.
     *
     * @return contagem de inimigos derrotados
     */
    public int getEnemiesDefeated() {
        return enemiesDefeated;
    }

    /**
     * Regista mais um inimigo derrotado e notifica os observadores (ex.: HUD / Highscore).
     */
    public void recordEnemyDefeated() {
        this.enemiesDefeated++;
        notifyObservers();
    }

    /**
     * Consome 1x {@link ItemType#MUSHROOM_SOUP} do inventário para restaurar até {@value #SOUP_HEAL_AMOUNT} HP.
     * Não consome o item se o jogador já tiver a vida cheia ou estiver derrotado.
     *
     * @param inv inventário do jogador
     * @return pontos de vida efetivamente recuperados (0 se a vida já estava cheia ou se o jogador está morto)
     * @throws IllegalArgumentException se {@code inv} for nulo
     * @throws InventoryException       se não existir Sopa de Cogumelos no inventário
     */
    public int consumeMushroomSoup(Inventory inv) throws InventoryException {
        if (inv == null) {
            throw new IllegalArgumentException("O inventário não pode ser nulo.");
        }
        if (!isAlive() || getHealth() >= getMaxHealth()) {
            return 0;
        }
        inv.remove(ItemType.MUSHROOM_SOUP, 1);
        int before = getHealth();
        heal(SOUP_HEAL_AMOUNT);
        return getHealth() - before;
    }

    /**
     * Restaura a vida do jogador para o máximo (usado no respawn).
     */
    public void resetHealth() {
        setHealth(getMaxHealth());
    }
}
