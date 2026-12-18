package jogo.gameobject.character;

import jogo.framework.math.Vec3;
import jogo.gameobject.GameObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Classe base abstrata para todas as personagens do jogo (jogador e NPCs).
 * Gere vida, dano, cura, orientação horizontal ({@code facingYaw}), utilitários de movimento
 * e notificações via padrão {@link Subject}/{@link Observer}, mantendo-se neutra em relação ao motor 3D.
 */
public abstract class Character extends GameObject implements Damageable, Subject<Character> {

    public static final int DEFAULT_MAX_HEALTH = 100;

    private final int maxHealth;
    private int health;
    private float facingYaw = 0f;
    // HashSet evita registos duplicados do mesmo observador (cada observador é notificado apenas 1 vez)
    private final Set<Observer<Character>> observers = new HashSet<>();

    /**
     * Cria uma personagem com a vida máxima predefinida ({@value #DEFAULT_MAX_HEALTH}).
     *
     * @param name nome identificador da personagem
     * @throws IllegalArgumentException se o nome for nulo ou vazio
     */
    protected Character(String name) {
        this(name, DEFAULT_MAX_HEALTH);
    }

    /**
     * Cria uma personagem com uma vida máxima personalizada.
     *
     * @param name      nome identificador da personagem
     * @param maxHealth vida máxima inicial (tem de ser positiva)
     * @throws IllegalArgumentException se o nome for inválido ou {@code maxHealth <= 0}
     */
    protected Character(String name, int maxHealth) {
        super(validateName(name));
        if (maxHealth <= 0) {
            throw new IllegalArgumentException("A vida máxima tem de ser positiva: " + maxHealth);
        }
        this.maxHealth = maxHealth;
        this.health = maxHealth;
    }

    private static String validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("O nome da personagem não pode ser nulo ou vazio.");
        }
        return name;
    }

    @Override
    public int getHealth() {
        return health;
    }

    @Override
    public int getMaxHealth() {
        return maxHealth;
    }

    /**
     * Devolve o ângulo horizontal (em radianos) para onde a personagem está virada.
     *
     * @return ângulo de rotação em torno do eixo Y
     */
    public float getFacingYaw() {
        return facingYaw;
    }

    /**
     * Define o ângulo horizontal (em radianos) da personagem.
     *
     * @param facingYaw novo ângulo em radianos
     */
    protected void setFacingYaw(float facingYaw) {
        this.facingYaw = facingYaw;
    }

    /**
     * Orienta a personagem no plano XZ para olhar na direção de {@code target}.
     *
     * @param target posição alvo
     */
    protected void faceTowards(Vec3 target) {
        if (target == null) {
            return;
        }
        double dx = target.x - position.x;
        double dz = target.z - position.z;
        if (dx * dx + dz * dz > 0.0001) {
            this.facingYaw = (float) Math.atan2(dx, dz);
        }
    }

    /**
     * Define a vida atual dentro do intervalo {@code [0, maxHealth]} e notifica os observadores caso o valor mude.
     *
     * @param health novo valor de vida
     */
    public void setHealth(int health) {
        int clamped = Math.max(0, Math.min(maxHealth, health));
        if (this.health != clamped) {
            this.health = clamped;
            notifyObservers();
        }
    }

    @Override
    public void takeDamage(int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("O dano tem de ser positivo: " + amount);
        }
        setHealth(this.health - amount);
    }

    @Override
    public void heal(int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("A cura tem de ser positiva: " + amount);
        }
        if (isAlive()) {
            setHealth(this.health + amount);
        }
    }

    @Override
    public boolean isAlive() {
        return health > 0;
    }

    @Override
    public void addObserver(Observer<Character> observer) {
        if (observer != null) {
            observers.add(observer);
        }
    }

    @Override
    public void removeObserver(Observer<Character> observer) {
        observers.remove(observer);
    }

    @Override
    public void notifyObservers() {
        List<Observer<Character>> snapshot = new ArrayList<>(observers);
        for (Observer<Character> observer : snapshot) {
            observer.onUpdate(this);
        }
    }

    /**
     * Calcula a distância horizontal (plano XZ) até outro {@link GameObject}.
     *
     * @param other objeto alvo
     * @return distância no plano XZ
     * @throws IllegalArgumentException se {@code other} for nulo
     */
    public double distanceXZ(GameObject other) {
        if (other == null) {
            throw new IllegalArgumentException("O objeto alvo não pode ser nulo.");
        }
        return distanceXZ(other.getPosition());
    }

    /**
     * Calcula a distância horizontal (plano XZ) até uma coordenada alvo.
     *
     * @param target posição de destino
     * @return distância no plano XZ
     * @throws IllegalArgumentException se {@code target} for nulo
     */
    public double distanceXZ(Vec3 target) {
        if (target == null) {
            throw new IllegalArgumentException("A posição alvo não pode ser nula.");
        }
        double dx = target.x - position.x;
        double dz = target.z - position.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    /**
     * Move a personagem suavemente na direção de {@code target} no plano XZ e orienta-a nesse sentido.
     *
     * @param target ponto de destino
     * @param speed  velocidade em blocos por segundo
     * @param tpf    tempo decorrido desde a última atualização (em segundos)
     */
    protected void moveTowards(Vec3 target, float speed, float tpf) {
        if (target == null || speed <= 0f || tpf <= 0f) {
            return;
        }
        float dx = target.x - position.x;
        float dz = target.z - position.z;
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist < 0.001) {
            return;
        }
        faceTowards(target);
        float step = Math.min((float) dist, speed * tpf);
        float nx = (float) (dx / dist);
        float nz = (float) (dz / dist);
        setPosition(position.x + nx * step, position.y, position.z + nz * step);
    }

    /**
     * Afasta a personagem da posição indicada no plano XZ.
     *
     * @param threat posição da qual se deve afastar
     * @param speed  velocidade em blocos por segundo
     * @param tpf    tempo decorrido desde a última atualização (em segundos)
     */
    protected void moveAwayFrom(Vec3 threat, float speed, float tpf) {
        if (threat == null || speed <= 0f || tpf <= 0f) {
            return;
        }
        float dx = position.x - threat.x;
        float dz = position.z - threat.z;
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist < 0.001) {
            setPosition(position.x + speed * tpf, position.y, position.z);
            return;
        }
        float step = speed * tpf;
        float nx = (float) (dx / dist);
        float nz = (float) (dz / dist);
        setPosition(position.x + nx * step, position.y, position.z + nz * step);
    }

    @Override
    public String toString() {
        return getName() + " [HP=" + health + "/" + maxHealth + "]";
    }
}
