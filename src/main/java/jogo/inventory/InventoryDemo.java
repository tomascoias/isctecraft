package jogo.inventory;

import jogo.engine.GameRegistry;
import jogo.exceptions.GameExceptions.InvalidSlotException;
import jogo.exceptions.GameExceptions.InventoryException;
import jogo.gameobject.Interactable;
import jogo.gameobject.Usable;
import jogo.gameobject.character.Player;
import jogo.gameobject.item.Campfire;
import jogo.gameobject.item.Chest;
import jogo.gameobject.item.Mushroom;
import jogo.gameobject.item.SignPost;
import jogo.gameobject.item.Torch;
import jogo.gameobject.item.WorldObjectFactory;

import java.util.List;

/**
 * Programa de demonstração rápida da parte da Pessoa 2:
 * inventário, comparadores (Comparable e Comparator), padrão Observer,
 * exceções, padrão Factory, objetos do mundo e polimorfismo (Interactable e Usable).
 *
 * @author João Milca
 */
public class InventoryDemo {

    /**
     * Ponto de entrada da demonstração em consola.
     *
     * @param args Argumentos de linha de comandos (não utilizados).
     */
    public static void main(String[] args) {
        testInventoryComparatorsAndObserver();
        testObjectsFactoryAndPolymorphism();
    }

    private static void testInventoryComparatorsAndObserver() {
        System.out.println("=== 1. Teste de Inventário, Comparadores, Observer e Exceções ===");
        Inventory inv = new Inventory(6);
        Observer<Inventory> logger = updated ->
                System.out.println("[Observer] Inventário atualizado (" + updated.getUsedSlots() + " slots usados)");

        // Registar o mesmo observador duas vezes: LinkedHashSet garante apenas 1 notificação!
        inv.addObserver(logger);
        inv.addObserver(logger);

        try {
            inv.add(ItemType.DIRT, 10);
            inv.add(ItemType.WOOD, 70); // ocupa 2 slots (64 + 6)
            inv.remove(ItemType.DIRT, 3);
            inv.print();
            System.out.println("Ordem natural (Comparable): " + inv.getSortedSlots());
            System.out.println("Por quantidade (Comparator): " + inv.getSortedSlots(new ItemStackQuantityComparator()));
            System.out.println("Slot 0: " + inv.getSlot(0));
            inv.remove(ItemType.STONE, 1); // tem de lançar NotEnoughItemsException
        } catch (InventoryException e) {
            System.out.println("Exceção capturada corretamente: " + e.getMessage());
        }

        try {
            inv.getSlot(99); // tem de lançar InvalidSlotException
        } catch (InvalidSlotException e) {
            System.out.println("Slot inválido capturado: " + e.getMessage());
        }
    }

    private static void testObjectsFactoryAndPolymorphism() {
        System.out.println("\n=== 2. Teste de Objetos (Factory, Interactable e Usable) ===");
        Inventory inv = new Inventory(6);
        GameRegistry registry = new GameRegistry();
        Player player = new Player();
        player.setHealth(50);

        Chest chest = WorldObjectFactory.createChest(inv);
        Mushroom mushroom = WorldObjectFactory.createMushroom(inv, registry);
        Campfire campfire = WorldObjectFactory.createCampfire(inv);
        Torch torch = WorldObjectFactory.createTorch(2);
        SignPost sign = WorldObjectFactory.createSignPost("Bem-vindo ao IscteCraft! Usa E para interagir.");

        registry.add(chest);
        registry.add(mushroom);
        registry.add(campfire);
        registry.add(torch);
        registry.add(sign);

        // Polimorfismo com Interactable
        List<Interactable> interactables = List.of(chest, chest, mushroom, campfire, torch, sign);
        for (Interactable obj : interactables) {
            obj.onInteract();
        }

        // Dar madeira e acender a fogueira
        try {
            inv.add(ItemType.WOOD, 1);
        } catch (InventoryException e) {
            System.out.println(e.getMessage());
        }
        campfire.onInteract();

        // Polimorfismo com Usable (o cogumelo agora consome do inventário; 2.ª vez devolve false!)
        List<Usable> usables = List.of(mushroom, mushroom, campfire, torch);
        for (Usable usable : usables) {
            System.out.println("Descrição: " + usable.getUseDescription());
            boolean used = usable.use(player);
            System.out.println("  -> Usado com sucesso? " + used);
        }
        System.out.println("Vida final do jogador: " + player.getHealth());
    }
}
