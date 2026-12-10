import java.math.BigDecimal;

/** Represents one row of the accounts table. */
public class Account {
    private final String accountNumber;
    private final String accountName;
    private final BigDecimal balance;

    public Account(String accountNumber, String accountName, BigDecimal balance) {
        this.accountNumber = accountNumber;
        this.accountName = accountName;
        this.balance = balance;
    }

    public String getAccountNumber() { return accountNumber; }
    public String getAccountName()   { return accountName; }
    public BigDecimal getBalance()   { return balance; }
}
