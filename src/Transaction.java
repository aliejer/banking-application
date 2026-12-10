import java.math.BigDecimal;
import java.sql.Timestamp;

/** Represents one row of the transactions table. */
public class Transaction {
    private final String reference;
    private final String type;
    private final BigDecimal amount;
    private final Timestamp date;
    private final String referenceAccount;
    private final BigDecimal balanceAfter;

    public Transaction(String reference, String type, BigDecimal amount,
                       Timestamp date, String referenceAccount, BigDecimal balanceAfter) {
        this.reference = reference;
        this.type = type;
        this.amount = amount;
        this.date = date;
        this.referenceAccount = referenceAccount;
        this.balanceAfter = balanceAfter;
    }

    public String getReference()        { return reference; }
    public String getType()             { return type; }
    public BigDecimal getAmount()       { return amount; }
    public Timestamp getDate()          { return date; }
    public String getReferenceAccount() { return referenceAccount; }
    public BigDecimal getBalanceAfter() { return balanceAfter; }
}
