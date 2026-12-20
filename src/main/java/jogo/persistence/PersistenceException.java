package jogo.persistence;

/**
 * Excecao lancada quando ocorre um erro na leitura, escrita
 * ou validacao de ficheiros de save e highscores.
 *
 * @author Alexandre Silva
 */
public class PersistenceException extends Exception {

    /**
     * Cria uma excecao de persistencia com mensagem.
     *
     * @param message descricao do erro
     */
    public PersistenceException(String message) {
        super(message);
    }

    /**
     * Cria uma excecao de persistencia com mensagem e causa.
     *
     * @param message descricao do erro
     * @param cause excecao original
     */
    public PersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}