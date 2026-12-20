package jogo.persistence;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testes unitarios para o gestor de highscores e save/load basico.
 */
public class HighscoreManagerTest {

    private final File tempHighscores = new File("build/tmp/test_highscores.txt");
    private final File tempSaveDir = new File("build/tmp/test_saves");

    @AfterEach
    public void cleanup() {
        if (tempHighscores.exists()) {
            tempHighscores.delete();
        }
        File slot = new File(tempSaveDir, "slot1.save");
        if (slot.exists()) {
            slot.delete();
        }
        if (tempSaveDir.exists()) {
            tempSaveDir.delete();
        }
    }

    @Test
    public void testAddAndOrderEntries() throws PersistenceException {
        HighscoreManager manager = new HighscoreManager(tempHighscores.getPath(), 3);
        manager.addEntry(new HighscoreEntry("Ana", 100, 10, 1));
        manager.addEntry(new HighscoreEntry("Bruno", 350, 40, 5));
        manager.addEntry(new HighscoreEntry("Carla", 200, 25, 2));

        List<HighscoreEntry> top = manager.getTopEntries();
        assertEquals(3, top.size());
        assertEquals("Bruno", top.get(0).getPlayerName());
        assertTrue(top.get(0).getScore() >= top.get(1).getScore());
    }

    @Test
    public void testSaveAndLoadRoundTrip() throws PersistenceException {
        SaveGameManager saveManager = new SaveGameManager(tempSaveDir.getPath());

        SaveGameData data = new SaveGameData();
        data.setSeed(12345L);
        data.setPlayerHealth(85);
        data.setEnemiesDefeated(2);
        data.setPlayerX(10.5f);
        data.setPlayerY(12.0f);
        data.setPlayerZ(-4.25f);
        data.putInventoryItem("WOOD", 6);
        data.putBlockChange(1, 8, 2, 0);

        saveManager.saveGame("slot1", data);
        SaveGameData loaded = saveManager.loadGame("slot1");

        assertEquals(12345L, loaded.getSeed());
        assertEquals(85, loaded.getPlayerHealth());
        assertEquals(2, loaded.getEnemiesDefeated());
        assertEquals(6, loaded.getInventoryItems().get("WOOD"));
        assertEquals(0, loaded.getBlockChanges().get("1,8,2"));
    }
}