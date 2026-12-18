package jogo.gameobject.character;

/**
 * Interface genérica do padrão Observer.
 * Qualquer observador interessado em alterações de estado de um {@link Subject} implementa este contrato.
 *
 * @param <T> tipo do sujeito observado
 */
public interface Observer<T> {

    /**
     * Invocado automaticamente quando o sujeito observado altera o seu estado.
     *
     * @param subject objeto cujo estado foi atualizado
     */
    void onUpdate(T subject);
}
