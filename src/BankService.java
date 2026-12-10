import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** All banking logic and database work lives here. */
public class BankService {

    // ---------- 1. Create Account ----------
    public Account createAccount(String number, String name, BigDecimal initialDeposit)
            throws BankingException, SQLException {
        if (number == null || number.isBlank())
            throw new BankingException("Account number must not be empty.");
        if (name == null || name.isBlank())
            throw new BankingException("Account holder name must not be empty.");
        if (initialDeposit.compareTo(BigDecimal.ZERO) < 0)
            throw new BankingException("Initial deposit must be zero or greater.");

        try (Connection con = DatabaseConnection.getConnection()) {
            if (findAccount(con, number) != null)
                throw new BankingException("Account number already exists.");

            PreparedStatement ps = con.prepareStatement(
                "INSERT INTO accounts (account_number, account_name, balance) VALUES (?, ?, ?)");
            ps.setString(1, number);
            ps.setString(2, name.trim());
            ps.setBigDecimal(3, initialDeposit);
            ps.executeUpdate();
            return new Account(number, name.trim(), initialDeposit);
        }
    }

    // ---------- 2. Balance Inquiry ----------
    public Account getAccount(String number) throws BankingException, SQLException {
        try (Connection con = DatabaseConnection.getConnection()) {
            Account acc = findAccount(con, number);
            if (acc == null) throw new BankingException("Account " + number + " does not exist.");
            return acc;
        }
    }

    // ---------- 3. List Accounts ----------
    public List<Account> listAccounts() throws SQLException {
        List<Account> list = new ArrayList<>();
        try (Connection con = DatabaseConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(
                 "SELECT account_number, account_name, balance FROM accounts ORDER BY account_number")) {
            while (rs.next())
                list.add(new Account(rs.getString(1), rs.getString(2), rs.getBigDecimal(3)));
        }
        return list;
    }

    // ---------- 4. Deposit ----------
    /** Returns {previousBalance, newBalance}. */
    public BigDecimal[] deposit(String number, BigDecimal amount) throws BankingException, SQLException {
        checkPositive(amount);
        try (Connection con = DatabaseConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                Account acc = lockAccount(con, number);
                BigDecimal newBal = acc.getBalance().add(amount);
                updateBalance(con, number, newBal);
                insertTransaction(con, number, "DEPOSIT", amount, newBal, null);
                con.commit();
                return new BigDecimal[]{acc.getBalance(), newBal};
            } catch (BankingException | SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    // ---------- 5. Withdraw ----------
    public BigDecimal[] withdraw(String number, BigDecimal amount) throws BankingException, SQLException {
        checkPositive(amount);
        try (Connection con = DatabaseConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                Account acc = lockAccount(con, number);
                if (amount.compareTo(acc.getBalance()) > 0)
                    throw new BankingException("Insufficient balance. Current balance: "
                            + Main.peso(acc.getBalance()));
                BigDecimal newBal = acc.getBalance().subtract(amount);
                updateBalance(con, number, newBal);
                insertTransaction(con, number, "WITHDRAW", amount, newBal, null);
                con.commit();
                return new BigDecimal[]{acc.getBalance(), newBal};
            } catch (BankingException | SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    // ---------- 6. Transfer (one database transaction) ----------
    public void transfer(String from, String to, BigDecimal amount) throws BankingException, SQLException {
        if (from.equals(to))
            throw new BankingException("Source and destination accounts must be different.");
        checkPositive(amount);

        try (Connection con = DatabaseConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                // Lock in a fixed order to avoid deadlocks
                Account src, dst;
                if (from.compareTo(to) < 0) { src = lockAccount(con, from); dst = lockAccount(con, to); }
                else                        { dst = lockAccount(con, to);   src = lockAccount(con, from); }

                if (amount.compareTo(src.getBalance()) > 0)
                    throw new BankingException("Insufficient balance in source account. Current balance: "
                            + Main.peso(src.getBalance()));

                BigDecimal srcNew = src.getBalance().subtract(amount);
                BigDecimal dstNew = dst.getBalance().add(amount);
                updateBalance(con, from, srcNew);
                updateBalance(con, to, dstNew);
                insertTransaction(con, from, "TRANSFER", amount, srcNew, to);   // money out
                insertTransaction(con, to, "TRANSFER", amount, dstNew, from);   // money in
                con.commit();   // both balances + both records saved together
            } catch (BankingException | SQLException e) {
                con.rollback(); // nothing is partially updated
                throw e;
            }
        }
    }

    // ---------- 7. Transaction History ----------
    public List<Transaction> getHistory(String number) throws BankingException, SQLException {
        getAccount(number); // make sure it exists
        List<Transaction> list = new ArrayList<>();
        try (Connection con = DatabaseConnection.getConnection()) {
            PreparedStatement ps = con.prepareStatement(
                "SELECT transaction_reference, transaction_type, amount, created_at, " +
                "reference_account, balance FROM transactions WHERE account_number = ? ORDER BY id");
            ps.setString(1, number);
            ResultSet rs = ps.executeQuery();
            while (rs.next())
                list.add(new Transaction(rs.getString(1), rs.getString(2), rs.getBigDecimal(3),
                        rs.getTimestamp(4), rs.getString(5), rs.getBigDecimal(6)));
        }
        return list;
    }

    // ---------- helpers ----------
    private void checkPositive(BigDecimal amount) throws BankingException {
        if (amount.compareTo(BigDecimal.ZERO) <= 0)
            throw new BankingException("Amount must be greater than zero.");
    }

    private Account findAccount(Connection con, String number) throws SQLException {
        PreparedStatement ps = con.prepareStatement(
            "SELECT account_number, account_name, balance FROM accounts WHERE account_number = ?");
        ps.setString(1, number);
        ResultSet rs = ps.executeQuery();
        return rs.next() ? new Account(rs.getString(1), rs.getString(2), rs.getBigDecimal(3)) : null;
    }

    /** Finds the account and locks its row until commit/rollback. */
    private Account lockAccount(Connection con, String number) throws BankingException, SQLException {
        PreparedStatement ps = con.prepareStatement(
            "SELECT account_number, account_name, balance FROM accounts WHERE account_number = ? FOR UPDATE");
        ps.setString(1, number);
        ResultSet rs = ps.executeQuery();
        if (!rs.next()) throw new BankingException("Account " + number + " does not exist.");
        return new Account(rs.getString(1), rs.getString(2), rs.getBigDecimal(3));
    }

    private void updateBalance(Connection con, String number, BigDecimal newBalance) throws SQLException {
        PreparedStatement ps = con.prepareStatement("UPDATE accounts SET balance = ? WHERE account_number = ?");
        ps.setBigDecimal(1, newBalance);
        ps.setString(2, number);
        ps.executeUpdate();
    }

    /** Inserts a transaction, then sets its reference to TXN-001, TXN-002, ... based on its id. */
    private void insertTransaction(Connection con, String number, String type, BigDecimal amount,
                                   BigDecimal balanceAfter, String refAccount) throws SQLException {
        PreparedStatement ps = con.prepareStatement(
            "INSERT INTO transactions (transaction_reference, account_number, transaction_type, " +
            "amount, balance, reference_account) VALUES (?, ?, ?, ?, ?, ?)",
            Statement.RETURN_GENERATED_KEYS);
        ps.setString(1, "TMP-" + System.nanoTime());
        ps.setString(2, number);
        ps.setString(3, type);
        ps.setBigDecimal(4, amount);
        ps.setBigDecimal(5, balanceAfter);
        ps.setString(6, refAccount);
        ps.executeUpdate();

        ResultSet keys = ps.getGeneratedKeys();
        keys.next();
        PreparedStatement up = con.prepareStatement("UPDATE transactions SET transaction_reference = ? WHERE id = ?");
        up.setString(1, String.format("TXN-%03d", keys.getInt(1)));
        up.setInt(2, keys.getInt(1));
        up.executeUpdate();
    }
}
