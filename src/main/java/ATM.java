import java.util.InputMismatchException;
import java.util.Scanner;

/**
 * ATM Simulation System
 * Features: PIN login, deposit, withdrawal, balance inquiry, mini statement.
 * Exception handling: insufficient funds, invalid amounts, invalid input.
 */
public class ATM {

    private static final int MAX_PIN_ATTEMPTS = 3;

    private final Scanner scanner = new Scanner(System.in);
    private final Account account;

    public ATM(Account account) {
        this.account = account;
    }

    public static void main(String[] args) {
        Account account = new Account("1001234567", "Demo User", 1234, 5000.00);
        ATM atm = new ATM(account);
        atm.start();
    }

    public void start() {
        System.out.println("=====================================");
        System.out.println("      WELCOME TO THE ATM SYSTEM      ");
        System.out.println("=====================================");

        if (!authenticate()) {
            System.out.println("Too many wrong attempts. Card blocked. Goodbye!");
            return;
        }

        System.out.println("\nHello, " + account.getHolderName() + "!");
        boolean running = true;
        while (running) {
            showMenu();
            int choice = readInt("Enter your choice: ");
            switch (choice) {
                case 1:
                    handleBalance();
                    break;
                case 2:
                    handleDeposit();
                    break;
                case 3:
                    handleWithdraw();
                    break;
                case 4:
                    handleStatement();
                    break;
                case 5:
                    System.out.println("\nThank you for using our ATM. Goodbye!");
                    running = false;
                    break;
                default:
                    System.out.println("Invalid choice. Please select 1-5.");
            }
        }
    }

    private boolean authenticate() {
        for (int attempt = 1; attempt <= MAX_PIN_ATTEMPTS; attempt++) {
            int pin = readInt("Enter your 4-digit PIN: ");
            if (account.validatePin(pin)) {
                return true;
            }
            System.out.println("Incorrect PIN. Attempts left: " + (MAX_PIN_ATTEMPTS - attempt));
        }
        return false;
    }

    private void showMenu() {
        System.out.println("\n------------- MENU -------------");
        System.out.println("1. Balance Inquiry");
        System.out.println("2. Deposit");
        System.out.println("3. Withdraw");
        System.out.println("4. Mini Statement");
        System.out.println("5. Exit");
        System.out.println("--------------------------------");
    }

    private void handleBalance() {
        System.out.printf("Your current balance is: Rs. %.2f%n", account.getBalance());
    }

    private void handleDeposit() {
        double amount = readDouble("Enter amount to deposit: ");
        try {
            account.deposit(amount);
            System.out.printf("Rs. %.2f deposited successfully.%n", amount);
            handleBalance();
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private void handleWithdraw() {
        double amount = readDouble("Enter amount to withdraw: ");
        try {
            account.withdraw(amount);
            System.out.printf("Rs. %.2f withdrawn successfully. Please collect your cash.%n", amount);
            handleBalance();
        } catch (InsufficientFundsException e) {
            System.out.println("Error: " + e.getMessage());
            System.out.printf("You are short by Rs. %.2f%n", e.getShortfall());
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private void handleStatement() {
        System.out.println("\n--- Mini Statement ---");
        if (account.getTransactions().isEmpty()) {
            System.out.println("No transactions yet.");
        } else {
            for (String t : account.getTransactions()) {
                System.out.println(t);
            }
        }
        handleBalance();
    }

    /** Reads an int safely; keeps asking until valid input is given. */
    private int readInt(String prompt) {
        while (true) {
            try {
                System.out.print(prompt);
                return scanner.nextInt();
            } catch (InputMismatchException e) {
                System.out.println("Invalid input! Please enter a number.");
                scanner.nextLine(); // clear bad input
            }
        }
    }

    /** Reads a double safely; keeps asking until valid input is given. */
    private double readDouble(String prompt) {
        while (true) {
            try {
                System.out.print(prompt);
                return scanner.nextDouble();
            } catch (InputMismatchException e) {
                System.out.println("Invalid input! Please enter a valid amount.");
                scanner.nextLine();
            }
        }
    }
}