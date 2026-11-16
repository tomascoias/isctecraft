package jogo.inventory;

import jogo.exceptions.GameExceptions.InventoryFullException;
import jogo.exceptions.GameExceptions.NotEnoughItemsException;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Inventário com um número fixo de slots; os itens iguais acumulam-se em pilhas. */
public class Inventory {

    private final int capacity;                          // nº máximo de slots
    private final List<ItemStack> slots = new ArrayList<>();

    public Inventory(int capacity) {
        this.capacity = capacity;
    }

    /** Adiciona itens; lança exceção se não couberem (e nesse caso não altera nada). */
    public void add(String itemName, int amount) throws InventoryFullException {
        if (amount > spaceFor(itemName)) {
            throw new InventoryFullException("Sem espaço para " + amount + "x " + itemName);
        }
        // 1.º encher as pilhas que já existem
        for (ItemStack stack : slots) {
            if (amount == 0) break;
            if (stack.getItemName().equals(itemName)) {
                int toAdd = Math.min(stack.freeSpace(), amount);
                stack.add(toAdd);
                amount -= toAdd;
            }
        }
        // 2.º criar pilhas novas com o que sobrou
        while (amount > 0) {
            int toAdd = Math.min(ItemStack.MAX_STACK, amount);
            slots.add(new ItemStack(itemName, toAdd));
            amount -= toAdd;
        }
    }

    /** Remove itens; lança exceção se não houver quantidade suficiente. */
    public void remove(String itemName, int amount) throws NotEnoughItemsException {
        if (count(itemName) < amount) {
            throw new NotEnoughItemsException("Faltam itens: precisas de " + amount + "x " + itemName
                    + " mas só tens " + count(itemName));
        }
        Iterator<ItemStack> it = slots.iterator();
        while (it.hasNext() && amount > 0) {
            ItemStack stack = it.next();
            if (stack.getItemName().equals(itemName)) {
                int toRemove = Math.min(stack.getQuantity(), amount);
                stack.remove(toRemove);
                amount -= toRemove;
                if (stack.isEmpty()) {
                    it.remove();   // apaga o slot vazio
                }
            }
        }
    }

    /** Quantas unidades de um item tenho no total. */
    public int count(String itemName) {
        int total = 0;
        for (ItemStack stack : slots) {
            if (stack.getItemName().equals(itemName)) {
                total += stack.getQuantity();
            }
        }
        return total;
    }

    /** Quantas unidades deste item ainda cabem (pilhas parciais + slots livres). */
    private int spaceFor(String itemName) {
        int space = (capacity - slots.size()) * ItemStack.MAX_STACK;
        for (ItemStack stack : slots) {
            if (stack.getItemName().equals(itemName)) {
                space += stack.freeSpace();
            }
        }
        return space;
    }

    /** Devolve uma cópia da lista, para ninguém de fora a poder estragar. */
    public List<ItemStack> getSlots() {
        return new ArrayList<>(slots);
    }

    public void print() {
        System.out.println("Inventário (" + slots.size() + "/" + capacity + " slots):");
        for (ItemStack stack : slots) {
            System.out.println("  " + stack);
        }
    }

}