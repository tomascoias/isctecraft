package jogo.gameobject;

import jogo.gameobject.character.Character;

/**
 * Contrato para objetos ou itens que podem ser utilizados sobre uma personagem
 * (por exemplo, consumir um cogumelo, aquecer-se numa fogueira ou iluminar com uma tocha).
 *
 * @author João Milca
 * @see Character
 */
public interface Usable {

    /**
     * Aplica o efeito deste objeto sobre a personagem alvo.
     *
     * @param target Personagem que utiliza ou recebe o efeito do objeto.
     * @return {@code true} se o objeto foi utilizado com sucesso; {@code false} caso contrário.
     */
    boolean use(Character target);

    /**
     * Indica se o objeto pode atualmente ser utilizado pela personagem alvo.
     *
     * @param target Personagem alvo.
     * @return {@code true} se a utilização for permitida no estado atual.
     */
    default boolean canUse(Character target) {
        return target != null;
    }

    /**
     * Devolve uma descrição curta do efeito produzido ao utilizar este objeto.
     *
     * @return Descrição legível da utilização.
     */
    String getUseDescription();
}
