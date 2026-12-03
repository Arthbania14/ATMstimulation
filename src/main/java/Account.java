import java.util.ArrayList;
import java.util.List;

/**
 * Represents a bank account with deposit, withdraw and balance inquiry.
 */
public class Account {

    private final String accountNumber;
    private final String holderName;
    private final int pin;
    private double balance;
    private final List<String> transactions = new ArrayList<>();

    public Account(String accountNumber, String holderName, int pin, double openingBalance) {
        this.accountNumber = accountNumber;
        this.holderName = holderName;
        this.pin = pin;
        this.balance = openingBalance;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getHolderName() {
        return holderName;
    }

    public boolean validatePin(int enteredPin) {
        return this.pin == enteredPin;
    }

    /** Balance inquiry. */
    public double getBalance() {
        return balance;
    }

    /** Deposit money. Amount must be positive. */
    public void deposit(double amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Deposit amount must be greater than zero.");
        }
        balance += amount;
        transactions.add(String.format("Deposited   : %10.2f | Balance: %10.2f", amount, balance));
    }

    /** Withdraw money. Throws InsufficientFundsException if balance is too low. */
    public void withdraw(double amount) throws InsufficientFundsException {
        if (amount <= 0) {
            throw new IllegalArgumentException("Withdrawal amount must be greater than zero.");
        }
        if (amount > balance) {
            throw new InsufficientFundsException(
                    "Insufficient funds! Available balance: " + balance, amount - balance);
        }
        balance -= amount;
        transactions.add(String.format("Withdrawn   : %10.2f | Balance: %10.2f", amount, balance));
    }

    /** Returns the transaction history (mini statement). */
    public List<String> getTransactions() {
        return transactions;
    }
}