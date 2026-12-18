package jogo.inventory;

/** Uma pilha de itens do mesmo tipo (um slot do inventário). */
public class ItemStack {

    public static final int MAX_STACK = 64;

    private final ItemType type;
    private int quantity;

    public ItemStack(ItemType type, int quantity) {
        this.type = type;
        this.quantity = quantity;
    }

    public ItemType getType() { return type; }
    public int getQuantity() { return quantity; }

    public int freeSpace() { return MAX_STACK - quantity; }
    public boolean isEmpty() { return quantity == 0; }

    public void add(int amount) { quantity += amount; }
    public void remove(int amount) { quantity -= amount; }

    @Override
    public String toString() {
        return type.getDisplayName() + " x" + quantity;
    }
}