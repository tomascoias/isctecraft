package jogo.gameobject.character;

/**
 * Contrato para entidades que possuem pontos de vida e podem sofrer dano ou ser curadas.
 */
public interface Damageable {

    /**
     * Devolve os pontos de vida atuais da entidade.
     *
     * @return vida atual (entre 0 e {@link #getMaxHealth()})
     */
    int getHealth();

    /**
     * Devolve o limite máximo de pontos de vida da entidade.
     *
     * @return vida máxima (> 0)
     */
    int getMaxHealth();

    /**
     * Aplica dano à entidade, reduzindo a sua vida até ao mínimo de 0.
     *
     * @param amount quantidade de dano a aplicar (tem de ser positiva)
     * @throws IllegalArgumentException se {@code amount <= 0}
     */
    void takeDamage(int amount);

    /**
     * Restaura vida à entidade até ao limite de {@link #getMaxHealth()}.
     *
     * @param amount quantidade de vida a curar (tem de ser positiva)
     * @throws IllegalArgumentException se {@code amount <= 0}
     */
    void heal(int amount);

    /**
     * Indica se a entidade ainda tem vida superior a 0.
     *
     * @return {@code true} se estiver viva, {@code false} caso contrário
     */
    boolean isAlive();
}
