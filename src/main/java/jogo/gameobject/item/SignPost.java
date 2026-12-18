package jogo.gameobject.item;

/**
 * Placa informativa no mundo que apresenta uma mensagem ao jogador
 * quando este interage com ela (tecla E) e contabiliza o número de leituras.
 *
 * @author João Milca
 * @see Item
 */
public class SignPost extends Item {

    private final String message;
    private int readCount;

    /**
     * Cria uma placa informativa com a mensagem especificada.
     *
     * @param message Texto a exibir quando o jogador interage com a placa.
     * @throws NullPointerException Se a mensagem for nula.
     * @throws IllegalArgumentException Se a mensagem estiver em branco.
     */
    public SignPost(String message) {
        super("Sign Post");
        if (message == null) {
            throw new NullPointerException("A mensagem da placa não pode ser nula.");
        }
        if (message.isBlank()) {
            throw new IllegalArgumentException("A mensagem da placa não pode estar em branco.");
        }
        this.message = message;
        this.readCount = 0;
    }

    /**
     * Devolve o texto gravado na placa.
     *
     * @return Mensagem da placa.
     */
    public String getMessage() {
        return message;
    }

    /**
     * Devolve quantas vezes o jogador leu esta placa.
     *
     * @return Número total de leituras.
     */
    public int getReadCount() {
        return readCount;
    }

    /**
     * Exibe a mensagem da placa na consola e incrementa o contador de leituras.
     */
    @Override
    public void onInteract() {
        readCount++;
        System.out.println("[Placa #" + readCount + "] " + message);
    }

    @Override
    public String toString() {
        return getName() + " [leituras=" + readCount + "]";
    }
}
