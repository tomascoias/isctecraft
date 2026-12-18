package jogo.gameobject.character;

import jogo.engine.HudNotifier;
import jogo.framework.math.Vec3;
import jogo.gameobject.Interactable;

/**
 * Classe abstrata base para todos os NPCs (aliados e inimigos).
 * Aplica o padrão <b>Template Method</b> em {@link #updateAI(Player, float)}, garantindo validações comuns
 * (morte, {@code tpf}, temporizador de hit flash e referência do jogador) antes de delegar o comportamento
 * específico para {@link #executeAI(Player, float)}.
 * Implementa ainda {@link Comparable} para ordenação natural por vida decrescente e nome.
 */
public abstract class NPC extends Character implements Interactable, Comparable<NPC> {

    private static final float HIT_FLASH_DURATION = 0.22f;

    protected AIState state = AIState.IDLE;
    protected final float moveSpeed;
    protected final float detectionRange;
    protected final Vec3 homePosition = new Vec3();
    private boolean homeInitialized = false;
    private float hitFlashTimer = 0f;
    protected HudNotifier hudNotifier;
    protected Player lastKnownPlayer;

    /**
     * Cria um NPC com os parâmetros base de vida e IA.
     *
     * @param name           nome identificador do NPC
     * @param maxHealth      vida máxima do NPC
     * @param moveSpeed      velocidade de deslocação em blocos/segundo
     * @param detectionRange raio de deteção do jogador em blocos
     * @throws IllegalArgumentException se os parâmetros forem inválidos
     */
    protected NPC(String name, int maxHealth, float moveSpeed, float detectionRange) {
        super(name, maxHealth);
        if (moveSpeed < 0f || detectionRange <= 0f) {
            throw new IllegalArgumentException("Parâmetros de movimento/deteção inválidos.");
        }
        this.moveSpeed = moveSpeed;
        this.detectionRange = detectionRange;
    }

    /**
     * Método modelo (<i>Template Method</i>) que orquestra o ciclo de atualização da IA do NPC.
     * Declarado {@code final} para garantir que todas as subclasses respeitam a verificação de morte e o passo de tempo.
     *
     * @param player referência para o jogador
     * @param tpf    tempo decorrido desde o último frame (em segundos)
     */
    public final void updateAI(Player player, float tpf) {
        if (tpf > 0f && hitFlashTimer > 0f) {
            hitFlashTimer = Math.max(0f, hitFlashTimer - tpf);
        }
        if (!isAlive()) {
            setState(AIState.DEAD);
            return;
        }
        if (tpf <= 0f) {
            return;
        }
        if (player != null) {
            this.lastKnownPlayer = player;
        }
        executeAI(player, tpf);
    }

    /**
     * Passo abstrato sobrescrito por cada subclasse para definir a sua máquina de estados (polimorfismo).
     *
     * @param player referência para o jogador (pode ser {@code null})
     * @param tpf    tempo decorrido positivo em segundos
     */
    protected abstract void executeAI(Player player, float tpf);

    /**
     * Indica se este NPC é hostil (inimigo) ou pacífico (aliado).
     *
     * @return {@code true} se for inimigo, {@code false} se for aliado
     */
    public abstract boolean isHostile();

    /**
     * Indica se o NPC acabou de sofrer dano e deve exibir destaque visual (hit flash).
     *
     * @return {@code true} enquanto o temporizador de hit flash estiver ativo
     */
    public boolean isHitFlashing() {
        return hitFlashTimer > 0f;
    }

    /**
     * Devolve o estado atual da máquina de estados da IA.
     *
     * @return estado atual do NPC
     */
    public AIState getState() {
        return state;
    }

    /**
     * Atualiza o estado atual da máquina de estados e regista transições na consola.
     *
     * @param newState novo estado de IA
     */
    protected void setState(AIState newState) {
        if (newState == null || this.state == newState) {
            return;
        }
        AIState previous = this.state;
        this.state = newState;
        System.out.println("[" + getName() + "] Estado: " + previous.getLabel() + " -> " + newState.getLabel());
    }

    /**
     * Devolve a velocidade de movimento base do NPC.
     *
     * @return velocidade em blocos/segundo
     */
    public float getMoveSpeed() {
        return moveSpeed;
    }

    /**
     * Devolve o raio máximo de deteção do jogador.
     *
     * @return distância de deteção em blocos
     */
    public float getDetectionRange() {
        return detectionRange;
    }

    /**
     * Devolve uma cópia defensiva da posição base (ponto de patrulha/spawn) do NPC.
     *
     * @return cópia da posição base
     */
    public Vec3 getHomePosition() {
        return new Vec3(homePosition.x, homePosition.y, homePosition.z);
    }

    /**
     * Define explicitamente a posição base do NPC.
     *
     * @param home nova posição base
     */
    public void setHomePosition(Vec3 home) {
        if (home != null) {
            this.homePosition.set(home);
            this.homeInitialized = true;
        }
    }

    @Override
    public void setPosition(Vec3 pos) {
        super.setPosition(pos);
        if (!homeInitialized && pos != null) {
            homePosition.set(pos);
            homeInitialized = true;
        }
    }

    @Override
    public void setPosition(float x, float y, float z) {
        super.setPosition(x, y, z);
        if (!homeInitialized) {
            homePosition.set(x, y, z);
            homeInitialized = true;
        }
    }

    /**
     * Associa um notificador de HUD (opcional) para mostrar mensagens no ecrã.
     *
     * @param hudNotifier implementação neutra do HUD (pode ser {@code null})
     */
    public void setHudNotifier(HudNotifier hudNotifier) {
        this.hudNotifier = hudNotifier;
    }

    /**
     * Regista uma mensagem na consola e encaminha-a para o HUD caso exista.
     *
     * @param message texto a apresentar
     */
    protected void notifyHud(String message) {
        System.out.println(message);
        if (hudNotifier != null) {
            hudNotifier.showMessage(message);
        }
    }

    @Override
    public void takeDamage(int amount) {
        super.takeDamage(amount);
        this.hitFlashTimer = HIT_FLASH_DURATION;
        if (!isAlive()) {
            setState(AIState.DEAD);
        }
    }

    /**
     * Define a ordem natural dos NPCs: maior vida atual primeiro, desempatando alfabeticamente pelo nome.
     *
     * @param other outro NPC a comparar
     * @return valor negativo, zero ou positivo conforme a ordem natural
     * @throws IllegalArgumentException se {@code other} for nulo
     */
    @Override
    public int compareTo(NPC other) {
        if (other == null) {
            throw new IllegalArgumentException("Não é possível comparar com um NPC nulo.");
        }
        int byHealthDesc = Integer.compare(other.getHealth(), this.getHealth());
        if (byHealthDesc != 0) {
            return byHealthDesc;
        }
        return this.getName().compareToIgnoreCase(other.getName());
    }

    @Override
    public String toString() {
        return getName() + " [" + (isHostile() ? "Inimigo" : "Aliado")
                + ", Estado=" + state.getLabel()
                + ", HP=" + getHealth() + "/" + getMaxHealth() + "]";
    }
}
