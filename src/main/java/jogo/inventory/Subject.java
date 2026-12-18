package jogo.inventory;

/**
 * Interface genérica de sujeito observável (Padrão Observer) que permite registar,
 * remover e notificar observadores de forma desacoplada.
 *
 * @param <T> Tipo de dado transmitido aos observadores.
 * @author João Milca
 * @see Observer
 */
public interface Subject<T> {

    /**
     * Regista um observador para receber futuras notificações.
     *
     * @param observer Observador a registar (não pode ser nulo).
     * @throws NullPointerException Se o observador for nulo.
     */
    void addObserver(Observer<T> observer);

    /**
     * Remove um observador previamente registado.
     *
     * @param observer Observador a remover.
     */
    void removeObserver(Observer<T> observer);

    /**
     * Notifica todos os observadores registados com o valor atualizado.
     *
     * @param value Estado atualizado a distribuir.
     */
    void notifyObservers(T value);
}
