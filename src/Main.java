import java.io.PrintStream;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.util.List;
import java.util.Scanner;

public class Main {
    private static final Scanner sc = new Scanner(System.in);
    private static final BankService bank = new BankService();

    public static void main(String[] args) throws Exception {
        System.setOut(new PrintStream(System.out, true, "UTF-8")); // so the peso sign shows
        int choice;
        do {
            printMenu();
            choice = readInt();
            System.out.println();
            try {
                switch (choice) {
                    case 1 -> createAccount();
                    case 2 -> balanceInquiry();
                    case 3 -> listAccounts();
                    case 4 -> deposit();
                    case 5 -> withdraw();
                    case 6 -> transfer();
                    case 7 -> history();
                    case 0 -> System.out.println("Thank you for using the Banking Application!");
                    default -> System.out.println("Invalid choice. Please try again.");
                }
            } catch (BankingException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (SQLException e) {
                System.out.println("Database error: " + e.getMessage()
                        + "\n(Is XAMPP MySQL running and banking_db imported?)");
            }
        } while (choice != 0);
    }

    static void printMenu() {
        System.out.println("\n====================================");
        System.out.println("         BANKING APPLICATION");
        System.out.println("====================================\n");
        System.out.println("1. Create Account");
        System.out.println("2. Balance Inquiry");
        System.out.println("3. List Accounts");
        System.out.println("4. Deposit");
        System.out.println("5. Withdraw");
        System.out.println("6. Transfer");
        System.out.println("7. Transaction History");
        System.out.println("0. Exit\n");
        System.out.print("Enter your choice: ");
    }

    static void createAccount() throws BankingException, SQLException {
        String number = ask("Account Number: ");
        String name = ask("Account Name: ");
        BigDecimal deposit = askAmount("Initial Deposit: ");
        Account a = bank.createAccount(number, name, deposit);
        System.out.println("\nAccount Number: " + a.getAccountNumber());
        System.out.println("Account Name: " + a.getAccountName());
        System.out.println("Initial Deposit: " + peso(a.getBalance()));
        System.out.println("\nAccount created successfully!");
    }

    static void balanceInquiry() throws BankingException, SQLException {
        Account a = bank.getAccount(ask("Account Number: "));
        System.out.println("\nAccount Number: " + a.getAccountNumber());
        System.out.println("Account Holder: " + a.getAccountName());
        System.out.println("Current Balance: " + peso(a.getBalance()));
    }

    static void listAccounts() throws SQLException {
        List<Account> list = bank.listAccounts();
        if (list.isEmpty()) { System.out.println("No accounts registered yet."); return; }
        System.out.printf("%-15s %-25s %s%n", "Account No.", "Account Holder", "Balance");
        System.out.println("-".repeat(55));
        for (Account a : list)
            System.out.printf("%-15s %-25s %s%n", a.getAccountNumber(), a.getAccountName(), peso(a.getBalance()));
        System.out.println("-".repeat(55));
        System.out.println("Total Accounts: " + list.size());
    }

    static void deposit() throws BankingException, SQLException {
        String number = ask("Account Number: ");
        BigDecimal amt = askAmount("Deposit Amount: ");
        BigDecimal[] r = bank.deposit(number, amt);
        System.out.println("\nPrevious Balance: " + peso(r[0]));
        System.out.println("Deposit Amount: " + peso(amt));
        System.out.println("New Balance: " + peso(r[1]));
        System.out.println("\nDeposit successful!");
    }

    static void withdraw() throws BankingException, SQLException {
        String number = ask("Account Number: ");
        BigDecimal amt = askAmount("Withdrawal Amount: ");
        BigDecimal[] r = bank.withdraw(number, amt);
        System.out.println("\nPrevious Balance: " + peso(r[0]));
        System.out.println("Withdrawal Amount: " + peso(amt));
        System.out.println("New Balance: " + peso(r[1]));
        System.out.println("\nWithdrawal successful!");
    }

    static void transfer() throws BankingException, SQLException {
        String from = ask("From Account: ");
        String to = ask("To Account: ");
        BigDecimal amt = askAmount("Amount: ");
        bank.transfer(from, to, amt);
        System.out.println("\nFrom Account: " + from);
        System.out.println("To Account: " + to);
        System.out.println("Amount: " + peso(amt));
        System.out.println("\nTransfer successful!");
    }

    static void history() throws BankingException, SQLException {
        List<Transaction> list = bank.getHistory(ask("Account Number: "));
        if (list.isEmpty()) { System.out.println("No transactions for this account."); return; }
        System.out.printf("%-9s %-9s %-14s %-20s %-12s %s%n",
                "Ref", "Type", "Amount", "Date", "Ref Account", "Balance After");
        System.out.println("-".repeat(85));
        for (Transaction t : list) {
            String ref = t.getReferenceAccount() == null ? "-" : t.getReferenceAccount();
            String date = t.getDate().toString().substring(0, 19);
            System.out.printf("%-9s %-9s %-14s %-20s %-12s %s%n", t.getReference(), t.getType(),
                    peso(t.getAmount()), date, ref, peso(t.getBalanceAfter()));
        }
    }

    // ---------- input / formatting helpers ----------
    static String ask(String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }

    /** Keeps asking until a valid number is typed. */
    static BigDecimal askAmount(String prompt) {
        while (true) {
            try {
                return new BigDecimal(ask(prompt).replace(",", ""));
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            }
        }
    }

    static int readInt() {
        try {
            return Integer.parseInt(sc.nextLine().trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    static String peso(BigDecimal amount) {
        return "₱" + new DecimalFormat("#,##0.00").format(amount);
    }
}
