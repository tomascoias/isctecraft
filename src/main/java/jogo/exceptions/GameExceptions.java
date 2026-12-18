package jogo.exceptions;

/**
 * Agrupa as exceções verificadas específicas do domínio do jogo
 * (inventário e sistema de crafting).
 *
 * @author João Milca
 */
public final class GameExceptions {

    private GameExceptions() {}

    /* ################ INVENTORY Exceptions ################ */

    /**
     * Exceção base para erros relacionados com operações no inventário.
     */
    public static class InventoryException extends Exception {
        /**
         * Cria uma exceção de inventário com mensagem descritiva.
         *
         * @param message Descrição do erro ocorrido.
         */
        public InventoryException(String message) {
            super(message);
        }
    }

    /**
     * Lançada quando os itens a adicionar excedem a capacidade disponível do inventário.
     */
    public static class InventoryFullException extends InventoryException {
        /**
         * Cria uma exceção indicando falta de espaço no inventário.
         *
         * @param message Descrição do erro.
         */
        public InventoryFullException(String message) {
            super(message);
        }
    }

    /**
     * Lançada quando se tenta remover mais unidades de um item do que as existentes.
     */
    public static class NotEnoughItemsException extends InventoryException {
        /**
         * Cria uma exceção indicando quantidade insuficiente de itens.
         *
         * @param message Descrição do erro.
         */
        public NotEnoughItemsException(String message) {
            super(message);
        }
    }

    /**
     * Lançada quando se tenta aceder a um índice de slot inválido ou fora dos limites.
     */
    public static class InvalidSlotException extends InventoryException {
        /**
         * Cria uma exceção indicando índice de slot inválido.
         *
         * @param message Descrição do erro.
         */
        public InvalidSlotException(String message) {
            super(message);
        }
    }

    /* ################ CRAFTING Exceptions ################ */

    /**
     * Exceção base para erros do sistema de crafting.
     */
    public static class CraftingException extends Exception {
        /**
         * Cria uma exceção de crafting com mensagem descritiva.
         *
         * @param message Descrição do erro ocorrido.
         */
        public CraftingException(String message) {
            super(message);
        }
    }

    /**
     * Lançada quando não existe receita registada para o item solicitado.
     */
    public static class UnknownRecipeException extends CraftingException {
        /**
         * Cria uma exceção indicando receita desconhecida.
         *
         * @param message Descrição do erro.
         */
        public UnknownRecipeException(String message) {
            super(message);
        }
    }

    /**
     * Lançada quando o jogador não possui todos os ingredientes necessários para fabricar uma receita.
     */
    public static class MissingIngredientsException extends CraftingException {
        /**
         * Cria uma exceção indicando ingredientes em falta.
         *
         * @param message Descrição do erro.
         */
        public MissingIngredientsException(String message) {
            super(message);
        }
    }
}
