package jogo.gameobject.character;

/**
 * Aliado Curandeiro: segue o jogador quando este está próximo (IDLE -> FOLLOW),
 * olha na sua direção e restaura vida quando o jogador interage com ele (tecla E).
 */
public class HealerAlly extends AllyNPC {

    public static final int DEFAULT_HEAL_AMOUNT = 25;
    private static final float FOLLOW_STOP_DISTANCE = 2.6f;

    private final int healAmount;

    /**
     * Cria um aliado Curandeiro associado ao jogador.
     *
     * @param player jogador a acompanhar e curar (pode ser definido depois em {@link #updateAI})
     */
    public HealerAlly(Player player) {
        this("Curandeiro", player, DEFAULT_HEAL_AMOUNT);
    }

    /**
     * Cria um aliado Curandeiro com nome e valor de cura personalizados.
     *
     * @param name       nome do aliado
     * @param player     referência do jogador
     * @param healAmount pontos de vida restaurados por interação
     * @throws IllegalArgumentException se {@code healAmount <= 0}
     */
    public HealerAlly(String name, Player player, int healAmount) {
        super(name, 100, 3.2f, 10.0f);
        if (healAmount <= 0) {
            throw new IllegalArgumentException("O valor de cura tem de ser positivo.");
        }
        this.lastKnownPlayer = player;
        this.healAmount = healAmount;
    }

    /**
     * Devolve a quantidade de vida curada por cada interação.
     *
     * @return pontos de cura
     */
    public int getHealAmount() {
        return healAmount;
    }

    @Override
    protected void executeAI(Player player, float tpf) {
        if (player == null || !player.isAlive()) {
            setState(AIState.IDLE);
            return;
        }

        double dist = distanceXZ(player);
        if (dist <= detectionRange && dist > FOLLOW_STOP_DISTANCE) {
            setState(AIState.FOLLOW);
            moveTowards(player.getPosition(), moveSpeed, tpf);
        } else {
            setState(AIState.IDLE);
            if (dist <= detectionRange) {
                faceTowards(player.getPosition());
            }
        }
    }

    @Override
    public void onInteract() {
        if (!isAlive()) {
            return;
        }
        if (lastKnownPlayer == null || !lastKnownPlayer.isAlive()) {
            notifyHud(getName() + ": Estou aqui para te ajudar assim que renasceres!");
            return;
        }
        faceTowards(lastKnownPlayer.getPosition());
        if (lastKnownPlayer.getHealth() < lastKnownPlayer.getMaxHealth()) {
            int before = lastKnownPlayer.getHealth();
            lastKnownPlayer.heal(healAmount);
            int healed = lastKnownPlayer.getHealth() - before;
            notifyHud(getName() + ": Curei-te em +" + healed + " HP! ("
                    + lastKnownPlayer.getHealth() + "/" + lastKnownPlayer.getMaxHealth() + ")");
        } else {
            notifyHud(getName() + ": Estás com a vida cheia! Procura-me se os inimigos te atacarem.");
        }
    }
}
