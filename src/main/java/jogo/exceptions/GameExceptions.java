package jogo.exceptions;

/** Agrupa todas as exceções do inventário num único ficheiro. */
public class GameExceptions {

    private GameExceptions() {}

    /** Erro genérico do inventário; as outras herdam desta. */
    public static class InventoryException extends Exception {
        public InventoryException(String message) {
            super(message);
        }
    }

    /** Lançada quando os itens não cabem no inventário. */
    public static class InventoryFullException extends InventoryException {
        public InventoryFullException(String message) {
            super(message);
        }
    }

    /** Lançada quando se tenta remover mais itens do que os existentes. */
    public static class NotEnoughItemsException extends InventoryException {
        public NotEnoughItemsException(String message) {
            super(message);
        }
    }
}