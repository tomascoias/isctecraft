package jogo.gameobject.character;

/**
 * Estados possíveis da máquina de estados da inteligência artificial dos NPCs.
 */
public enum AIState {
    IDLE("Parado"),
    PATROL("A patrulhar"),
    FOLLOW("A seguir"),
    CHASE("A perseguir"),
    ATTACK("A atacar"),
    FLEE("A fugir"),
    DEAD("Derrotado");

    private final String label;

    AIState(String label) {
        this.label = label;
    }

    /**
     * Devolve a descrição legível do estado em português.
     *
     * @return nome legível do estado
     */
    public String getLabel() {
        return label;
    }
}
