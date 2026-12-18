package jogo.gameobject.character;

import jogo.gameobject.GameObject;

import java.util.Comparator;

/**
 * Comparador externo ({@link Comparator}) que ordena NPCs por distância crescente (plano XZ)
 * relativamente a um objeto de referência (tipicamente o {@link Player}).
 */
public class NpcDistanceComparator implements Comparator<NPC> {

    private final GameObject reference;

    /**
     * Cria um comparador de distância em relação ao objeto de referência.
     *
     * @param reference objeto a partir do qual se mede a distância
     * @throws IllegalArgumentException se {@code reference} for nulo
     */
    public NpcDistanceComparator(GameObject reference) {
        if (reference == null) {
            throw new IllegalArgumentException("O objeto de referência não pode ser nulo.");
        }
        this.reference = reference;
    }

    @Override
    public int compare(NPC a, NPC b) {
        if (a == null || b == null) {
            throw new IllegalArgumentException("Não é possível comparar NPCs nulos.");
        }
        double distA = a.distanceXZ(reference);
        double distB = b.distanceXZ(reference);
        int cmp = Double.compare(distA, distB);
        if (cmp != 0) {
            return cmp;
        }
        return a.getName().compareToIgnoreCase(b.getName());
    }
}
