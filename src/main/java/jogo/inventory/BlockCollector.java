package jogo.inventory;

import jogo.engine.BlockBreakListener;
import jogo.exceptions.GameExceptions.InventoryFullException;

/**
 * Listener responsável por adicionar ao inventário do jogador o item correspondente
 * sempre que um bloco de vóxel é partido no mundo.
 *
 * @author João Milca
 * @see BlockDrops
 * @see Inventory
 */
public class BlockCollector implements BlockBreakListener {

    private final Inventory inventory;

    /**
     * Cria um coletor de blocos ligado ao inventário especificado.
     *
     * @param inventory Inventário de destino (não pode ser nulo).
     * @throws NullPointerException Se o inventário for nulo.
     */
    public BlockCollector(Inventory inventory) {
        if (inventory == null) {
            throw new NullPointerException("O inventário não pode ser nulo.");
        }
        this.inventory = inventory;
    }

    /**
     * Processa a destruição de um bloco e adiciona o respetivo drop ao inventário.
     *
     * @param blockId Identificador do bloco partido na paleta de vóxeis.
     */
    @Override
    public void onBlockBroken(byte blockId) {
        ItemType drop = BlockDrops.dropFor(blockId);
        if (drop == null) {
            return;
        }
        try {
            inventory.add(drop, 1);
            System.out.println("+1 " + drop.getDisplayName()
                    + " (total: " + inventory.count(drop) + ")");
        } catch (InventoryFullException e) {
            System.out.println("Inventário cheio! " + e.getMessage());
        }
    }
}
