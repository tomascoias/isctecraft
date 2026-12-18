package jogo.gameobject.character;

import jogo.engine.HudNotifier;
import jogo.exceptions.GameExceptions.InventoryException;
import jogo.inventory.Inventory;
import jogo.inventory.ItemType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Demonstração autónoma (sem abrir o motor 3D) do sistema de NPCs:
 * Factory, Template Method, Strategy dinâmica, Queue (NpcSpawner), Observer,
 * Comparable/Comparator, ferramentas do jogador e exceções verificadas.
 */
public class NpcDemo {

    public static void main(String[] args) throws InventoryException {
        Inventory inventory = new Inventory(6);
        inventory.add(ItemType.WOOD, 2);
        inventory.add(ItemType.WOODEN_PICKAXE, 1);

        Player player = new Player();
        player.setInventory(inventory);
        player.setPosition(0f, 8f, 0f);
        player.addObserver(new Observer<Character>() {
            @Override
            public void onUpdate(Character subject) {
                System.out.println("[Observer Vida] " + subject);
            }
        });

        HudNotifier consoleHud = new HudNotifier() {
            @Override
            public void showMessage(String message) {
                System.out.println("[HUD] " + message);
            }
        };

        NPC healer = NpcFactory.createNpc(NpcType.HEALER, player, inventory);
        healer.setPosition(6f, 8f, 0f);

        NPC merchant = NpcFactory.createNpc(NpcType.MERCHANT, player, inventory);
        merchant.setPosition(3f, 8f, 0f);

        NPC zombie = NpcFactory.createNpc(NpcType.ZOMBIE, player, inventory);
        zombie.setPosition(8f, 8f, 0f);

        NPC skeleton = NpcFactory.createNpc(NpcType.SKELETON, player, inventory);
        skeleton.setPosition(10f, 8f, 0f);

        List<NPC> npcs = new ArrayList<>();
        npcs.add(healer);
        npcs.add(merchant);
        npcs.add(zombie);
        npcs.add(skeleton);

        for (NPC npc : npcs) {
            npc.setHudNotifier(consoleHud);
        }

        System.out.println("Ferramenta ativa: " + player.getEquippedToolName()
                + " | Dano: " + player.getEffectiveAttackDamage()
                + " | Velocidade mineração: " + player.getMiningSpeedMultiplier() + "x");

        System.out.println("=== Simulação Polimórfica de NPCs (5 ciclos de 1s) ===");
        for (int step = 1; step <= 5; step++) {
            System.out.println("\n--- Ciclo " + step + " ---");
            for (NPC npc : npcs) {
                npc.updateAI(player, 1.0f);
                System.out.println("  " + npc);
            }
        }

        System.out.println("\n=== Troca Dinâmica de Estratégia (Esqueleto ferido foge) ===");
        skeleton.takeDamage(25);
        skeleton.updateAI(player, 1.0f);
        System.out.println("  " + skeleton);

        System.out.println("\n=== Ordenação por distância ao jogador (Comparator) ===");
        Collections.sort(npcs, new NpcDistanceComparator(player));
        for (NPC npc : npcs) {
            System.out.printf("  %s -> %.2f blocos%n", npc.getName(), npc.distanceXZ(player));
        }

        System.out.println("\n=== Ordenação natural por vida decrescente (Comparable) ===");
        Collections.sort(npcs);
        for (NPC npc : npcs) {
            System.out.println("  " + npc);
        }

        System.out.println("\n=== Fila de Respawn (NpcSpawner com Queue) ===");
        NpcSpawner spawner = new NpcSpawner(5.0f);
        spawner.enqueue(NpcType.ZOMBIE);
        System.out.println("Pendentes: " + spawner.getPendingCount());
        System.out.println("Após 5s -> " + spawner.pollNextSpawn(5.0f));
    }
}
