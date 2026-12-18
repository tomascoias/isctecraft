package jogo.gameobject.character;

/**
 * Inimigo à distância (Esqueleto): inicia com {@link RangedKiteStrategy} (dispara flechas até 6 blocos)
 * e troca dinamicamente para {@link FleeStrategy} quando fica gravemente ferido (<= {@value #FLEE_HEALTH_THRESHOLD} HP).
 */
public class SkeletonEnemy extends EnemyNPC {

    private static final float SAFE_MIN_DISTANCE = 2.8f;
    public static final int FLEE_HEALTH_THRESHOLD = 15;

    private final AIStrategy rangedStrategy;
    private final AIStrategy fleeStrategy;
    private boolean fleeAnnounced = false;

    /**
     * Cria um Esqueleto com os valores padrão (40 HP, 8 de dano, alcance de 6 blocos).
     */
    public SkeletonEnemy() {
        this("Esqueleto");
    }

    /**
     * Cria um Esqueleto com nome personalizado.
     *
     * @param name nome identificador do inimigo
     */
    public SkeletonEnemy(String name) {
        super(name, 40, 2.8f, 14.0f, 8, 6.0f, 2.5f,
                new RangedKiteStrategy(SAFE_MIN_DISTANCE, "disparou uma flecha!"));
        this.rangedStrategy = getAiStrategy();
        this.fleeStrategy = new FleeStrategy();
        this.state = AIState.IDLE;
    }

    @Override
    public NpcType getNpcType() {
        return NpcType.SKELETON;
    }

    @Override
    protected void executeAI(Player player, float tpf) {
        if (getHealth() <= FLEE_HEALTH_THRESHOLD) {
            if (getAiStrategy() != fleeStrategy) {
                setAiStrategy(fleeStrategy);
                if (!fleeAnnounced) {
                    fleeAnnounced = true;
                    notifyHud(getName() + " está gravemente ferido e começou a fugir!");
                }
            }
        } else if (getAiStrategy() != rangedStrategy) {
            setAiStrategy(rangedStrategy);
            fleeAnnounced = false;
        }
        super.executeAI(player, tpf);
    }
}
