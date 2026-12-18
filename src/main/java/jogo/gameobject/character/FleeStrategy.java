package jogo.gameobject.character;

import jogo.framework.math.Vec3;

/**
 * Estratégia de fuga (padrão Strategy): ativada dinamicamente quando um inimigo fica gravemente ferido,
 * afastando-se rapidamente do jogador até sair do raio de perigo.
 */
public class FleeStrategy implements AIStrategy {

    private static final float FLEE_SPEED_MULTIPLIER = 1.15f;

    @Override
    public void update(EnemyNPC enemy, Player player, float tpf) {
        if (player == null || !player.isAlive()) {
            enemy.setState(AIState.IDLE);
            return;
        }

        double dist = enemy.distanceXZ(player);
        if (dist <= enemy.getDetectionRange()) {
            enemy.setState(AIState.FLEE);
            Vec3 before = new Vec3(enemy.getPosition().x, enemy.getPosition().y, enemy.getPosition().z);
            enemy.moveAwayFrom(player.getPosition(), enemy.getMoveSpeed() * FLEE_SPEED_MULTIPLIER, tpf);
            // Orienta o inimigo na direção da fuga
            Vec3 after = enemy.getPosition();
            if (Math.abs(after.x - before.x) > 0.0001f || Math.abs(after.z - before.z) > 0.0001f) {
                enemy.setFacingYaw((float) Math.atan2(after.x - before.x, after.z - before.z));
            }
        } else {
            enemy.setState(AIState.IDLE);
        }
    }
}
