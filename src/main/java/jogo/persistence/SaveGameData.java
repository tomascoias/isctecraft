package jogo.persistence;

import java.util.HashMap;
import java.util.Map;

/**
 * Modelo neutro do estado essencial do jogo para Save/Load.
 *
 * @author Alexandre Silva
 */
public class SaveGameData {

    private long seed;
    private int playerHealth;
    private int enemiesDefeated;
    private float playerX;
    private float playerY;
    private float playerZ;
    private Map<String, Integer> inventoryItems;
    private Map<String, Integer> blockChanges;

    public SaveGameData() {
        this.inventoryItems = new HashMap<String, Integer>();
        this.blockChanges = new HashMap<String, Integer>();
    }

    public long getSeed() {
        return seed;
    }

    public void setSeed(long seed) {
        this.seed = seed;
    }

    public int getPlayerHealth() {
        return playerHealth;
    }

    public void setPlayerHealth(int playerHealth) {
        this.playerHealth = playerHealth;
    }

    public int getEnemiesDefeated() {
        return enemiesDefeated;
    }

    public void setEnemiesDefeated(int enemiesDefeated) {
        this.enemiesDefeated = enemiesDefeated;
    }

    public float getPlayerX() {
        return playerX;
    }

    public void setPlayerX(float playerX) {
        this.playerX = playerX;
    }

    public float getPlayerY() {
        return playerY;
    }

    public void setPlayerY(float playerY) {
        this.playerY = playerY;
    }

    public float getPlayerZ() {
        return playerZ;
    }

    public void setPlayerZ(float playerZ) {
        this.playerZ = playerZ;
    }

    public Map<String, Integer> getInventoryItems() {
        return inventoryItems;
    }

    public Map<String, Integer> getBlockChanges() {
        return blockChanges;
    }

    public void putInventoryItem(String itemName, int quantity) {
        inventoryItems.put(itemName, quantity);
    }

    public void putBlockChange(int x, int y, int z, int blockId) {
        blockChanges.put(x + "," + y + "," + z, blockId);
    }

    public void putBlockChange(String coordsKey, int blockId) {
        blockChanges.put(coordsKey, blockId);
    }
}