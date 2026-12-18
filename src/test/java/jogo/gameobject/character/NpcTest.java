package jogo.gameobject.character;

import jogo.engine.HudNotifier;
import jogo.exceptions.GameExceptions.InventoryException;
import jogo.inventory.Inventory;
import jogo.inventory.ItemType;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes unitários JUnit 5 para a Pessoa 3:
 * encapsulamento, vida/dano, Observer (sem duplicados), Template Method, Factory, Strategy dinâmica,
 * Queue ({@link NpcSpawner}), Comparable/Comparator, ferramentas do jogador, exceções verificadas
 * ({@link NpcTradeException}), consumo de sopa, hit flash e orientação dos NPCs.
 */
class NpcTest {

    /** Observador simples usado nos testes para contar notificações recebidas. */
    private static class CountingObserver implements Observer<Character> {
        int count = 0;

        @Override
        public void onUpdate(Character subject) {
            count++;
        }
    }

    @Test
    void playerHealthDamageHealAndValidationWorkCorrectly() {
        Player player = new Player();
        assertEquals(100, player.getHealth());
        assertTrue(player.isAlive());

        player.takeDamage(35);
        assertEquals(65, player.getHealth());

        player.heal(50);
        assertEquals(100, player.getHealth());

        player.takeDamage(500);
        assertEquals(0, player.getHealth());
        assertFalse(player.isAlive());

        player.heal(20);
        assertEquals(0, player.getHealth());

        player.resetHealth();
        assertEquals(100, player.getHealth());
        assertTrue(player.isAlive());

        assertThrows(IllegalArgumentException.class, () -> player.takeDamage(0));
        assertThrows(IllegalArgumentException.class, () -> player.heal(-5));
        assertThrows(IllegalArgumentException.class, () -> new Player(0, 10));
        assertThrows(IllegalArgumentException.class, () -> new ZombieEnemy("   "));
    }

    @Test
    void observerNotifiesOnHealthChangeAndIgnoresDuplicateRegistrations() {
        Player player = new Player();
        CountingObserver counter = new CountingObserver();

        // Registar o mesmo observador duas vezes só notifica uma vez (HashSet)
        player.addObserver(counter);
        player.addObserver(counter);

        player.takeDamage(20);
        assertEquals(1, counter.count);

        player.heal(50);
        assertEquals(2, counter.count);
        player.heal(10);
        assertEquals(2, counter.count);

        player.removeObserver(counter);
        player.takeDamage(10);
        assertEquals(2, counter.count);
    }

    @Test
    void npcFactoryCreatesAllFourNpcTypesAndRejectsNull() {
        Player player = new Player();
        Inventory inv = new Inventory(6);

        assertInstanceOf(HealerAlly.class, NpcFactory.createNpc(NpcType.HEALER, player, inv));
        assertInstanceOf(MerchantAlly.class, NpcFactory.createNpc(NpcType.MERCHANT, player, inv));
        assertInstanceOf(ZombieEnemy.class, NpcFactory.createNpc(NpcType.ZOMBIE, player, inv));
        assertInstanceOf(SkeletonEnemy.class, NpcFactory.createNpc(NpcType.SKELETON, player, inv));
        assertThrows(IllegalArgumentException.class, () -> NpcFactory.createNpc(null, player, inv));
    }

    @Test
    void healerAllyFollowsPlayerAndHealsOnInteract() {
        Player player = new Player();
        player.setPosition(0f, 8f, 0f);
        player.takeDamage(40);

        HealerAlly healer = new HealerAlly(player);
        healer.setPosition(6f, 8f, 0f);

        assertFalse(healer.isHostile());
        healer.updateAI(player, 1.0f);
        assertEquals(AIState.FOLLOW, healer.getState());
        assertTrue(healer.getPosition().x < 6f, "O curandeiro devia aproximar-se do jogador");

        healer.onInteract();
        assertEquals(85, player.getHealth());
    }

    @Test
    void merchantAllyPatrolsStopsForPlayerAndTradesSuccessfully() throws InventoryException {
        Player player = new Player();
        player.setPosition(20f, 8f, 0f);

        Inventory inv = new Inventory(6);
        inv.add(ItemType.WOOD, 2);

        MerchantAlly merchant = new MerchantAlly(inv);
        merchant.setPosition(0f, 8f, 0f);

        merchant.updateAI(player, 1.0f);
        assertEquals(AIState.PATROL, merchant.getState());

        player.setPosition(1f, 8f, 0f);
        merchant.updateAI(player, 0.5f);
        assertEquals(AIState.IDLE, merchant.getState());

        merchant.onInteract();
        assertEquals(0, inv.count(ItemType.WOOD));
        assertEquals(1, inv.count(ItemType.MUSHROOM_SOUP));
    }

    @Test
    void merchantTradeThrowsCheckedExceptionAndRollsBackWhenInventoryFull() throws InventoryException {
        Inventory emptyInv = new Inventory(6);
        MerchantAlly merchantWithoutWood = new MerchantAlly(emptyInv);
        assertThrows(NpcTradeException.class, () -> merchantWithoutWood.trade());

        Inventory fullInv = new Inventory(1);
        fullInv.add(ItemType.WOOD, 10);
        MerchantAlly merchantFull = new MerchantAlly(fullInv);

        assertThrows(NpcTradeException.class, () -> merchantFull.trade());
        assertEquals(10, fullInv.count(ItemType.WOOD), "O rollback devia restaurar a madeira");
        assertEquals(0, fullInv.count(ItemType.MUSHROOM_SOUP));
    }

    @Test
    void zombieEnemyTransitionsPatrolChaseAttackAndBlocksDeadPlayerAttack() {
        Player player = new Player();
        player.setPosition(25f, 8f, 0f);

        ZombieEnemy zombie = new ZombieEnemy();
        zombie.setPosition(0f, 8f, 0f);

        assertTrue(zombie.isHostile());
        zombie.updateAI(player, 1.0f);
        assertEquals(AIState.PATROL, zombie.getState());

        player.setPosition(7f, 8f, 0f);
        zombie.updateAI(player, 1.0f);
        assertEquals(AIState.CHASE, zombie.getState());
        assertTrue(zombie.getPosition().x > 0f);

        player.setPosition(zombie.getPosition().x + 1.0f, 8f, 0f);
        zombie.updateAI(player, 0.1f);
        assertEquals(AIState.ATTACK, zombie.getState());
        assertEquals(90, player.getHealth());

        player.takeDamage(90);
        assertFalse(player.isAlive());
        int hpBefore = zombie.getHealth();
        zombie.onInteract();
        assertEquals(hpBefore, zombie.getHealth());

        player.resetHealth();
        zombie.onInteract();
        zombie.onInteract();
        assertTrue(zombie.isAlive());
        zombie.onInteract();
        assertFalse(zombie.isAlive());
        assertEquals(AIState.DEAD, zombie.getState());
        assertEquals(1, player.getEnemiesDefeated());
    }

    @Test
    void skeletonEnemyAttacksAtRangeAndKeepsDistance() {
        Player player = new Player();
        player.setPosition(5f, 8f, 0f);

        SkeletonEnemy skeleton = new SkeletonEnemy();
        skeleton.setPosition(0f, 8f, 0f);

        assertInstanceOf(RangedKiteStrategy.class, skeleton.getAiStrategy());
        skeleton.updateAI(player, 0.1f);
        assertEquals(AIState.ATTACK, skeleton.getState());
        assertEquals(92, player.getHealth());

        player.setPosition(1f, 8f, 0f);
        float beforeX = skeleton.getPosition().x;
        skeleton.updateAI(player, 0.5f);
        assertTrue(skeleton.getPosition().x < beforeX, "O esqueleto devia recuar quando o jogador está demasiado perto");
    }

    @Test
    void skeletonDynamicallySwitchesToFleeStrategyWhenCriticallyInjured() {
        Player player = new Player();
        player.setPosition(4f, 8f, 0f);

        SkeletonEnemy skeleton = new SkeletonEnemy();
        skeleton.setPosition(0f, 8f, 0f);

        skeleton.takeDamage(25);
        skeleton.updateAI(player, 0.5f);

        assertInstanceOf(FleeStrategy.class, skeleton.getAiStrategy());
        assertEquals(AIState.FLEE, skeleton.getState());
        assertTrue(skeleton.getPosition().x < 0f, "O esqueleto ferido devia afastar-se do jogador");
    }

    @Test
    void npcSpawnerManagesRespawnQueueInFifoOrder() {
        NpcSpawner spawner = new NpcSpawner(5.0f);
        assertEquals(0, spawner.getPendingCount());
        assertNull(spawner.pollNextSpawn(1.0f));

        spawner.enqueue(NpcType.ZOMBIE);
        spawner.enqueue(NpcType.SKELETON);
        assertEquals(2, spawner.getPendingCount());

        assertNull(spawner.pollNextSpawn(3.0f));
        assertEquals(NpcType.ZOMBIE, spawner.pollNextSpawn(2.5f));
        assertEquals(1, spawner.getPendingCount());

        assertEquals(NpcType.SKELETON, spawner.pollNextSpawn(5.0f));
        assertEquals(0, spawner.getPendingCount());
        assertThrows(IllegalArgumentException.class, () -> new NpcSpawner(0f));
    }

    @Test
    void playerToolScalingImprovesMiningSpeedAndCombatDamage() throws InventoryException {
        Inventory inv = new Inventory(6);
        Player player = new Player();
        player.setInventory(inv);

        assertEquals(0, player.getEquippedToolTier());
        assertEquals("Mão", player.getEquippedToolName());
        assertEquals(25, player.getEffectiveAttackDamage());
        assertEquals(1.0f, player.getMiningSpeedMultiplier(), 0.001f);

        inv.add(ItemType.WOODEN_PICKAXE, 1);
        assertEquals(1, player.getEquippedToolTier());
        assertEquals(35, player.getEffectiveAttackDamage());
        assertEquals(1.9f, player.getMiningSpeedMultiplier(), 0.001f);

        inv.add(ItemType.STONE_PICKAXE, 1);
        assertEquals(2, player.getEquippedToolTier());
        assertEquals(50, player.getEffectiveAttackDamage());
        assertEquals(3.0f, player.getMiningSpeedMultiplier(), 0.001f);
    }

    @Test
    void comparableAndDistanceComparatorOrderNpcsCorrectly() {
        Player player = new Player();
        player.setPosition(0f, 8f, 0f);

        NPC healer = new HealerAlly(player);   // 100 HP
        healer.setPosition(10f, 8f, 0f);

        NPC zombie = new ZombieEnemy();        // 60 HP
        zombie.setPosition(2f, 8f, 0f);

        NPC skeleton = new SkeletonEnemy();    // 40 HP
        skeleton.setPosition(5f, 8f, 0f);

        List<NPC> list = new ArrayList<>();
        list.add(skeleton);
        list.add(zombie);
        list.add(healer);

        Collections.sort(list);
        assertEquals(List.of(healer, zombie, skeleton), list);

        Collections.sort(list, new NpcDistanceComparator(player));
        assertEquals(List.of(zombie, skeleton, healer), list);
    }

    @Test
    void templateMethodGuardsZeroTpfAndPolymorphicUpdateNotifiesHud() {
        Player player = new Player();
        player.setPosition(0f, 8f, 0f);
        final List<String> hudLog = new ArrayList<>();
        HudNotifier testHud = new HudNotifier() {
            @Override
            public void showMessage(String message) {
                hudLog.add(message);
            }
        };

        List<NPC> npcs = List.of(
                NpcFactory.createNpc(NpcType.HEALER, player, new Inventory(6)),
                NpcFactory.createNpc(NpcType.MERCHANT, player, new Inventory(6)),
                NpcFactory.createNpc(NpcType.ZOMBIE, player, new Inventory(6)),
                NpcFactory.createNpc(NpcType.SKELETON, player, new Inventory(6))
        );

        for (NPC npc : npcs) {
            npc.setPosition(1.5f, 8f, 0f);
            npc.setHudNotifier(testHud);
            npc.updateAI(player, 0f);
        }
        assertEquals(100, player.getHealth());

        for (NPC npc : npcs) {
            npc.updateAI(player, 0.5f);
        }

        assertTrue(player.getHealth() < 100, "Os inimigos deviam ter reduzido a vida do jogador");
        assertFalse(hudLog.isEmpty(), "O HUD devia ter recebido mensagens de combate");
    }

    @Test
    void playerConsumesMushroomSoupHealsAndThrowsWhenEmpty() throws InventoryException {
        Player player = new Player();
        Inventory inv = new Inventory(6);
        inv.add(ItemType.MUSHROOM_SOUP, 1);

        assertEquals(0, player.consumeMushroomSoup(inv));
        assertEquals(1, inv.count(ItemType.MUSHROOM_SOUP));

        player.takeDamage(55);
        int healed = player.consumeMushroomSoup(inv);
        assertEquals(40, healed);
        assertEquals(85, player.getHealth());
        assertEquals(0, inv.count(ItemType.MUSHROOM_SOUP));

        assertThrows(InventoryException.class, () -> player.consumeMushroomSoup(inv));
    }

    @Test
    void npcHitFlashActivatesOnDamageAndDecaysViaTemplateMethod() {
        Player player = new Player();
        player.setPosition(10f, 8f, 0f);

        ZombieEnemy zombie = new ZombieEnemy();
        zombie.setPosition(0f, 8f, 0f);

        assertFalse(zombie.isHitFlashing());
        zombie.takeDamage(10);
        assertTrue(zombie.isHitFlashing());

        zombie.updateAI(player, 0.3f);
        assertFalse(zombie.isHitFlashing());
    }

    @Test
    void npcsFaceTargetDirectionWhenMovingAndAttacking() {
        Player player = new Player();
        player.setPosition(5f, 8f, 0f);

        SkeletonEnemy skeleton = new SkeletonEnemy();
        skeleton.setPosition(0f, 8f, 0f);

        skeleton.updateAI(player, 0.2f);
        assertEquals(Math.PI / 2.0, skeleton.getFacingYaw(), 0.05);
    }
}
