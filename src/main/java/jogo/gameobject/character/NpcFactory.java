package jogo.gameobject.character;

import jogo.inventory.Inventory;

/**
 * Fábrica responsável pela criação centralizada de NPCs (padrão <b>Factory</b>).
 * Desacopla o código do motor ({@code Jogo.java}) das subclasses concretas de {@link NPC}.
 */
public final class NpcFactory {

    private NpcFactory() {
    }

    /**
     * Cria uma instância de {@link NPC} de acordo com o tipo solicitado.
     *
     * @param type            tipo de NPC a instanciar
     * @param player          referência para o jogador (usada por aliados que o acompanham)
     * @param playerInventory inventário do jogador (usado pelo mercador)
     * @return instância concreta do NPC pretendido
     * @throws IllegalArgumentException se {@code type} for nulo
     */
    public static NPC createNpc(NpcType type, Player player, Inventory playerInventory) {
        if (type == null) {
            throw new IllegalArgumentException("O tipo de NPC não pode ser nulo.");
        }
        switch (type) {
            case HEALER:
                return new HealerAlly(player);
            case MERCHANT:
                return new MerchantAlly(playerInventory);
            case ZOMBIE:
                return new ZombieEnemy();
            case SKELETON:
                return new SkeletonEnemy();
            default:
                throw new IllegalArgumentException("Tipo de NPC desconhecido: " + type);
        }
    }
}
