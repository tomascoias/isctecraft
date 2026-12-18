package jogo.gameobject;

/**
 * Contrato para objetos do mundo com os quais o jogador pode interagir
 * diretamente (por exemplo, premindo a tecla E).
 *
 * @author João Milca
 * @see jogo.gameobject.item.Item
 */
public interface Interactable {

    /**
     * Executa a ação associada à interação do jogador com este objeto.
     */
    void onInteract();
}
