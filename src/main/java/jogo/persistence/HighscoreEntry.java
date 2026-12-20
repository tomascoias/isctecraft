package jogo.persistence;

/**
 * Representa uma entrada na tabela de highscores.
 *
 * @author Alexandre Silva
 */
public class HighscoreEntry implements Comparable<HighscoreEntry> {

    private String playerName;
    private int score;
    private int blocksCollected;
    private int enemiesDefeated;

    /**
     * Cria uma entrada de highscore.
     *
     * @param playerName nome do jogador
     * @param score pontuacao total
     * @param blocksCollected blocos recolhidos
     * @param enemiesDefeated inimigos derrotados
     */
    public HighscoreEntry(String playerName, int score, int blocksCollected, int enemiesDefeated) {
        this.playerName = playerName;
        this.score = score;
        this.blocksCollected = blocksCollected;
        this.enemiesDefeated = enemiesDefeated;
    }

    public String getPlayerName() {
        return playerName;
    }

    public int getScore() {
        return score;
    }

    public int getBlocksCollected() {
        return blocksCollected;
    }

    public int getEnemiesDefeated() {
        return enemiesDefeated;
    }

    @Override
    public int compareTo(HighscoreEntry other) {
        if (other.score != this.score) {
            return other.score - this.score; // maior pontuacao primeiro
        }
        return this.playerName.compareTo(other.playerName);
    }

    @Override
    public String toString() {
        return playerName + " - " + score + " pts (blocos: " + blocksCollected
                + ", inimigos: " + enemiesDefeated + ")";
    }
}