package jogo.gameobject.item;

/**
 * Porta de correr: ao interagir (E) alterna entre aberta e fechada,
 * Desliza para o lado quando abre
 */
public class Door extends Item {

    private static final float SLIDE_DISTANCE = 1f;

    private boolean open = false;

    public Door() {
        super("Door");
    }

    public boolean isOpen() {
        return open;
    }

    @Override
    public void onInteract() {
        open = !open;
        float direction = open ? 1f : -1f;
        setPosition(getPosition().x + direction * SLIDE_DISTANCE, getPosition().y, getPosition().z);
        System.out.println("A porta está " + (open ? "aberta" : "fechada"));
    }
}