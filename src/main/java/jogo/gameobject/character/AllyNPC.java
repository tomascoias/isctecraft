package jogo.gameobject.character;

/**
 * Classe abstrata intermédia para NPCs aliados (não hostis).
 * Partilha a identificação de aliado e o comportamento pacífico base.
 */
public abstract class AllyNPC extends NPC {

    protected AllyNPC(String name, int maxHealth, float moveSpeed, float detectionRange) {
        super(name, maxHealth, moveSpeed, detectionRange);
    }

    @Override
    public boolean isHostile() {
        return false;
    }
}
