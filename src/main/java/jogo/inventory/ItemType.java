package jogo.inventory;

public enum ItemType {
    DIRT("Terra"),
    STONE("Pedra"),
    WOOD("Madeira");

    private final String displayName;

    ItemType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName(){
        return displayName;
    }
}
