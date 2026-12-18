package jogo.gameobject.item;

import jogo.gameobject.GameObject;
import jogo.gameobject.Interactable;

/**
 * Classe abstrata base para todos os objetos e itens interativos colocados no mundo.
 * Mantém-se neutra em relação ao motor de jogo (sem dependências jME).
 * <p>
 * Nota de desenho: as subclasses não devem sobrescrever {@code equals}/{@code hashCode}
 * para preservar a identidade por referência exigida pelo registo de renderização do motor.
 *
 * @author João Milca
 * @see GameObject
 * @see Interactable
 */
public abstract class Item extends GameObject implements Interactable {

    /**
     * Cria um novo objeto de jogo com o nome especificado.
     *
     * @param name Nome identificador do objeto (não pode ser nulo nem vazio).
     * @throws NullPointerException Se o nome for nulo.
     * @throws IllegalArgumentException Se o nome estiver em branco.
     */
    protected Item(String name) {
        super(validateName(name));
    }

    private static String validateName(String name) {
        if (name == null) {
            throw new NullPointerException("O nome do item não pode ser nulo.");
        }
        if (name.isBlank()) {
            throw new IllegalArgumentException("O nome do item não pode estar em branco.");
        }
        return name;
    }

    /**
     * Comportamento por omissão ao interagir com o objeto (tecla E).
     * As subclasses concretas devem sobrescrever este método.
     */
    @Override
    public void onInteract() {
        // Implementado pelas subclasses
    }
}
