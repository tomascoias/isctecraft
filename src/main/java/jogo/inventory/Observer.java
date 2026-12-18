package jogo.inventory;

/**
 * Interface genérica de observador (Padrão Observer) para receber notificações
 * sempre que o estado de um sujeito observado se altera.
 *
 * @param <T> Tipo de dado transmitido na notificação.
 * @author João Milca
 * @see Subject
 */
public interface Observer<T> {

    /**
     * Método invocado pelo sujeito observado quando ocorre uma atualização.
     *
     * @param value Estado atualizado enviado pelo sujeito.
     */
    void update(T value);
}
