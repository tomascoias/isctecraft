package jogo.gameobject.character;

/**
 * Interface genérica do padrão Observer que representa um objeto observável.
 *
 * @param <T> tipo do próprio sujeito notificado aos observadores
 */
public interface Subject<T> {

    /**
     * Regista um observador para receber notificações de alteração de estado.
     *
     * @param observer observador a registar
     */
    void addObserver(Observer<T> observer);

    /**
     * Remove um observador previamente registado.
     *
     * @param observer observador a remover
     */
    void removeObserver(Observer<T> observer);

    /**
     * Notifica todos os observadores registados sobre uma alteração de estado.
     */
    void notifyObservers();
}
