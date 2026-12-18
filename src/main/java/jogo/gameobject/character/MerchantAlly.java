package jogo.gameobject.character;

import jogo.exceptions.GameExceptions.InventoryException;
import jogo.exceptions.GameExceptions.InventoryFullException;
import jogo.framework.math.Vec3;
import jogo.inventory.Inventory;
import jogo.inventory.ItemType;

/**
 * Aliado Mercador: patrulha calmamente junto à sua zona base (PATROL),
 * para e vira-se para o jogador quando este se aproxima (IDLE) e realiza trocas de itens ao interagir (tecla E).
 */
public class MerchantAlly extends AllyNPC {

    public static final ItemType REQUIRED_ITEM = ItemType.WOOD;
    public static final int REQUIRED_AMOUNT = 2;
    public static final ItemType REWARD_ITEM = ItemType.MUSHROOM_SOUP;
    public static final int REWARD_AMOUNT = 1;

    private static final float PATROL_RADIUS = 3.0f;
    private static final float TALK_DISTANCE = 4.0f;

    private final Inventory playerInventory;
    private boolean movingRight = true;
    private int dialogueIndex = 0;

    private static final String[] TIPS = {
            "Traz-me 2x Madeira e troco-te por 1x Sopa de Cogumelos (usa H para beber)!",
            "Cuidado com o Zombie e o Esqueleto ao fundo da clareira.",
            "Podes carregar em E perto de um inimigo para o atacar!"
    };

    /**
     * Cria um Mercador capaz de trocar itens com o inventário do jogador.
     *
     * @param playerInventory inventário do jogador (pode ser {@code null} em modo só diálogo)
     */
    public MerchantAlly(Inventory playerInventory) {
        this("Mercador", playerInventory);
    }

    /**
     * Cria um Mercador com nome personalizado.
     *
     * @param name            nome do mercador
     * @param playerInventory inventário do jogador
     */
    public MerchantAlly(String name, Inventory playerInventory) {
        super(name, 100, 1.5f, 8.0f);
        this.playerInventory = playerInventory;
        this.state = AIState.PATROL;
    }

    @Override
    protected void executeAI(Player player, float tpf) {
        if (player != null && player.isAlive() && distanceXZ(player) <= TALK_DISTANCE) {
            setState(AIState.IDLE);
            faceTowards(player.getPosition());
            return;
        }

        setState(AIState.PATROL);
        float targetX = homePosition.x + (movingRight ? PATROL_RADIUS : -PATROL_RADIUS);
        Vec3 patrolTarget = new Vec3(targetX, position.y, homePosition.z);
        moveTowards(patrolTarget, moveSpeed, tpf);

        if (Math.abs(position.x - targetX) < 0.2f) {
            movingRight = !movingRight;
        }
    }

    /**
     * Executa a troca de {@value #REQUIRED_AMOUNT}x Madeira por {@value #REWARD_AMOUNT}x Sopa de Cogumelos.
     * Caso o inventário esteja cheio, repõe os itens removidos (rollback) para não perder recursos do jogador.
     *
     * @throws NpcTradeException se não for possível concluir a troca (jogador morto, itens insuficientes ou inventário cheio)
     */
    public void trade() throws NpcTradeException {
        if (!isAlive()) {
            throw new NpcTradeException("O mercador não está disponível para trocar.");
        }
        if (lastKnownPlayer != null && !lastKnownPlayer.isAlive()) {
            throw new NpcTradeException("Não podes fazer trocas enquanto estás derrotado.");
        }
        if (playerInventory == null) {
            throw new NpcTradeException("Inventário indisponível para efetuar a troca.");
        }
        if (playerInventory.count(REQUIRED_ITEM) < REQUIRED_AMOUNT) {
            throw new NpcTradeException("Precisas de " + REQUIRED_AMOUNT + "x "
                    + REQUIRED_ITEM.getDisplayName() + " para fazer a troca.");
        }

        try {
            playerInventory.remove(REQUIRED_ITEM, REQUIRED_AMOUNT);
            try {
                playerInventory.add(REWARD_ITEM, REWARD_AMOUNT);
            } catch (InventoryFullException e) {
                playerInventory.add(REQUIRED_ITEM, REQUIRED_AMOUNT);
                throw new NpcTradeException("O teu inventário está cheio! Liberta espaço para a troca.", e);
            }
        } catch (InventoryException e) {
            throw new NpcTradeException("Não foi possível concluir a troca: " + e.getMessage(), e);
        }
    }

    @Override
    public void onInteract() {
        if (!isAlive()) {
            return;
        }
        if (lastKnownPlayer != null && !lastKnownPlayer.isAlive()) {
            notifyHud(getName() + ": Renasce primeiro (tecla R) para negociarmos!");
            return;
        }
        if (lastKnownPlayer != null) {
            faceTowards(lastKnownPlayer.getPosition());
        }
        if (playerInventory == null || playerInventory.count(REQUIRED_ITEM) < REQUIRED_AMOUNT) {
            speakTip();
            return;
        }

        try {
            trade();
            notifyHud(getName() + ": Troca feita! -" + REQUIRED_AMOUNT + "x " + REQUIRED_ITEM.getDisplayName()
                    + " -> +" + REWARD_AMOUNT + "x " + REWARD_ITEM.getDisplayName() + " (carrega em H para curar).");
        } catch (NpcTradeException e) {
            notifyHud(getName() + ": " + e.getMessage());
        }
    }

    private void speakTip() {
        String tip = TIPS[dialogueIndex % TIPS.length];
        dialogueIndex++;
        notifyHud(getName() + ": " + tip);
    }
}
