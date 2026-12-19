package jogo.gameobject.item;

import jogo.engine.HudNotifier;
import jogo.gameobject.GameObject;
import jogo.gameobject.Interactable;

public abstract class Item extends GameObject implements Interactable {

    private HudNotifier hudNotifier;

    protected Item(String name) {
        super(name);
    }

    public void setHudNotifier(HudNotifier hudNotifier) {
        this.hudNotifier = hudNotifier;
    }

    // Sem notificacao, aparece na consola
    protected void notifyPlayer(String message) {
        System.out.println(message);
        if (hudNotifier != null) {
            hudNotifier.showMessage(message);
        }
    }

    @Override
    public void onInteract() {}
}
