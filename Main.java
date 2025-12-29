import java.time.LocalDateTime;
import java.util.*;

enum TransactionType {
    DEPOSIT, WITHDRAW, TRANSFER
}

class Customer {
    private static int idCounter = 1; //статичный счётчик для уникальности id
    private int id;
    private String fullName;

    public Customer(String fullName) {
        this.id = idCounter++;
        this.fullName = fullName;
    }

    public int getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }
}

abstract class Account {
    private static int accountCounter = 1;
    protected int accountNumber;
    protected double balance;
    protected Customer owner;

    public Account(Customer owner) {
        this.owner = owner;
        this.accountNumber = accountCounter++;
        this.balance = 0.0;
    }

    public int getAccountNumber() { return accountNumber; }
    public double getBalance() { return balance; }
    public Customer getOwner() { return owner; }

    public boolean deposit(double amount) {
        if (amount <= 0) return false;
        this.balance += amount;
        return true;
    }

    public abstract boolean withdraw(double amount);

    public boolean transfer(Account to, double amount) {
        if (amount <= 0 || to == null) return false;
        if (this.withdraw(amount)) {
            to.deposit(amount);
            return true;
        }
        return false;
    }
}

class DebitAccount extends Account {
    public DebitAccount(Customer owner) {
        super(owner);
    }

    @Override
    public boolean withdraw(double amount) {
        if (amount <= 0 || balance < amount) return false;
        balance -= amount;
        return true;
    }
}

class CreditAccount extends Account {
    private double creditLimit;

    public CreditAccount(Customer owner, double creditLimit) {
        super(owner);
        this.creditLimit = creditLimit;
    }

    public double getCreditLimit() { return creditLimit; }

    @Override
    public boolean withdraw(double amount) {
        if (amount <= 0) return false;
        if (balance - amount >= -creditLimit) {
            balance -= amount;
            return true;
        }
        return false;
    }
}

class Transaction {
    private TransactionType type;
    private double amount;
    private Integer fromAccountNumber; // Integer, чтобы мог быть null
    private Integer toAccountNumber;
    private LocalDateTime timestamp;
    private boolean success;
    private String message;

    public Transaction(TransactionType type, double amount, Integer fromAccountNumber,
                       Integer toAccountNumber, boolean success, String message) {
        this.type = type;
        this.amount = amount;
        this.fromAccountNumber = fromAccountNumber;
        this.toAccountNumber = toAccountNumber;
        this.timestamp = LocalDateTime.now();
        this.success = success;
        this.message = message;
    }

    @Override
    public String toString() {
        return String.format("[%s] %s | From: %s | To: %s | Amount: %.2f | %s | %s",
                timestamp, type,
                fromAccountNumber == null ? "N/A" : fromAccountNumber,
                toAccountNumber == null ? "N/A" : toAccountNumber,
                amount,
                success ? "SUCCESS" : "FAILED",
                message);
    }

    public boolean isSuccess() {
        return success;
    }
}

class Bank {
    private List<Customer> customers = new ArrayList<>();
    private List<Account> accounts = new ArrayList<>();
    private List<Transaction> transactions = new ArrayList<>();

    public Customer createCustomer(String fullName) {
        Customer customer = new Customer(fullName);
        customers.add(customer);
        return customer;
    }

    public Account openDebitAccount(Customer owner) {
        Account acc = new DebitAccount(owner);
        accounts.add(acc);
        return acc;
    }

    public Account openCreditAccount(Customer owner, double creditLimit) {
        Account acc = new CreditAccount(owner, creditLimit);
        accounts.add(acc);
        return acc;
    }

    public Account findAccount(int accountNumber) {
        for (Account acc : accounts) {
            if (acc.getAccountNumber() == accountNumber) {
                return acc;
            }
        }
        return null;
    }

    public Customer findCustomerById(int id) {
        for (Customer c : customers) {
            if (c.getId() == id) {
                return c;
            }
        }
        return null;
    }

    public boolean deposit(int accountNumber, double amount) {
        Account acc = findAccount(accountNumber);
        if (acc == null || amount <= 0) {
            transactions.add(new Transaction(TransactionType.DEPOSIT, amount, null, accountNumber, false, "Invalid account or amount"));
            return false;
        }
        boolean success = acc.deposit(amount);
        transactions.add(new Transaction(TransactionType.DEPOSIT, amount, null, accountNumber, success,
                success ? "OK" : "Deposit failed"));
        return success;
    }

    public boolean withdraw(int accountNumber, double amount) {
        Account acc = findAccount(accountNumber);
        if (acc == null || amount <= 0) {
            transactions.add(new Transaction(TransactionType.WITHDRAW, amount, accountNumber, null, false, "Invalid account or amount"));
            return false;
        }
        boolean success = acc.withdraw(amount);
        transactions.add(new Transaction(TransactionType.WITHDRAW, amount, accountNumber, null, success,
                success ? "OK" : "Insufficient funds"));
        return success;
    }

    public boolean transfer(int fromNumber, int toNumber, double amount) {
        Account from = findAccount(fromNumber);
        Account to = findAccount(toNumber);
        if (from == null || to == null || amount <= 0) {
            transactions.add(new Transaction(TransactionType.TRANSFER, amount, fromNumber, toNumber, false, "Invalid accounts or amount"));
            return false;
        }
        boolean success = from.transfer(to, amount);
        transactions.add(new Transaction(TransactionType.TRANSFER, amount, fromNumber, toNumber, success,
                success ? "OK" : "Transfer failed (insufficient funds or invalid)"));
        return success;
    }

    public void printCustomerAccounts(int customerId) {
        boolean found = false;
        for (Account acc : accounts) {
            if (acc.getOwner().getId() == customerId) {
                String type = acc instanceof DebitAccount ? "Debit" : "Credit";
                System.out.printf("%s Account: %d | Balance: %.2f%n", type, acc.getAccountNumber(), acc.getBalance());
                found = true;
            }
        }
        if (!found) {
            System.out.println("No accounts found for customer ID: " + customerId);
        }
    }

    public void printTransactions() {
        if (transactions.isEmpty()) {
            System.out.println("No transactions yet.");
            return;
        }
        for (Transaction t : transactions) {
            System.out.println(t);
        }
    }

    public void printReport() {
        long debitCount = accounts.stream().filter(a -> a instanceof DebitAccount).count();
        long creditCount = accounts.stream().filter(a -> a instanceof CreditAccount).count();

        double totalDebit = accounts.stream()
                .filter(a -> a instanceof DebitAccount)
                .mapToDouble(Account::getBalance)
                .sum();

        double totalCredit = accounts.stream()
                .filter(a -> a instanceof CreditAccount)
                .mapToDouble(Account::getBalance)
                .sum();

        long successCount = transactions.stream().filter(Transaction::isSuccess).count();
        long failCount = transactions.size() - successCount;

        System.out.println("=== BANK REPORT ===");
        System.out.println("Debit accounts: " + debitCount);
        System.out.println("Credit accounts: " + creditCount);
        System.out.printf("Total debit balances: %.2f%n", totalDebit);
        System.out.printf("Total credit balances: %.2f%n", totalCredit);
        System.out.println("Successful operations: " + successCount);
        System.out.println("Failed operations: " + failCount);
    }
}

public class Main {
    private static Bank bank = new Bank();
    private static Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        while (true) {
            System.out.println("\n--- MENU ---");
            System.out.println("1. Create customer");
            System.out.println("2. Open debit account");
            System.out.println("3. Open credit account");
            System.out.println("4. Deposit");
            System.out.println("5. Withdraw");
            System.out.println("6. Transfer");
            System.out.println("7. Show customer accounts");
            System.out.println("8. Show transactions");
            System.out.println("9. Bank report");
            System.out.println("10. Exit");
            System.out.print("Choose option: ");

            int choice = getIntInput();
            switch (choice) {
                case 1 -> createCustomer();
                case 2 -> openDebitAccount();
                case 3 -> openCreditAccount();
                case 4 -> deposit();
                case 5 -> withdraw();
                case 6 -> transfer();
                case 7 -> showCustomerAccounts();
                case 8 -> bank.printTransactions();
                case 9 -> bank.printReport();
                case 10 -> {
                    System.out.println("Goodbye!");
                    return;
                }
                default -> System.out.println("Invalid option.");
            }
        }
    }

    private static void createCustomer() {
        System.out.print("Enter full name: ");
        String name = scanner.nextLine().trim();
        if (name.isEmpty()) {
            System.out.println("Name cannot be empty.");
            return;
        }
        Customer c = bank.createCustomer(name);
        System.out.println("Customer created: " + c.getId());
    }

    private static void openDebitAccount() {
        System.out.print("Enter customer ID: ");
        int id = getIntInput();
        Customer owner = findCustomerById(id);
        if (owner == null) {
            System.out.println("Customer not found.");
            return;
        }
        Account acc = bank.openDebitAccount(owner);
        System.out.println("Debit account opened: " + acc.getAccountNumber());
    }

    private static void openCreditAccount() {
        System.out.print("Enter customer ID: ");
        int id = getIntInput();
        Customer owner = findCustomerById(id);
        if (owner == null) {
            System.out.println("Customer not found.");
            return;
        }
        System.out.print("Enter credit limit: ");
        double limit = getDoubleInput();
        if (limit <= 0) {
            System.out.println("Credit limit must be positive.");
            return;
        }
        Account acc = bank.openCreditAccount(owner, limit);
        System.out.println("Credit account opened: " + acc.getAccountNumber() + " with limit " + limit);
    }

    private static void deposit() {
        System.out.print("Account number: ");
        int accNum = getIntInput();
        System.out.print("Amount: ");
        double amount = getDoubleInput();
        if (bank.deposit(accNum, amount)) {
            System.out.println("Deposit successful.");
        } else {
            System.out.println("Deposit failed.");
        }
    }

    private static void withdraw() {
        System.out.print("Account number: ");
        int accNum = getIntInput(); // ← int
        System.out.print("Amount: ");
        double amount = getDoubleInput();
        if (bank.withdraw(accNum, amount)) {
            System.out.println("Withdrawal successful.");
        } else {
            System.out.println("Withdrawal failed.");
        }
    }

    private static void transfer() {
        System.out.print("From account: ");
        int from = getIntInput();
        System.out.print("To account: ");
        int to = getIntInput();
        System.out.print("Amount: ");
        double amount = getDoubleInput();
        if (bank.transfer(from, to, amount)) {
            System.out.println("Transfer successful.");
        } else {
            System.out.println("Transfer failed.");
        }
    }

    private static void showCustomerAccounts() {
        System.out.print("Customer ID: ");
        int id = getIntInput();
        bank.printCustomerAccounts(id);
    }

    private static Customer findCustomerById(int id) {
        return bank.findCustomerById(id);
    }

    private static int getIntInput() {
        while (true) {
            try {
                return Integer.parseInt(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.print("Invalid number. Try again: ");
            }
        }
    }

    private static double getDoubleInput() {
        while (true) {
            try {
                return Double.parseDouble(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.print("Invalid number. Try again: ");
            }
        }
    }
}