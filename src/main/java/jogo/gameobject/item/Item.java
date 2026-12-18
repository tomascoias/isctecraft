package jogo.gameobject.item;

import jogo.gameobject.GameObject;
import jogo.gameobject.Interactable;

public abstract class Item extends GameObject implements Interactable {

    protected Item(String name) {
        super(name);
    }

    @Override
    public void onInteract() {}
}
