package jogo.exceptions;

/** Agrupa todas as exceções do inventário num único ficheiro. */
public class GameExceptions {

    private GameExceptions() {}

    /** ################ INVENTORY Exceptions ################ */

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


    /** ################ CRAFTING Exceptions ################ */

    /** Erro generico do crafting */
    public static class CraftingException extends Exception {
        public CraftingException(String message){
            super(message);
        }
    }

    /** Lancada quando nao existe a receita*/
    public static class UnknownRecipeException  extends CraftingException {
        public UnknownRecipeException(String message){
            super(message);
        }
    }

    /** Lancada quando o jogador nao tem todos os itens da receita*/
    public static class MissingIngredientsException extends CraftingException {
        public MissingIngredientsException(String message){
            super(message);
        }
    }
}