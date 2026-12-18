package jogo.gameobject.item;

import jogo.gameobject.Usable;
import jogo.gameobject.character.Character;

/**
 * Tocha colocada no mundo com durabilidade limitada.
 * Permite alternar entre acesa e apagada com a tecla E e ser utilizada
 * ({@link Usable}) por uma personagem para iluminar a área circundante.
 *
 * @author João Milca
 * @see Usable
 */
public class Torch extends Item implements Usable {

    private static final int DEFAULT_MAX_DURABILITY = 5;

    private final int maxDurability;
    private int durability;
    private boolean lit;

    /**
     * Cria uma tocha com a durabilidade padrão (5 utilizações).
     */
    public Torch() {
        this(DEFAULT_MAX_DURABILITY);
    }

    /**
     * Cria uma tocha com uma durabilidade máxima especificada.
     *
     * @param maxDurability Número máximo de utilizações (deve ser positivo).
     * @throws IllegalArgumentException Se a durabilidade máxima não for positiva.
     */
    public Torch(int maxDurability) {
        super("Torch");
        if (maxDurability <= 0) {
            throw new IllegalArgumentException("A durabilidade máxima da tocha deve ser positiva: " + maxDurability);
        }
        this.maxDurability = maxDurability;
        this.durability = maxDurability;
        this.lit = false;
    }

    /**
     * Indica se a tocha está atualmente acesa.
     *
     * @return {@code true} se estiver acesa.
     */
    public boolean isLit() {
        return lit;
    }

    /**
     * Devolve a durabilidade restante da tocha.
     *
     * @return Número de utilizações restantes.
     */
    public int getDurability() {
        return durability;
    }

    /**
     * Devolve a durabilidade máxima inicial da tocha.
     *
     * @return Durabilidade máxima.
     */
    public int getMaxDurability() {
        return maxDurability;
    }

    /**
     * Alterna o estado da tocha ao interagir (tecla E).
     * Acender consome 1 ponto de durabilidade.
     */
    @Override
    public void onInteract() {
        if (lit) {
            lit = false;
            System.out.println("Tocha apagada. Durabilidade restante: " + durability + "/" + maxDurability);
            return;
        }
        if (durability <= 0) {
            System.out.println("A tocha está gasta e já não pode ser acesa.");
            return;
        }
        lit = true;
        durability--;
        System.out.println("Tocha acesa! Durabilidade restante: " + durability + "/" + maxDurability);
    }

    /**
     * Utiliza a tocha para iluminar a área em torno da personagem alvo,
     * consumindo 1 ponto de durabilidade.
     *
     * @param target Personagem que utiliza a tocha.
     * @return {@code true} se a tocha foi utilizada; {@code false} se o alvo for nulo ou a durabilidade estiver esgotada.
     */
    @Override
    public boolean use(Character target) {
        if (target == null) {
            return false;
        }
        if (durability <= 0) {
            System.out.println("Não é possível usar a tocha (durabilidade esgotada).");
            return false;
        }
        lit = true;
        durability--;
        System.out.println(target.getName() + " usou a Tocha para iluminar a área (durabilidade: "
                + durability + "/" + maxDurability + ").");
        return true;
    }

    @Override
    public boolean canUse(Character target) {
        return target != null && durability > 0;
    }

    @Override
    public String getUseDescription() {
        return "Ilumina a área circundante (consome 1 de durabilidade por utilização).";
    }

    @Override
    public String toString() {
        return getName() + " [" + (lit ? "acesa" : "apagada") + ", " + durability + "/" + maxDurability + "]";
    }
}
