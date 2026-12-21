package jogo.inventory;

public enum ItemType {
    DIRT("Terra"),
    STONE("Pedra"),
    WOOD("Madeira"),
    SAND("Areia"),
    PLANKS("Tábuas"),
    STICK("Paus"),
    WOODEN_PICKAXE("Picareta de Madeira"),
    STONE_PICKAXE("Picareta de Pedra"),
    MUSHROOM("Cogumelo"),
    CACTUS("Cacto"),
    MUSHROOM_SOUP("Sopa de Cogumelos");


    private final String displayName;

    ItemType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName(){
        return displayName;
    }
}
