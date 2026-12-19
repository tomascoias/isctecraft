package jogo.gameobject.item;

/**
 * Porta ao interagir (tecla E) roda 90 graus
 */
public class Door extends Item {

    public static final float WIDTH = 0.9f;
    public static final float HEIGHT = 1.8f;
    public static final float THICKNESS = 0.16f;

    private static final float OPEN_ANGLE = (float) (Math.PI / 2);

    private static final float SWING_SIDE = 1f;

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
        swingAroundHinge();
        System.out.println("A porta está " + (open ? "aberta" : "fechada"));
    }

    private void swingAroundHinge() {
        float half = WIDTH / 2f;
        float shiftX = open ? -half : half;
        float shiftZ = open ? SWING_SIDE * half : -SWING_SIDE * half;
        setPosition(getPosition().x + shiftX, getPosition().y, getPosition().z + shiftZ);
    }
}