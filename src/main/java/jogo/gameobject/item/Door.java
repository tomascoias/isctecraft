package jogo.gameobject.item;

/**
 * Porta ao interagir (tecla E) roda 90 graus
 */
public class Door extends Item {

    public static final float WIDTH = 0.9f;
    public static final float HEIGHT = 1.8f;
    public static final float THICKNESS = 0.16f;
    private float yaw = 0f;   // rotação à volta do eixo vertical para a porta

    private static final float OPEN_ANGLE = (float) (Math.PI / 2);

    private static final float SWING_SIDE = 1f;
    static final float HINGE_SIDE = -1f;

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

    public float getYaw() {
        return open ? SWING_SIDE * HINGE_SIDE * OPEN_ANGLE : 0f;
    }

    public void setYaw(float degrees) {
        this.yaw = degrees;
    }

    private void swingAroundHinge() {
        float half = WIDTH / 2f;
        float direction = open ? 1f : -1f;
        setPosition(getPosition().x + direction * HINGE_SIDE * half,
                getPosition().y,
                getPosition().z + direction * SWING_SIDE * half);
    }
}