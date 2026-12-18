package jogo.gameobject.item;

/** Placa com uma mensagem: ao interagir (E) mostra o texto ao jogador. */
public class Sign extends Item {

    private final String message;

    /** @throws IllegalArgumentException se a mensagem for vazia */
    public Sign(String message) {
        super("Sign");
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("A placa precisa de uma mensagem");
        }
        this.message = message;
    }

    public String getMessage() {
        return message;
    }

    @Override
    public void onInteract() {
        System.out.println("Placa: " + message);
    }
}