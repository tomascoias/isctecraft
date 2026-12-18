package jogo.gameobject.character;

import java.util.LinkedList;
import java.util.Queue;

/**
 * Gestor neutro em relação ao motor que controla o reaparecimento (respawn) de inimigos derrotados
 * utilizando uma fila FIFO ({@link Queue} / {@link LinkedList}), mantendo o ciclo de jogo sempre ativo.
 */
public class NpcSpawner {

    public static final float DEFAULT_RESPAWN_DELAY = 14.0f;

    private final Queue<NpcType> respawnQueue = new LinkedList<>();
    private final float respawnDelay;
    private float timer = 0f;

    /**
     * Cria um spawner com o intervalo padrão ({@value #DEFAULT_RESPAWN_DELAY} segundos).
     */
    public NpcSpawner() {
        this(DEFAULT_RESPAWN_DELAY);
    }

    /**
     * Cria um spawner com um intervalo de reaparecimento personalizado.
     *
     * @param respawnDelay tempo em segundos até ao próximo respawn
     * @throws IllegalArgumentException se {@code respawnDelay <= 0}
     */
    public NpcSpawner(float respawnDelay) {
        if (respawnDelay <= 0f) {
            throw new IllegalArgumentException("O tempo de respawn tem de ser positivo: " + respawnDelay);
        }
        this.respawnDelay = respawnDelay;
    }

    /**
     * Coloca um tipo de NPC na fila de espera para reaparecimento.
     *
     * @param type tipo de NPC derrotado
     */
    public void enqueue(NpcType type) {
        if (type == null) {
            return;
        }
        if (respawnQueue.isEmpty()) {
            timer = respawnDelay;
        }
        respawnQueue.offer(type);
    }

    /**
     * Avança o temporizador e retira o próximo {@link NpcType} da fila quando estiver pronto.
     *
     * @param tpf tempo decorrido em segundos
     * @return próximo tipo a gerar, ou {@code null} se ainda não houver nenhum pronto
     */
    public NpcType pollNextSpawn(float tpf) {
        if (respawnQueue.isEmpty() || tpf <= 0f) {
            return null;
        }
        timer -= tpf;
        if (timer <= 0f) {
            NpcType next = respawnQueue.poll();
            timer = respawnQueue.isEmpty() ? 0f : respawnDelay;
            return next;
        }
        return null;
    }

    /**
     * Devolve o número de NPCs atualmente em fila de espera para reaparecer.
     *
     * @return tamanho da fila
     */
    public int getPendingCount() {
        return respawnQueue.size();
    }

    /**
     * Devolve o tempo restante (em segundos) até ao próximo reaparecimento.
     *
     * @return segundos restantes (0 se a fila estiver vazia)
     */
    public float getTimeUntilNextSpawn() {
        return respawnQueue.isEmpty() ? 0f : Math.max(0f, timer);
    }
}
