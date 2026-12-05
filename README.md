# ATM Simulation System

A Java simulation of an ATM with a console version and a modern Swing GUI. Users log in with a PIN and can deposit money, withdraw money and check their balance. Errors such as withdrawing more than the available balance are handled with Java exception handling, including a custom `InsufficientFundsException`.

> **Problem statement:** ATM Simulation System – implement deposit, withdrawal, and balance inquiry with exception handling for insufficient funds.

## Screenshots

| Login | Main screen | Balance shown |
|:---:|:---:|:---:|
| <img src="screenshots/login.png" width="230"> | <img src="screenshots/main-screen.png" width="230"> | <img src="screenshots/balance-shown.png" width="230"> |

| Insufficient funds | Recent transactions |
|:---:|:---:|
| <img src="screenshots/insufficient-funds.png" width="230"> | <img src="screenshots/transactions.png" width="230"> |

## Features

- **PIN login** with 3 attempts; the card is blocked after 3 wrong attempts
- **Deposit** and **withdrawal** with a recorded transaction history
- **Balance inquiry:** in the GUI the balance stays hidden until **Check Balance** is clicked, and it hides again automatically after 8 seconds or after any transaction
- **Custom exception:** `InsufficientFundsException` is thrown when a withdrawal is more than the balance, and the shortfall is shown to the user
- **Input validation** for zero, negative and non-numeric amounts
- **Two interfaces:** a console menu (`ATM`) and a Swing GUI (`ATMGui`)
- GUI extras: on-screen PIN keypad (keyboard also works), quick-amount buttons (500, 1000, 2000, 5000), colour-coded transactions list, inline messages and a shake animation on errors

## Tech Stack

- Java (JDK 17 or later recommended)
- Java Swing for the GUI
- Maven project, developed in IntelliJ IDEA

## Project Structure

```
ATM/
├── pom.xml
└── src/main/java/
    ├── Account.java                    # Account data, deposit, withdraw, balance, transaction history
    ├── InsufficientFundsException.java # Custom checked exception
    ├── ATM.java                        # Console version (menu-driven)
    └── ATMGui.java                     # Swing GUI version
```

| Class | Responsibility |
|---|---|
| `Account` | Holds account number, holder name, PIN, balance and transactions. Provides `deposit()`, `withdraw()`, `getBalance()`, `validatePin()` |
| `InsufficientFundsException` | Thrown by `withdraw()` when the amount is more than the balance. Stores the shortfall |
| `ATM` | Console interface using `Scanner` |
| `ATMGui` | Swing interface with a login screen and the main ATM screen |

## Getting Started

### Run in IntelliJ IDEA

1. Clone the repository and open the folder in IntelliJ (**File → Open**).
2. Make sure a JDK is selected under **File → Project Structure → Project**. If the build complains about the Java version, set `maven.compiler.source` and `maven.compiler.target` in `pom.xml` to match your JDK.
3. Open `ATMGui.java` and click the green run button next to `main` for the GUI, or run `ATM.java` for the console version.

### Run from the terminal

From the project root:

```bash
javac -d out src/main/java/*.java
java -cp out ATMGui     # GUI version
java -cp out ATM        # console version
```

## Demo Account

| Field | Value |
|---|---|
| Account holder | Demo User |
| Account number | 1001234567 |
| PIN | `1234` |
| Opening balance | Rs. 5000 |

These values are set in the `main` method of `ATM.java` and `ATMGui.java`.

## Exception Handling

| Situation | Handling |
|---|---|
| Withdrawal greater than balance | `InsufficientFundsException` is thrown and caught; the shortfall is displayed |
| Zero or negative amount | `IllegalArgumentException` is thrown and caught |
| Non-numeric input | `InputMismatchException` (console) / `NumberFormatException` (GUI) is caught and the user is asked again |
| Wrong PIN | Attempts are counted; the card is blocked after 3 failures |

## Suggested Test Cases

1. Log in with PIN `1234`.
2. Enter a wrong PIN three times and check that the card is blocked.
3. Deposit an amount and check that it appears in the transactions list.
4. Withdraw an amount within the balance.
5. Withdraw more than the balance and check the insufficient funds message.
6. Enter a negative amount and then letters instead of a number.
7. Click **Check Balance** and confirm the balance is shown and then hidden again.

## Future Improvements

- Multiple accounts with login by account number
- Persistent storage using a file or a database
- Fund transfer and PIN change
- Daily withdrawal limit and a full statement export

## Author

[Your Name] – [Your Enrollment No.], [University]
