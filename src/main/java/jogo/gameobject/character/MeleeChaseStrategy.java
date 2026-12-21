package jogo.gameobject.character;

import jogo.framework.math.Vec3;

/**
 * Estratégia corpo-a-corpo (padrão Strategy): patrulha em torno da posição base,
 * persegue o jogador quando entra no raio de deteção e ataca de perto.
 */
public class MeleeChaseStrategy implements AIStrategy {

    private final float patrolRadius;
    private final String attackVerb;
    private boolean patrolForward = true;

    /**
     * Cria uma estratégia corpo-a-corpo configurável.
     *
     * @param patrolRadius distância máxima de patrulha a partir da posição base
     * @param attackVerb   texto descritivo do ataque (ex.: "mordeu-te!")
     */
    public MeleeChaseStrategy(float patrolRadius, String attackVerb) {
        if (patrolRadius <= 0f) {
            throw new IllegalArgumentException("O raio de patrulha tem de ser positivo.");
        }
        this.patrolRadius = patrolRadius;
        this.attackVerb = (attackVerb != null && !attackVerb.isBlank()) ? attackVerb : "atacou-te!";
    }

    @Override
    public void update(EnemyNPC enemy, Player player, float tpf) {
        if (player == null || !player.isAlive() || !enemy.hasLineOfSight()) {
            enemy.reduceCooldown(tpf);
            patrol(enemy, tpf);
            return;
        }

        double dist = enemy.distanceXZ(player);
        if (dist <= enemy.getAttackRange()) {
            enemy.setState(AIState.ATTACK);
            enemy.tryAttack(player, tpf, attackVerb);
        } else if (dist <= enemy.getDetectionRange()) {
            enemy.setState(AIState.CHASE);
            enemy.reduceCooldown(tpf);
            enemy.moveTowards(player.getPosition(), enemy.getMoveSpeed(), tpf);
        } else {
            patrol(enemy, tpf);
        }
    }

    private void patrol(EnemyNPC enemy, float tpf) {
        enemy.setState(AIState.PATROL);
        Vec3 home = enemy.getHomePosition();
        float targetZ = home.z + (patrolForward ? patrolRadius : -patrolRadius);
        Vec3 patrolTarget = new Vec3(home.x, enemy.getPosition().y, targetZ);
        enemy.moveTowards(patrolTarget, enemy.getMoveSpeed() * 0.6f, tpf);

        if (Math.abs(enemy.getPosition().z - targetZ) < 0.25f) {
            patrolForward = !patrolForward;
        }
    }
}

