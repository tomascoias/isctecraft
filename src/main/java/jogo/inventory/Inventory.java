package jogo.inventory;

import jogo.exceptions.GameExceptions.InventoryFullException;
import jogo.exceptions.GameExceptions.NotEnoughItemsException;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Inventário com um número fixo de slots; os itens iguais acumulam-se em pilhas. */
public class Inventory {

    private final int capacity;
    private final List<ItemStack> slots = new ArrayList<>();

    public Inventory(int capacity) {
        this.capacity = capacity;
    }

    /** Adiciona itens; lança exceção se não couberem (e nesse caso não altera nada). */
    public void add(ItemType type, int amount) throws InventoryFullException {
        if (amount > spaceFor(type)) {
            throw new InventoryFullException("Sem espaço!");
        }
        for (ItemStack stack : slots) {
            if (amount == 0) break;
            if (stack.getType() == type) {
                int toAdd = Math.min(stack.freeSpace(), amount);
                stack.add(toAdd);
                amount -= toAdd;
            }
        }
        while (amount > 0) {
            int toAdd = Math.min(ItemStack.MAX_STACK, amount);
            slots.add(new ItemStack(type, toAdd));
            amount -= toAdd;
        }
    }

    /** Remove itens; lança exceção se não houver quantidade suficiente. */
    public void remove(ItemType type, int amount) throws NotEnoughItemsException {
        if (count(type) < amount) {
            throw new NotEnoughItemsException("Faltam itens: precisas de " + amount + "x "
                    + type.getDisplayName() + " mas só tens " + count(type));
        }
        Iterator<ItemStack> it = slots.iterator();
        while (it.hasNext() && amount > 0) {
            ItemStack stack = it.next();
            if (stack.getType() == type) {
                int toRemove = Math.min(stack.getQuantity(), amount);
                stack.remove(toRemove);
                amount -= toRemove;
                if (stack.isEmpty()) {
                    it.remove();
                }
            }
        }
    }

    /** Tira itens do último slot para serem largados no chão (1 Unidade ou a Pilha Inteira). */
    public ItemStack dropLast(boolean wholeStack) {
        return dropSlot(slots.size() - 1, wholeStack);
    }

    /** Tira itens do slot escolhido (0..slots.size()-1) para serem largados no chão (1 unidade ou pilha inteira). */
    public ItemStack dropSlot(int slotIndex, boolean wholeStack) {
        if (slots.isEmpty()) {
            return null;
        }
        int idx = Math.max(0, Math.min(slotIndex, slots.size() - 1));
        ItemStack target = slots.get(idx);
        int amount = wholeStack ? target.getQuantity() : 1;
        target.remove(amount);
        if (target.isEmpty()) {
            slots.remove(idx);
        }
        return new ItemStack(target.getType(), amount);
    }

    /** Quantas unidades de um item tenho no total. */
    public int count(ItemType type) {
        int total = 0;
        for (ItemStack stack : slots) {
            if (stack.getType() == type) {
                total += stack.getQuantity();
            }
        }
        return total;
    }

    private int spaceFor(ItemType type) {
        int space = (capacity - slots.size()) * ItemStack.MAX_STACK;
        for (ItemStack stack : slots) {
            if (stack.getType() == type) {
                space += stack.freeSpace();
            }
        }
        return space;
    }

    /** Devolve uma cópia da lista, para ninguém de fora a poder estragar. */
    public List<ItemStack> getSlots() {
        return new ArrayList<>(slots);
    }

    public int getCapacity() { return capacity; }

    public void print() {
        System.out.println("Inventário (" + slots.size() + "/" + capacity + " slots):");
        for (ItemStack stack : slots) {
            System.out.println("  " + stack);
        }
    }
}

