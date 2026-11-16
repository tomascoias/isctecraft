package jogo.inventory;

/** Uma pilha de itens do mesmo tipo (um slot do inventário). */
public class ItemStack {

    public static final int MAX_STACK = 64;

    private final String itemName;
    private int quantity;

    public ItemStack(String itemName, int quantity) {
        this.itemName = itemName;
        this.quantity = quantity;
    }

    public String getItemName() { return itemName; }
    public int getQuantity() { return quantity; }

    public int freeSpace() { return MAX_STACK - quantity; }
    public boolean isEmpty() { return quantity == 0; }

    public void add(int amount) { quantity += amount; }
    public void remove(int amount) { quantity -= amount; }

    @Override
    public String toString() {
        return itemName + " x" + quantity;
    }
}