package jogo.inventory;

import java.util.Comparator;

/**
 * Comparador externo ({@link Comparator}) para ordenar pilhas de itens por
 * quantidade decrescente e, em caso de empate, por ordem alfabética do nome.
 *
 * @author João Milca
 * @see ItemStack
 * @see Inventory#getSortedSlots(Comparator)
 */
public class ItemStackQuantityComparator implements Comparator<ItemStack> {

    /**
     * Compara duas pilhas dando prioridade à que tiver maior quantidade.
     *
     * @param first Primeira pilha.
     * @param second Segunda pilha.
     * @return Negativo se {@code first} vier antes de {@code second}, zero se equivalentes, positivo caso contrário.
     * @throws NullPointerException Se alguma das pilhas for nula.
     */
    @Override
    public int compare(ItemStack first, ItemStack second) {
        if (first == null || second == null) {
            throw new NullPointerException("Os elementos a comparar não podem ser nulos.");
        }
        int qtyCmp = Integer.compare(second.getQuantity(), first.getQuantity());
        if (qtyCmp != 0) {
            return qtyCmp;
        }
        return first.getType().getDisplayName().compareToIgnoreCase(second.getType().getDisplayName());
    }
}
