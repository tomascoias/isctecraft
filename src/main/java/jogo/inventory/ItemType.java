package jogo.inventory;

/**
 * Enumeração dos tipos de itens suportados pelo inventário e sistema de crafting.
 *
 * @author João Milca
 * @see ItemStack
 * @see Inventory
 */
public enum ItemType {
    /** Bloco de terra recolhido do terreno. */
    DIRT("Terra"),
    /** Bloco de pedra recolhido do terreno ou de baús. */
    STONE("Pedra"),
    /** Madeira usada em crafting e fogueiras. */
    WOOD("Madeira"),
    /** Tábuas fabricadas a partir de madeira. */
    PLANKS("Tábuas"),
    /** Paus fabricados a partir de tábuas. */
    STICK("Paus"),
    /** Ferramenta de madeira fabricada na mesa de crafting. */
    WOODEN_PICKAXE("Picareta de Madeira"),
    /** Ferramenta de pedra fabricada na mesa de crafting. */
    STONE_PICKAXE("Picareta de Pedra"),
    /** Cogumelo recolhido no mundo que pode restaurar vida. */
    MUSHROOM("Cogumelo");

    private final String displayName;

    ItemType(String displayName) {
        this.displayName = displayName;
    }

    /**
     * Devolve o nome legível em português para apresentação ao jogador.
     *
     * @return Nome de apresentação do item.
     */
    public String getDisplayName() {
        return displayName;
    }
}
