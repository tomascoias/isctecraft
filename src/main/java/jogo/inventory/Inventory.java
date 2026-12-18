package jogo.inventory;

import jogo.exceptions.GameExceptions.InvalidSlotException;
import jogo.exceptions.GameExceptions.InventoryFullException;
import jogo.exceptions.GameExceptions.NotEnoughItemsException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Inventário com capacidade fixa de slots; itens do mesmo tipo acumulam-se
 * automaticamente em pilhas ({@link ItemStack}) até {@link ItemStack#MAX_STACK}.
 * As operações de adição e remoção são atómicas: em caso de erro, o estado permanece intacto.
 * <p>
 * Implementa {@link Subject} (Padrão Observer) usando um {@link LinkedHashSet} para
 * notificar componentes externos (ex.: HUD) sem duplicações quando o conteúdo muda.
 *
 * @author João Milca
 * @see ItemStack
 * @see Observer
 * @see Subject
 */
public class Inventory implements Subject<Inventory> {

    private final int capacity;
    private final List<ItemStack> slots = new ArrayList<>();
    private final Set<Observer<Inventory>> observers = new LinkedHashSet<>();

    /**
     * Cria um inventário com a capacidade indicada.
     *
     * @param capacity Número máximo de slots (deve ser positivo).
     * @throws IllegalArgumentException Se a capacidade for menor ou igual a zero.
     */
    public Inventory(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("A capacidade do inventário deve ser positiva: " + capacity);
        }
        this.capacity = capacity;
    }

    /**
     * Adiciona itens ao inventário, preenchendo primeiro pilhas existentes do mesmo tipo.
     * Se não houver espaço para a totalidade, lança exceção sem alterar o inventário.
     *
     * @param type Tipo de item a adicionar (não pode ser nulo).
     * @param amount Quantidade a adicionar (deve ser positiva).
     * @throws NullPointerException Se o tipo for nulo.
     * @throws IllegalArgumentException Se a quantidade não for positiva.
     * @throws InventoryFullException Se não existir espaço suficiente no inventário.
     */
    public void add(ItemType type, int amount) throws InventoryFullException {
        validateTypeAndAmount(type, amount);
        long availableSpace = getAvailableSpaceFor(type);
        if (amount > availableSpace) {
            throw new InventoryFullException("Sem espaço no inventário para " + amount + "x "
                    + type.getDisplayName() + " (espaço livre: " + availableSpace + ").");
        }
        int remaining = amount;
        for (ItemStack stack : slots) {
            if (remaining == 0) break;
            if (stack.getType() == type && !stack.isFull()) {
                int toAdd = Math.min(stack.freeSpace(), remaining);
                stack.add(toAdd);
                remaining -= toAdd;
            }
        }
        while (remaining > 0) {
            int toAdd = Math.min(ItemStack.MAX_STACK, remaining);
            slots.add(new ItemStack(type, toAdd));
            remaining -= toAdd;
        }
        notifyObservers(this);
    }

    /**
     * Remove a quantidade indicada de itens do inventário.
     * Se não houver unidades suficientes, lança exceção sem alterar o inventário.
     *
     * @param type Tipo de item a remover (não pode ser nulo).
     * @param amount Quantidade a remover (deve ser positiva).
     * @throws NullPointerException Se o tipo for nulo.
     * @throws IllegalArgumentException Se a quantidade não for positiva.
     * @throws NotEnoughItemsException Se o inventário não contiver a quantidade pedida.
     */
    public void remove(ItemType type, int amount) throws NotEnoughItemsException {
        validateTypeAndAmount(type, amount);
        int available = count(type);
        if (available < amount) {
            throw new NotEnoughItemsException("Faltam itens: precisas de " + amount + "x "
                    + type.getDisplayName() + " mas só tens " + available + ".");
        }
        int remaining = amount;
        Iterator<ItemStack> it = slots.iterator();
        while (it.hasNext() && remaining > 0) {
            ItemStack stack = it.next();
            if (stack.getType() == type) {
                int toRemove = Math.min(stack.getQuantity(), remaining);
                stack.remove(toRemove);
                remaining -= toRemove;
                if (stack.isEmpty()) {
                    it.remove();
                }
            }
        }
        notifyObservers(this);
    }

    /**
     * Conta o número total de unidades de um determinado tipo no inventário.
     *
     * @param type Tipo de item a contabilizar.
     * @return Quantidade total existente (0 se o tipo for nulo ou não existir).
     */
    public int count(ItemType type) {
        if (type == null) {
            return 0;
        }
        int total = 0;
        for (ItemStack stack : slots) {
            if (stack.getType() == type) {
                total += stack.getQuantity();
            }
        }
        return total;
    }

    /**
     * Verifica se o inventário contém pelo menos uma certa quantidade de um item.
     *
     * @param type Tipo de item.
     * @param amount Quantidade mínima pretendida.
     * @return {@code true} se existir quantidade suficiente.
     */
    public boolean has(ItemType type, int amount) {
        return type != null && amount > 0 && count(type) >= amount;
    }

    /**
     * Calcula quantas unidades adicionais de um tipo de item ainda cabem no inventário.
     *
     * @param type Tipo de item a verificar (não pode ser nulo).
     * @return Número máximo de unidades adicionais que cabem atualmente.
     * @throws NullPointerException Se o tipo for nulo.
     */
    public long getAvailableSpaceFor(ItemType type) {
        if (type == null) {
            throw new NullPointerException("O tipo de item não pode ser nulo.");
        }
        long space = (long) (capacity - slots.size()) * ItemStack.MAX_STACK;
        for (ItemStack stack : slots) {
            if (stack.getType() == type) {
                space += stack.freeSpace();
            }
        }
        return space;
    }

    /**
     * Devolve uma cópia defensiva da pilha num índice específico.
     *
     * @param index Índice do slot (entre 0 e {@link #getUsedSlots()} - 1).
     * @return Cópia do {@link ItemStack} na posição indicada.
     * @throws InvalidSlotException Se o índice estiver fora dos limites ocupados.
     */
    public ItemStack getSlot(int index) throws InvalidSlotException {
        if (index < 0 || index >= slots.size()) {
            throw new InvalidSlotException("Índice de slot inválido: " + index
                    + " (slots ocupados: " + slots.size() + ").");
        }
        ItemStack s = slots.get(index);
        return new ItemStack(s.getType(), s.getQuantity());
    }

    /**
     * Devolve uma cópia defensiva da lista de slots ocupados.
     * Modificações externas não afetam o estado interno do inventário.
     *
     * @return Lista com cópias de cada {@link ItemStack}.
     */
    public List<ItemStack> getSlots() {
        List<ItemStack> copy = new ArrayList<>(slots.size());
        for (ItemStack stack : slots) {
            copy.add(new ItemStack(stack.getType(), stack.getQuantity()));
        }
        return copy;
    }

    /**
     * Devolve uma cópia dos slots ordenados pela ordem natural ({@link Comparable}) de {@link ItemStack}.
     *
     * @return Lista ordenada de pilhas.
     */
    public List<ItemStack> getSortedSlots() {
        List<ItemStack> sorted = getSlots();
        Collections.sort(sorted);
        return sorted;
    }

    /**
     * Devolve uma cópia dos slots ordenados por um critério externo ({@link Comparator}).
     *
     * @param comparator Comparador a utilizar (não pode ser nulo).
     * @return Lista ordenada de pilhas segundo o comparador fornecido.
     * @throws NullPointerException Se o comparador for nulo.
     * @see ItemStackQuantityComparator
     */
    public List<ItemStack> getSortedSlots(Comparator<ItemStack> comparator) {
        if (comparator == null) {
            throw new NullPointerException("O comparador não pode ser nulo.");
        }
        List<ItemStack> sorted = getSlots();
        sorted.sort(comparator);
        return sorted;
    }

    /**
     * Agrega as quantidades totais por tipo de item num {@link EnumMap} (útil para Save/Load ou HUD).
     *
     * @return Novo mapa associando cada {@link ItemType} presente à sua quantidade total.
     */
    public Map<ItemType, Integer> toMap() {
        Map<ItemType, Integer> totals = new EnumMap<>(ItemType.class);
        for (ItemStack stack : slots) {
            totals.merge(stack.getType(), stack.getQuantity(), Integer::sum);
        }
        return totals;
    }

    /**
     * Remove todos os itens do inventário (útil para Load ou reinício de jogo),
     * notificando os observadores caso existissem itens.
     */
    public void clear() {
        if (!slots.isEmpty()) {
            slots.clear();
            notifyObservers(this);
        }
    }

    /**
     * Devolve a capacidade máxima de slots do inventário.
     *
     * @return Número máximo de slots.
     */
    public int getCapacity() {
        return capacity;
    }

    /**
     * Devolve o número de slots atualmente ocupados.
     *
     * @return Slots ocupados.
     */
    public int getUsedSlots() {
        return slots.size();
    }

    /**
     * Devolve o número de slots completamente vazios.
     *
     * @return Slots livres.
     */
    public int getFreeSlots() {
        return capacity - slots.size();
    }

    /**
     * Indica se o inventário não contém qualquer item.
     *
     * @return {@code true} se estiver vazio.
     */
    public boolean isEmpty() {
        return slots.isEmpty();
    }

    /**
     * Indica se todos os slots do inventário estão ocupados e cheios.
     *
     * @return {@code true} se não couber mais nenhum item em nenhum slot.
     */
    public boolean isFull() {
        if (slots.size() < capacity) {
            return false;
        }
        for (ItemStack stack : slots) {
            if (!stack.isFull()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void addObserver(Observer<Inventory> observer) {
        if (observer == null) {
            throw new NullPointerException("O observador não pode ser nulo.");
        }
        observers.add(observer);
    }

    @Override
    public void removeObserver(Observer<Inventory> observer) {
        observers.remove(observer);
    }

    @Override
    public void notifyObservers(Inventory value) {
        for (Observer<Inventory> observer : new ArrayList<>(observers)) {
            observer.update(value);
        }
    }

    /**
     * Formata um resumo legível do inventário para consola ou HUD.
     *
     * @return Texto com os slots ocupados e respetivos itens.
     */
    public String formatSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append("Inventário (").append(slots.size()).append("/").append(capacity).append(" slots):");
        if (slots.isEmpty()) {
            sb.append(" (vazio)");
            return sb.toString();
        }
        for (ItemStack stack : slots) {
            sb.append("\n  ").append(stack);
        }
        return sb.toString();
    }

    /**
     * Imprime o estado atual do inventário na consola.
     */
    public void print() {
        System.out.println(formatSummary());
    }

    private static void validateTypeAndAmount(ItemType type, int amount) {
        if (type == null) {
            throw new NullPointerException("O tipo de item não pode ser nulo.");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("A quantidade deve ser positiva: " + amount);
        }
    }
}
