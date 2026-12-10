/** Thrown for validation problems (bad input, account not found, etc.). */
public class BankingException extends Exception {
    public BankingException(String message) { super(message); }
}
