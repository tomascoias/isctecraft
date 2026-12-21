package jogo.gameobject.character;

/**
 * Classe abstrata intermédia para NPCs inimigos.
 * Combina herança com composição através do padrão <b>Strategy</b> ({@link AIStrategy}),
 * encapsulando dano, alcance de ataque, cooldown e o contra-ataque do jogador ao premir E.
 */
public abstract class EnemyNPC extends NPC {

    protected final int attackDamage;
    protected final float attackRange;
    protected final float attackCooldown;
    protected float attackTimer = 0f;
    private AIStrategy aiStrategy;
    private boolean hasLineOfSight = true;

    /**
     * Cria um inimigo com atributos de combate e estratégia inicial de IA.
     *
     * @param name           nome do inimigo
     * @param maxHealth      vida máxima
     * @param moveSpeed      velocidade em blocos/segundo
     * @param detectionRange alcance de deteção do jogador
     * @param attackDamage   dano causado por ataque
     * @param attackRange    alcance de ataque em blocos
     * @param attackCooldown tempo mínimo entre ataques (em segundos)
     * @param initialStrategy estratégia inicial de IA (padrão Strategy)
     * @throws IllegalArgumentException se algum parâmetro de combate ou a estratégia for inválido
     */
    protected EnemyNPC(String name, int maxHealth, float moveSpeed, float detectionRange,
                       int attackDamage, float attackRange, float attackCooldown,
                       AIStrategy initialStrategy) {
        super(name, maxHealth, moveSpeed, detectionRange);
        if (attackDamage <= 0 || attackRange <= 0f || attackCooldown <= 0f) {
            throw new IllegalArgumentException("Parâmetros de combate inválidos.");
        }
        if (initialStrategy == null) {
            throw new IllegalArgumentException("A estratégia de IA não pode ser nula.");
        }
        this.attackDamage = attackDamage;
        this.attackRange = attackRange;
        this.attackCooldown = attackCooldown;
        this.aiStrategy = initialStrategy;
    }

    @Override
    public boolean isHostile() {
        return true;
    }

    /**
     * Indica se o inimigo tem linha de visão desobstruída até ao jogador (sem paredes ou tetos pelo meio).
     *
     * @return {@code true} se puder ver/atacar o jogador
     */
    public boolean hasLineOfSight() {
        return hasLineOfSight;
    }

    /**
     * Atualiza se existe linha de visão livre entre o inimigo e o jogador.
     *
     * @param hasLineOfSight {@code true} quando não existem obstáculos sólidos entre ambos
     */
    public void setHasLineOfSight(boolean hasLineOfSight) {
        this.hasLineOfSight = hasLineOfSight;
    }

    /**
     * Devolve o tipo de {@link NpcType} correspondente a este inimigo (usado pelo {@link NpcSpawner}).
     *
     * @return tipo do inimigo
     */
    public abstract NpcType getNpcType();

    /**
     * Devolve a estratégia de IA atualmente ativa neste inimigo.
     *
     * @return estratégia ativa
     */
    public AIStrategy getAiStrategy() {
        return aiStrategy;
    }

    /**
     * Substitui dinamicamente a estratégia de IA em tempo de execução (padrão Strategy).
     *
     * @param aiStrategy nova estratégia de IA
     * @throws IllegalArgumentException se {@code aiStrategy} for nula
     */
    public void setAiStrategy(AIStrategy aiStrategy) {
        if (aiStrategy == null) {
            throw new IllegalArgumentException("A estratégia de IA não pode ser nula.");
        }
        this.aiStrategy = aiStrategy;
    }

    @Override
    protected void executeAI(Player player, float tpf) {
        aiStrategy.update(this, player, tpf);
    }

    /**
     * Devolve o dano infligido por ataque.
     *
     * @return dano de ataque
     */
    public int getAttackDamage() {
        return attackDamage;
    }

    /**
     * Devolve a distância máxima de ataque em blocos.
     *
     * @return alcance de ataque
     */
    public float getAttackRange() {
        return attackRange;
    }

    /**
     * Devolve o intervalo mínimo entre dois ataques consecutivos.
     *
     * @return cooldown em segundos
     */
    public float getAttackCooldown() {
        return attackCooldown;
    }

    /**
     * Reduz o temporizador de cooldown enquanto o inimigo se reposiciona.
     *
     * @param tpf tempo decorrido em segundos
     */
    protected void reduceCooldown(float tpf) {
        attackTimer = Math.max(0f, attackTimer - tpf);
    }

    /**
     * Atualiza o temporizador de cooldown e aplica dano ao jogador quando o ataque estiver pronto.
     *
     * @param player     jogador alvo
     * @param tpf        tempo decorrido em segundos
     * @param attackText descrição da ação de ataque para o HUD
     * @return {@code true} se o ataque foi desferido neste passo
     */
    protected boolean tryAttack(Player player, float tpf, String attackText) {
        if (player == null || !player.isAlive() || !hasLineOfSight) {
            return false;
        }
        faceTowards(player.getPosition());
        attackTimer -= tpf;
        if (attackTimer <= 0f) {
            player.takeDamage(attackDamage);
            attackTimer = attackCooldown;
            notifyHud(getName() + " " + attackText + " (-" + attackDamage + " HP | Vida: "
                    + player.getHealth() + "/" + player.getMaxHealth() + ")");
            return true;
        }
        return false;
    }

    /**
     * Permite ao jogador contra-atacar o inimigo quando interage com ele (tecla E),
     * usando o dano efetivo da ferramenta equipada e registando a derrota no jogador.
     */
    @Override
    public void onInteract() {
        if (!isAlive()) {
            return;
        }
        if (lastKnownPlayer != null && !lastKnownPlayer.isAlive()) {
            notifyHud("Estás derrotado! Carrega em R para renascer antes de voltar a atacar.");
            return;
        }
        if (lastKnownPlayer != null) {
            faceTowards(lastKnownPlayer.getPosition());
        }
        int dmg = lastKnownPlayer != null ? lastKnownPlayer.getEffectiveAttackDamage() : Player.DEFAULT_ATTACK_DAMAGE;
        takeDamage(dmg);
        if (isAlive()) {
            notifyHud("Atacaste " + getName() + " (-" + dmg + " HP | Restam "
                    + getHealth() + "/" + getMaxHealth() + " HP)");
        } else {
            if (lastKnownPlayer != null) {
                lastKnownPlayer.recordEnemyDefeated();
            }
            notifyHud("Derrotaste " + getName() + "!");
        }
    }
}

