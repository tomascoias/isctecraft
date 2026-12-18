package jogo.gameobject.character;

/**
 * Exceção verificada (checked exception) lançada quando uma troca com um NPC não pode ser concluída
 * (por exemplo, por falta de itens, inventário cheio ou jogador derrotado).
 */
public class NpcTradeException extends Exception {

    /**
     * Cria uma exceção de troca com uma mensagem descritiva.
     *
     * @param message explicação do motivo da falha na troca
     */
    public NpcTradeException(String message) {
        super(message);
    }

    /**
     * Cria uma exceção de troca preservando a causa original.
     *
     * @param message explicação do motivo da falha na troca
     * @param cause   exceção original que provocou o erro
     */
    public NpcTradeException(String message, Throwable cause) {
        super(message, cause);
    }
}
