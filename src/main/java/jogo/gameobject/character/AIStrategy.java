package jogo.gameobject.character;

/**
 * Interface do padrão <b>Strategy</b> para o comportamento de inteligência artificial de inimigos.
 * Permite trocar dinamicamente a estratégia de um {@link EnemyNPC} em tempo de execução
 * (por exemplo, passar de combate à distância para fuga quando fica com pouca vida).
 */
public interface AIStrategy {

    /**
     * Executa um passo da estratégia de IA sobre o inimigo indicado.
     *
     * @param enemy  inimigo controlado pela estratégia
     * @param player referência para o jogador (pode ser {@code null})
     * @param tpf    tempo decorrido positivo em segundos
     */
    void update(EnemyNPC enemy, Player player, float tpf);
}
