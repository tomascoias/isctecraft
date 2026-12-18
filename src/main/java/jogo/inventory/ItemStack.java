package jogo.inventory;

import java.util.Objects;

/**
 * Representa uma pilha (slot) de itens do mesmo tipo no inventário,
 * limitada a {@link #MAX_STACK} unidades.
 * Implementa {@link Comparable} para definir a ordem natural (alfabética por nome,
 * com desempate decrescente por quantidade).
 *
 * @author João Milca
 * @see ItemType
 * @see ItemStackQuantityComparator
 */
public class ItemStack implements Comparable<ItemStack> {

    /** Quantidade máxima permitida numa única pilha. */
    public static final int MAX_STACK = 64;

    private final ItemType type;
    private int quantity;

    /**
     * Cria uma nova pilha de itens validada.
     *
     * @param type Tipo de item (não pode ser nulo).
     * @param quantity Quantidade inicial (entre 1 e {@link #MAX_STACK}).
     * @throws NullPointerException Se o tipo de item for nulo.
     * @throws IllegalArgumentException Se a quantidade estiver fora do intervalo [1, {@link #MAX_STACK}].
     */
    public ItemStack(ItemType type, int quantity) {
        if (type == null) {
            throw new NullPointerException("O tipo de item não pode ser nulo.");
        }
        if (quantity <= 0 || quantity > MAX_STACK) {
            throw new IllegalArgumentException("A quantidade deve estar entre 1 e " + MAX_STACK + ": " + quantity);
        }
        this.type = type;
        this.quantity = quantity;
    }

    /**
     * Devolve o tipo de item armazenado nesta pilha.
     *
     * @return Tipo de item.
     */
    public ItemType getType() {
        return type;
    }

    /**
     * Devolve a quantidade atual de unidades nesta pilha.
     *
     * @return Quantidade atual.
     */
    public int getQuantity() {
        return quantity;
    }

    /**
     * Devolve quantas unidades ainda cabem nesta pilha até atingir {@link #MAX_STACK}.
     *
     * @return Espaço livre na pilha.
     */
    public int freeSpace() {
        return MAX_STACK - quantity;
    }

    /**
     * Indica se a pilha está vazia.
     *
     * @return {@code true} se a quantidade for zero.
     */
    public boolean isEmpty() {
        return quantity == 0;
    }

    /**
     * Indica se a pilha atingiu a capacidade máxima.
     *
     * @return {@code true} se não existir espaço livre.
     */
    public boolean isFull() {
        return quantity == MAX_STACK;
    }

    /**
     * Adiciona unidades à pilha.
     *
     * @param amount Quantidade a adicionar (deve ser positiva e caber no espaço livre).
     * @throws IllegalArgumentException Se a quantidade não for positiva.
     * @throws IllegalStateException Se a adição ultrapassar {@link #MAX_STACK}.
     */
    public void add(int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("A quantidade a adicionar deve ser positiva: " + amount);
        }
        if (quantity + amount > MAX_STACK) {
            throw new IllegalStateException("A pilha de " + type.getDisplayName()
                    + " não suporta mais de " + MAX_STACK + " unidades.");
        }
        quantity += amount;
    }

    /**
     * Remove unidades da pilha.
     *
     * @param amount Quantidade a remover (deve ser positiva e não superior à quantidade atual).
     * @throws IllegalArgumentException Se a quantidade não for positiva.
     * @throws IllegalStateException Se a quantidade a remover exceder a existente na pilha.
     */
    public void remove(int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("A quantidade a remover deve ser positiva: " + amount);
        }
        if (amount > quantity) {
            throw new IllegalStateException("Não existem unidades suficientes na pilha de "
                    + type.getDisplayName() + ".");
        }
        quantity -= amount;
    }

    /**
     * Compara esta pilha com outra pela ordem natural:
     * alfabética crescente pelo nome do item e, em caso de empate, decrescente pela quantidade.
     *
     * @param other Outra pilha a comparar (não pode ser nula).
     * @return Negativo, zero ou positivo conforme a ordem natural.
     * @throws NullPointerException Se {@code other} for nulo.
     */
    @Override
    public int compareTo(ItemStack other) {
        if (other == null) {
            throw new NullPointerException("Não é possível comparar com um ItemStack nulo.");
        }
        int nameCmp = this.type.getDisplayName().compareToIgnoreCase(other.type.getDisplayName());
        if (nameCmp != 0) {
            return nameCmp;
        }
        return Integer.compare(other.quantity, this.quantity);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ItemStack other)) return false;
        return quantity == other.quantity && type == other.type;
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, quantity);
    }

    @Override
    public String toString() {
        return type.getDisplayName() + " x" + quantity;
    }
}
