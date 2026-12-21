package jogo.gameobject.character;

/**
 * Estratégia de combate à distância (padrão Strategy): aproxima-se até ao alcance de tiro,
 * dispara sobre o jogador e recua caso este se encoste demasiado.
 */
public class RangedKiteStrategy implements AIStrategy {

    private final float safeMinDistance;
    private final String attackVerb;

    /**
     * Cria uma estratégia à distância.
     *
     * @param safeMinDistance distância mínima a manter face ao jogador antes de recuar
     * @param attackVerb      texto descritivo do ataque (ex.: "disparou uma flecha!")
     */
    public RangedKiteStrategy(float safeMinDistance, String attackVerb) {
        if (safeMinDistance < 0f) {
            throw new IllegalArgumentException("A distância segura não pode ser negativa.");
        }
        this.safeMinDistance = safeMinDistance;
        this.attackVerb = (attackVerb != null && !attackVerb.isBlank()) ? attackVerb : "disparou!";
    }

    @Override
    public void update(EnemyNPC enemy, Player player, float tpf) {
        if (player == null || !player.isAlive()) {
            enemy.setState(AIState.IDLE);
            return;
        }

        if (!enemy.hasLineOfSight()) {
            enemy.reduceCooldown(tpf);
            enemy.setState(AIState.IDLE);
            return;
        }

        double dist = enemy.distanceXZ(player);
        if (dist <= enemy.getAttackRange()) {
            enemy.setState(AIState.ATTACK);
            if (dist < safeMinDistance) {
                enemy.moveAwayFrom(player.getPosition(), enemy.getMoveSpeed() * 0.7f, tpf);
            }
            enemy.faceTowards(player.getPosition());
            enemy.tryAttack(player, tpf, attackVerb);
        } else if (dist <= enemy.getDetectionRange()) {
            enemy.setState(AIState.CHASE);
            enemy.reduceCooldown(tpf);
            enemy.moveTowards(player.getPosition(), enemy.getMoveSpeed(), tpf);
        } else {
            enemy.setState(AIState.IDLE);
        }
    }
}

