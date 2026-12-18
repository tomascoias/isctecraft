package jogo.engine;

/**
 * Interface neutra em relação ao motor para enviar mensagens de feedback para o HUD.
 * Permite que a camada de domínio (como os NPCs) comunique com a interface sem importar classes do jMonkeyEngine.
 */
public interface HudNotifier {

    /**
     * Apresenta uma mensagem temporária no ecrã do jogador.
     *
     * @param message texto a exibir no HUD
     */
    void showMessage(String message);
}
