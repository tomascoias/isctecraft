package jogo.inventory;

import jogo.voxel.VoxelPalette;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Tabela utilitária que associa cada identificador de bloco de vóxel
 * ao respetivo {@link ItemType} recolhido pelo jogador.
 *
 * @author João Milca
 * @see VoxelPalette
 * @see BlockCollector
 */
public final class BlockDrops {

    private static final Map<Byte, ItemType> DROPS = new HashMap<>();

    static {
        DROPS.put(VoxelPalette.DIRT_ID, ItemType.DIRT);
        DROPS.put(VoxelPalette.GRASS_ID, ItemType.DIRT);
        DROPS.put(VoxelPalette.WOOD_ID, ItemType.WOOD);
        DROPS.put(VoxelPalette.STONE_ID, ItemType.STONE);
    }

    private BlockDrops() {}

    /**
     * Devolve o tipo de item obtido ao partir o bloco especificado.
     *
     * @param blockId Identificador do bloco na {@link VoxelPalette}.
     * @return {@link ItemType} correspondente, ou {@code null} se o bloco não largar itens.
     */
    public static ItemType dropFor(byte blockId) {
        return DROPS.get(blockId);
    }

    /**
     * Devolve uma vista não modificável de todos os mapeamentos bloco → item.
     *
     * @return Mapa imutável de drops configurados.
     */
    public static Map<Byte, ItemType> getAllDrops() {
        return Collections.unmodifiableMap(DROPS);
    }
}
