package jogo.persistence;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.PrintWriter;
import java.util.Map;
import java.util.Scanner;

/**
 * Responsavel por gravar e carregar o estado do jogo em ficheiro de texto.
 *
 * @author Alexandre Silva
 */
public class SaveGameManager {

    private File saveDirectory;

    public SaveGameManager(String directoryPath) {
        this.saveDirectory = new File(directoryPath);
    }

    public void saveGame(String slotName, SaveGameData data) throws PersistenceException {
        if (slotName == null || slotName.trim().isEmpty() || data == null) {
            throw new PersistenceException("Parametros de save invalidos.");
        }
        if (!saveDirectory.exists()) {
            saveDirectory.mkdirs();
        }

        File file = getSlotFile(slotName);
        try (PrintWriter writer = new PrintWriter(file)) {
            writer.println("seed=" + data.getSeed());
            writer.println("health=" + data.getPlayerHealth());
            writer.println("enemies=" + data.getEnemiesDefeated());
            writer.println("player=" + data.getPlayerX() + "," + data.getPlayerY() + "," + data.getPlayerZ());

            for (Map.Entry<String, Integer> entry : data.getInventoryItems().entrySet()) {
                writer.println("item=" + entry.getKey() + ":" + entry.getValue());
            }

            for (Map.Entry<String, Integer> entry : data.getBlockChanges().entrySet()) {
                writer.println("block=" + entry.getKey() + ":" + entry.getValue());
            }
        } catch (FileNotFoundException e) {
            throw new PersistenceException("Erro ao gravar save no slot " + slotName, e);
        }
    }

    public SaveGameData loadGame(String slotName) throws PersistenceException {
        File file = getSlotFile(slotName);
        if (!file.exists()) {
            throw new PersistenceException("Save nao encontrado: " + file.getPath());
        }

        SaveGameData data = new SaveGameData();
        try (Scanner scanner = new Scanner(file)) {
            int lineNum = 0;
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine().trim();
                lineNum++;
                if (line.isEmpty()) {
                    continue;
                }
                parseLine(line, lineNum, data);
            }
        } catch (FileNotFoundException e) {
            throw new PersistenceException("Erro ao abrir save: " + file.getPath(), e);
        }
        return data;
    }

    private void parseLine(String line, int lineNum, SaveGameData data) throws PersistenceException {
        try {
            if (line.startsWith("seed=")) {
                data.setSeed(Long.parseLong(line.substring(5).trim()));
            } else if (line.startsWith("health=")) {
                data.setPlayerHealth(Integer.parseInt(line.substring(7).trim()));
            } else if (line.startsWith("enemies=")) {
                data.setEnemiesDefeated(Integer.parseInt(line.substring(8).trim()));
            } else if (line.startsWith("player=")) {
                String[] coords = line.substring(7).split(",");
                if (coords.length != 3) {
                    throw new PersistenceException("Coordenadas invalidas na linha " + lineNum);
                }
                data.setPlayerX(Float.parseFloat(coords[0].trim()));
                data.setPlayerY(Float.parseFloat(coords[1].trim()));
                data.setPlayerZ(Float.parseFloat(coords[2].trim()));
            } else if (line.startsWith("item=")) {
                String[] parts = line.substring(5).split(":");
                if (parts.length != 2) {
                    throw new PersistenceException("Item invalido na linha " + lineNum);
                }
                data.putInventoryItem(parts[0].trim(), Integer.parseInt(parts[1].trim()));
            } else if (line.startsWith("block=")) {
                String[] parts = line.substring(6).split(":");
                if (parts.length != 2) {
                    throw new PersistenceException("Bloco invalido na linha " + lineNum);
                }
                String[] coords = parts[0].trim().split(",");
                if (coords.length != 3) {
                    throw new PersistenceException("Coordenadas de bloco invalidas na linha " + lineNum);
                }
                Integer.parseInt(coords[0].trim());
                Integer.parseInt(coords[1].trim());
                Integer.parseInt(coords[2].trim());
                int blockId = Integer.parseInt(parts[1].trim());
                data.putBlockChange(parts[0].trim(), blockId);
            } else {
                throw new PersistenceException("Linha desconhecida no save (" + lineNum + "): " + line);
            }
        } catch (NumberFormatException e) {
            throw new PersistenceException("Valor numerico invalido na linha " + lineNum, e);
        }
    }

    private File getSlotFile(String slotName) {
        return new File(saveDirectory, slotName + ".save");
    }
}