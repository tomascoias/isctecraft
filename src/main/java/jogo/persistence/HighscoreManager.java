package jogo.persistence;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.Scanner;

/**
 * Gere a tabela de highscores atraves de uma fila de prioridade
 * e persiste os resultados em ficheiro de texto.
 *
 * @author Alexandre Silva
 */
public class HighscoreManager {

    private File file;
    private int maxEntries;
    private Queue<HighscoreEntry> queue;

    /**
     * Cria um gestor de highscores.
     *
     * @param filePath caminho do ficheiro de highscores
     * @param maxEntries numero maximo de entradas a guardar
     */
    public HighscoreManager(String filePath, int maxEntries) {
        this.file = new File(filePath);
        this.maxEntries = maxEntries;
        this.queue = new PriorityQueue<HighscoreEntry>();
    }

    /**
     * Adiciona uma nova entrada a fila e guarda no ficheiro.
     *
     * @param entry entrada a registar
     * @throws PersistenceException se falhar a escrita
     */
    public void addEntry(HighscoreEntry entry) throws PersistenceException {
        if (entry == null) {
            throw new PersistenceException("Entrada de highscore invalida.");
        }
        queue.add(entry);
        trimQueue();
        save();
    }

    private void trimQueue() {
        while (queue.size() > maxEntries) {
            // Remove o elemento de menor prioridade copiando para lista auxiliar
            List<HighscoreEntry> ordered = getTopEntries();
            queue.clear();
            for (int i = 0; i < maxEntries && i < ordered.size(); i++) {
                queue.add(ordered.get(i));
            }
            break;
        }
    }

    /**
     * Devolve as entradas ordenadas sem destruir a fila original.
     *
     * @return lista ordenada de highscores
     */
    public List<HighscoreEntry> getTopEntries() {
        PriorityQueue<HighscoreEntry> copy = new PriorityQueue<HighscoreEntry>(queue);
        List<HighscoreEntry> result = new ArrayList<HighscoreEntry>();
        int count = 0;
        while (!copy.isEmpty() && count < maxEntries) {
            result.add(copy.poll());
            count++;
        }
        return result;
    }

    /**
     * Grava a fila de highscores em disco.
     *
     * @throws PersistenceException se nao for possivel escrever
     */
    public void save() throws PersistenceException {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }

        List<HighscoreEntry> entries = getTopEntries();
        try (PrintWriter writer = new PrintWriter(file)) {
            for (HighscoreEntry entry : entries) {
                writer.println(entry.getPlayerName() + ";" + entry.getScore() + ";"
                        + entry.getBlocksCollected() + ";" + entry.getEnemiesDefeated());
            }
        } catch (FileNotFoundException e) {
            throw new PersistenceException("Nao foi possivel gravar highscores em " + file.getPath(), e);
        }
    }

    /**
     * Carrega os highscores do ficheiro. Se o ficheiro nao existir,
     * mantem a fila vazia sem rebentar.
     *
     * @throws PersistenceException se alguma linha estiver corrompida
     */
    public void load() throws PersistenceException {
        queue.clear();
        if (!file.exists()) {
            return;
        }

        try (Scanner scanner = new Scanner(file)) {
            int lineNumber = 0;
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine().trim();
                lineNumber++;
                if (line.isEmpty()) {
                    continue;
                }
                String[] parts = line.split(";");
                if (parts.length != 4) {
                    throw new PersistenceException("Ficheiro de highscores corrompido na linha " + lineNumber);
                }
                try {
                    String name = parts[0].trim();
                    int score = Integer.parseInt(parts[1].trim());
                    int blocks = Integer.parseInt(parts[2].trim());
                    int enemies = Integer.parseInt(parts[3].trim());
                    queue.add(new HighscoreEntry(name, score, blocks, enemies));
                } catch (NumberFormatException e) {
                    throw new PersistenceException("Numero invalido nos highscores na linha " + lineNumber, e);
                }
            }
        } catch (FileNotFoundException e) {
            throw new PersistenceException("Ficheiro de highscores nao encontrado.", e);
        }
    }
}