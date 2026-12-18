package jogo.inventory;

import jogo.engine.BlockBreakListener;
import jogo.exceptions.GameExceptions;

public class BlockCollector implements BlockBreakListener {

    private final Inventory inventory;

    public BlockCollector(Inventory inventory){
        this.inventory = inventory;
    }

    @Override
    public void onBlockBroken(byte blockId) {
        ItemType drop = BlockDrops.dropFor(blockId);
        if(drop == null){
            return;
        }
        try {
            inventory.add(drop, 1);
            System.out.println("+1 "+drop.getDisplayName()+" (total: "+ inventory.count(drop) + " )");
        }catch (GameExceptions.InventoryFullException e){
            System.out.println("Inventário cheio! " + e.getMessage());
        }
    }
}
