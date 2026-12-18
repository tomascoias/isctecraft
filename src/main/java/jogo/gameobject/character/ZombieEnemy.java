package jogo.gameobject.character;

/**
 * Inimigo corpo-a-corpo (Zombie): resistente, lento e destemido.
 * Utiliza a estratégia {@link MeleeChaseStrategy} (PATROL -> CHASE -> ATTACK -> DEAD).
 */
public class ZombieEnemy extends EnemyNPC {

    private static final float PATROL_RADIUS = 4.0f;

    /**
     * Cria um Zombie com os valores padrão (60 HP, 10 de dano, alcance corpo-a-corpo).
     */
    public ZombieEnemy() {
        this("Zombie");
    }

    /**
     * Cria um Zombie com nome personalizado.
     *
     * @param name nome identificador do inimigo
     */
    public ZombieEnemy(String name) {
        super(name, 60, 2.2f, 10.0f, 10, 2.2f, 2.0f,
                new MeleeChaseStrategy(PATROL_RADIUS, "mordeu-te!"));
        this.state = AIState.PATROL;
    }

    @Override
    public NpcType getNpcType() {
        return NpcType.ZOMBIE;
    }
}
