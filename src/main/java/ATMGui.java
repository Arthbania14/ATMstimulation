import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

/**
 * Modern Swing GUI for the ATM Simulation System.
 * Reuses Account and InsufficientFundsException from the console version.
 *
 * Features:
 *  - Dark gradient theme with rounded cards and buttons
 *  - On-screen PIN keypad (keyboard digits also work) with PIN dots
 *  - Balance stays hidden until "Check Balance" is clicked (auto-hides after 8 s)
 *  - Quick-amount chips, colour-coded Deposit / Withdraw buttons
 *  - Colour-coded recent transactions list
 *  - Inline status messages and a "shake" animation on errors
 */
public class ATMGui extends JFrame {

    // ------------------------------------------------------------ Theme
    private static final Color BG_TOP = new Color(15, 23, 42);
    private static final Color BG_BOTTOM = new Color(30, 41, 99);
    private static final Color CARD = new Color(30, 41, 59, 225);
    private static final Color INPUT_BG = new Color(15, 23, 42);
    private static final Color TEXT = new Color(241, 245, 249);
    private static final Color MUTED = new Color(148, 163, 184);
    private static final Color ACCENT = new Color(56, 189, 248);
    private static final Color GREEN = new Color(34, 197, 94);
    private static final Color RED = new Color(239, 68, 68);
    private static final Color SLATE = new Color(71, 85, 105);
    private static final Color DIVIDER = new Color(51, 65, 85);

    private static final int MAX_ATTEMPTS = 3;
    private static final int PIN_LENGTH = 4;
    private static final String LOGIN = "login";
    private static final String MAIN = "main";
    private static final String MASK = "Rs. \u2022\u2022\u2022\u2022\u2022\u2022";

    // ------------------------------------------------------------ State
    private final Account account;
    private int attempts = 0;
    private boolean onLoginScreen = true;
    private boolean blocked = false;
    private boolean balanceVisible = false;

    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);

    // Login screen
    private final StringBuilder pinBuffer = new StringBuilder();
    private final JLabel pinDots = new JLabel("", SwingConstants.CENTER);
    private final JLabel loginMessage = new JLabel(" ", SwingConstants.CENTER);
    private final java.util.List<JButton> keypadButtons = new java.util.ArrayList<>();
    private JButton unlockButton;

    // Main screen
    private final JLabel greetingLabel = new JLabel();
    private final JLabel balanceValue = new JLabel(MASK, SwingConstants.CENTER);
    private final JButton checkBalanceButton = new RoundedButton("Check Balance", ACCENT);
    private final JTextField amountField = new JTextField();
    private final JLabel statusLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JPanel txList = new JPanel();

    private Timer balanceTimer;
    private Timer statusTimer;

    public ATMGui(Account account) {
        super("ATM Simulation System");
        this.account = account;

        balanceTimer = new Timer(8000, e -> hideBalance());
        balanceTimer.setRepeats(false);
        statusTimer = new Timer(4000, e -> statusLabel.setText(" "));
        statusTimer.setRepeats(false);

        root.add(buildLoginPanel(), LOGIN);
        root.add(buildMainPanel(), MAIN);
        add(root);

        installKeyboardShortcuts();
        updatePinDots();

        // Make sure keyboard digits work on the login screen as soon as the window opens
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                root.requestFocusInWindow();
            }
        });

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(480, 770);
        setLocationRelativeTo(null);
        cards.show(root, LOGIN);
    }

    // ============================================================ LOGIN

    private JPanel buildLoginPanel() {
        JPanel bg = new GradientPanel(new GridBagLayout());

        RoundedPanel card = new RoundedPanel(new BorderLayout(), CARD, 30);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(28, 34, 28, 34));

        JLabel logo = label("ATM", 42, Font.BOLD, ACCENT);
        JLabel subtitle = label("Secure Banking Simulation", 13, Font.PLAIN, MUTED);
        JLabel prompt = label("Enter your 4-digit PIN", 15, Font.PLAIN, TEXT);

        pinDots.setFont(new Font("SansSerif", Font.BOLD, 32));
        pinDots.setForeground(TEXT);
        pinDots.setAlignmentX(Component.CENTER_ALIGNMENT);

        loginMessage.setFont(new Font("SansSerif", Font.BOLD, 13));
        loginMessage.setForeground(RED);
        loginMessage.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Keypad
        JPanel keypad = new JPanel(new GridLayout(4, 3, 10, 10));
        keypad.setOpaque(false);
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "Clear", "0", "\u2190"};
        for (String k : keys) {
            JButton b = new RoundedButton(k, SLATE);
            b.setPreferredSize(new Dimension(72, 50));
            b.setFont(new Font("SansSerif", Font.BOLD, 18));
            if (k.equals("Clear")) {
                b.setFont(new Font("SansSerif", Font.BOLD, 14));
                b.addActionListener(e -> clearPin());
            } else if (k.equals("\u2190")) {
                b.addActionListener(e -> backspacePin());
            } else {
                b.addActionListener(e -> pressDigit(k));
            }
            keypadButtons.add(b);
            keypad.add(b);
        }
        keypad.setAlignmentX(Component.CENTER_ALIGNMENT);
        keypad.setMaximumSize(keypad.getPreferredSize());

        unlockButton = new RoundedButton("Unlock", ACCENT);
        unlockButton.setForeground(INPUT_BG);
        unlockButton.setPreferredSize(new Dimension(240, 46));
        unlockButton.setMaximumSize(new Dimension(240, 46));
        unlockButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        unlockButton.addActionListener(e -> handleLogin());

        JLabel hint = label("Demo PIN: 1234", 12, Font.PLAIN, MUTED);

        card.add(logo);
        card.add(Box.createVerticalStrut(2));
        card.add(subtitle);
        card.add(Box.createVerticalStrut(22));
        card.add(prompt);
        card.add(Box.createVerticalStrut(10));
        card.add(pinDots);
        card.add(Box.createVerticalStrut(6));
        card.add(loginMessage);
        card.add(Box.createVerticalStrut(14));
        card.add(keypad);
        card.add(Box.createVerticalStrut(18));
        card.add(unlockButton);
        card.add(Box.createVerticalStrut(12));
        card.add(hint);

        bg.add(card);
        return bg;
    }

    private void pressDigit(String digit) {
        if (!onLoginScreen || blocked || pinBuffer.length() >= PIN_LENGTH) {
            return;
        }
        pinBuffer.append(digit);
        loginMessage.setText(" ");
        updatePinDots();
    }

    private void backspacePin() {
        if (!onLoginScreen || blocked || pinBuffer.length() == 0) {
            return;
        }
        pinBuffer.deleteCharAt(pinBuffer.length() - 1);
        updatePinDots();
    }

    private void clearPin() {
        pinBuffer.setLength(0);
        updatePinDots();
    }

    private void updatePinDots() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < PIN_LENGTH; i++) {
            sb.append(i < pinBuffer.length() ? "\u25CF" : "\u25CB");
            if (i < PIN_LENGTH - 1) {
                sb.append("  ");
            }
        }
        pinDots.setText(sb.toString());
    }

    private void handleLogin() {
        if (!onLoginScreen || blocked) {
            return;
        }
        if (pinBuffer.length() < PIN_LENGTH) {
            loginMessage.setText("PIN must be " + PIN_LENGTH + " digits");
            return;
        }
        int pin = Integer.parseInt(pinBuffer.toString());
        clearPin();

        if (account.validatePin(pin)) {
            attempts = 0;
            loginMessage.setText(" ");
            showMainScreen();
            return;
        }

        attempts++;
        int left = MAX_ATTEMPTS - attempts;
        if (left <= 0) {
            blocked = true;
            loginMessage.setText("Card blocked. Too many wrong attempts.");
            for (JButton b : keypadButtons) {
                b.setEnabled(false);
            }
            unlockButton.setEnabled(false);
        } else {
            loginMessage.setText("Incorrect PIN. Attempts left: " + left);
        }
        shake();
    }

    // ============================================================ MAIN SCREEN

    private JPanel buildMainPanel() {
        JPanel bg = new GradientPanel(new BorderLayout(0, 14));
        bg.setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));

        // ---- Header: greeting + masked account number + logout
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel who = new JPanel(new GridLayout(2, 1));
        who.setOpaque(false);
        greetingLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        greetingLabel.setForeground(TEXT);
        String acc = account.getAccountNumber();
        String last4 = acc.length() > 4 ? acc.substring(acc.length() - 4) : acc;
        JLabel accLabel = label("A/C \u2022\u2022\u2022\u2022 " + last4, 13, Font.PLAIN, MUTED);
        accLabel.setHorizontalAlignment(SwingConstants.LEFT);
        who.add(greetingLabel);
        who.add(accLabel);

        JButton logout = new RoundedButton("Logout", SLATE);
        logout.setPreferredSize(new Dimension(90, 36));
        logout.addActionListener(e -> handleLogout());
        JPanel logoutWrap = new JPanel(new GridBagLayout());
        logoutWrap.setOpaque(false);
        logoutWrap.add(logout);

        header.add(who, BorderLayout.CENTER);
        header.add(logoutWrap, BorderLayout.EAST);

        // ---- Balance card
        RoundedPanel balanceCard = new RoundedPanel(new BorderLayout(0, 8), CARD, 26);
        balanceCard.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        JLabel balanceCaption = label("AVAILABLE BALANCE", 12, Font.BOLD, MUTED);
        balanceValue.setFont(new Font("SansSerif", Font.BOLD, 36));
        balanceValue.setForeground(MUTED);
        checkBalanceButton.setForeground(INPUT_BG);
        checkBalanceButton.setPreferredSize(new Dimension(100, 40));
        checkBalanceButton.addActionListener(e -> toggleBalance());
        balanceCard.add(balanceCaption, BorderLayout.NORTH);
        balanceCard.add(balanceValue, BorderLayout.CENTER);
        balanceCard.add(checkBalanceButton, BorderLayout.SOUTH);

        // ---- Amount card
        RoundedPanel amountCard = new RoundedPanel(new BorderLayout(0, 10), CARD, 26);
        amountCard.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        JLabel amountCaption = label("TRANSACTION AMOUNT (Rs.)", 12, Font.BOLD, MUTED);

        amountField.setFont(new Font("SansSerif", Font.BOLD, 22));
        amountField.setHorizontalAlignment(JTextField.CENTER);
        amountField.setBackground(INPUT_BG);
        amountField.setForeground(TEXT);
        amountField.setCaretColor(TEXT);
        amountField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(DIVIDER, 1, true),
                BorderFactory.createEmptyBorder(6, 12, 6, 12)));

        JPanel chips = new JPanel(new GridLayout(1, 4, 8, 0));
        chips.setOpaque(false);
        for (String v : new String[]{"500", "1000", "2000", "5000"}) {
            JButton chip = new RoundedButton(v, SLATE);
            chip.setFont(new Font("SansSerif", Font.BOLD, 13));
            chip.setPreferredSize(new Dimension(60, 34));
            chip.addActionListener(e -> amountField.setText(v));
            chips.add(chip);
        }

        JPanel actions = new JPanel(new GridLayout(1, 2, 10, 0));
        actions.setOpaque(false);
        JButton depositBtn = new RoundedButton("Deposit", GREEN);
        JButton withdrawBtn = new RoundedButton("Withdraw", RED);
        depositBtn.setPreferredSize(new Dimension(100, 46));
        withdrawBtn.setPreferredSize(new Dimension(100, 46));
        depositBtn.addActionListener(e -> handleDeposit());
        withdrawBtn.addActionListener(e -> handleWithdraw());
        actions.add(depositBtn);
        actions.add(withdrawBtn);

        JPanel body = new JPanel(new GridLayout(3, 1, 0, 10));
        body.setOpaque(false);
        body.add(amountField);
        body.add(chips);
        body.add(actions);

        amountCard.add(amountCaption, BorderLayout.NORTH);
        amountCard.add(body, BorderLayout.CENTER);

        // ---- Transactions card
        RoundedPanel txCard = new RoundedPanel(new BorderLayout(0, 8), CARD, 26);
        txCard.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));
        JLabel txCaption = label("RECENT TRANSACTIONS", 12, Font.BOLD, MUTED);
        txCaption.setHorizontalAlignment(SwingConstants.LEFT);

        txList.setLayout(new BoxLayout(txList, BoxLayout.Y_AXIS));
        txList.setOpaque(false);
        JPanel txWrapper = new JPanel(new BorderLayout());
        txWrapper.setOpaque(false);
        txWrapper.add(txList, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(txWrapper);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        scroll.setPreferredSize(new Dimension(100, 140));
        txCard.add(txCaption, BorderLayout.NORTH);
        txCard.add(scroll, BorderLayout.CENTER);

        // ---- Status message + transactions
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        statusLabel.setForeground(MUTED);

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);
        top.add(balanceCard);
        top.add(Box.createVerticalStrut(14));
        top.add(amountCard);

        JPanel lower = new JPanel(new BorderLayout(0, 8));
        lower.setOpaque(false);
        lower.add(statusLabel, BorderLayout.NORTH);
        lower.add(txCard, BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout(0, 6));
        center.setOpaque(false);
        center.add(top, BorderLayout.NORTH);
        center.add(lower, BorderLayout.CENTER);

        bg.add(header, BorderLayout.NORTH);
        bg.add(center, BorderLayout.CENTER);
        return bg;
    }

    private void showMainScreen() {
        onLoginScreen = false;
        greetingLabel.setText("Hello, " + account.getHolderName());
        amountField.setText("");
        statusLabel.setText(" ");
        hideBalance();
        refreshTransactions();
        cards.show(root, MAIN);
        amountField.requestFocusInWindow();
    }

    private void handleLogout() {
        hideBalance();
        amountField.setText("");
        statusLabel.setText(" ");
        clearPin();
        loginMessage.setText(" ");
        onLoginScreen = true;
        cards.show(root, LOGIN);
        root.requestFocusInWindow();
    }

    // ---------------------------------------------------------- Balance

    private void toggleBalance() {
        if (balanceVisible) {
            hideBalance();
        } else {
            revealBalance();
        }
    }

    private void revealBalance() {
        balanceVisible = true;
        balanceValue.setText(String.format("Rs. %.2f", account.getBalance()));
        balanceValue.setForeground(GREEN);
        checkBalanceButton.setText("Hide Balance");
        balanceTimer.restart();
        setStatus("Balance will hide automatically in 8 seconds", MUTED);
    }

    private void hideBalance() {
        balanceTimer.stop();
        balanceVisible = false;
        balanceValue.setText(MASK);
        balanceValue.setForeground(MUTED);
        checkBalanceButton.setText("Check Balance");
    }

    // ----------------------------------------------------- Transactions

    /** Reads the amount field. Returns null (after showing an error) if invalid. */
    private Double readAmount() {
        String text = amountField.getText().trim();
        try {
            double amount = Double.parseDouble(text);
            if (Double.isNaN(amount) || Double.isInfinite(amount)) {
                throw new NumberFormatException();
            }
            return amount;
        } catch (NumberFormatException ex) {
            setStatus("Please enter a valid numeric amount.", RED);
            shake();
            return null;
        }
    }

    private void handleDeposit() {
        Double amount = readAmount();
        if (amount == null) {
            return;
        }
        try {
            account.deposit(amount);
            amountField.setText("");
            hideBalance();
            refreshTransactions();
            setStatus(String.format("Rs. %.2f deposited successfully", amount), GREEN);
        } catch (IllegalArgumentException ex) {
            setStatus(ex.getMessage(), RED);
            shake();
        }
    }

    private void handleWithdraw() {
        Double amount = readAmount();
        if (amount == null) {
            return;
        }
        try {
            account.withdraw(amount);
            amountField.setText("");
            hideBalance();
            refreshTransactions();
            setStatus(String.format("Rs. %.2f withdrawn. Please collect your cash.", amount), GREEN);
        } catch (InsufficientFundsException ex) {
            setStatus(String.format("Insufficient funds! You are short by Rs. %.2f", ex.getShortfall()), RED);
            shake();
        } catch (IllegalArgumentException ex) {
            setStatus(ex.getMessage(), RED);
            shake();
        }
    }

    /** Rebuilds the recent-transactions list (newest first). Balance figures are not shown. */
    private void refreshTransactions() {
        txList.removeAll();
        java.util.List<String> list = account.getTransactions();
        if (list.isEmpty()) {
            txList.add(label("No transactions yet", 13, Font.PLAIN, MUTED));
        } else {
            for (int i = list.size() - 1; i >= 0; i--) {
                txList.add(buildTxRow(list.get(i)));
            }
        }
        txList.revalidate();
        txList.repaint();
    }

    private JPanel buildTxRow(String line) {
        // Account stores lines like: "Deposited   :    1500.00 | Balance:    6500.00"
        boolean isDeposit = line.startsWith("Deposited");
        String amount = line.substring(line.indexOf(':') + 1, line.indexOf('|')).trim();

        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, DIVIDER),
                BorderFactory.createEmptyBorder(8, 4, 8, 4)));

        JLabel type = new JLabel(isDeposit ? "Deposit" : "Withdrawal");
        type.setFont(new Font("SansSerif", Font.PLAIN, 14));
        type.setForeground(TEXT);

        JLabel amt = new JLabel((isDeposit ? "+ " : "- ") + "Rs. " + amount);
        amt.setFont(new Font("SansSerif", Font.BOLD, 14));
        amt.setForeground(isDeposit ? GREEN : RED);

        row.add(type, BorderLayout.WEST);
        row.add(amt, BorderLayout.EAST);
        return row;
    }

    // ------------------------------------------------------------ Helpers

    private void setStatus(String message, Color color) {
        statusLabel.setText(message);
        statusLabel.setForeground(color);
        statusTimer.restart();
    }

    /** Small left-right shake of the window to signal an error. */
    private void shake() {
        final Point origin = getLocation();
        final int[] step = {0};
        Timer t = new Timer(25, null);
        t.addActionListener(e -> {
            int dx = (step[0] % 2 == 0) ? 8 : -8;
            setLocation(origin.x + dx, origin.y);
            step[0]++;
            if (step[0] > 8) {
                setLocation(origin);
                t.stop();
            }
        });
        t.start();
    }

    private void installKeyboardShortcuts() {
        for (int d = 0; d <= 9; d++) {
            final String digit = String.valueOf(d);
            bindKey(KeyStroke.getKeyStroke(digit.charAt(0)), "digit" + digit, () -> pressDigit(digit));
        }
        bindKey(KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, 0), "pinBackspace", this::backspacePin);
        bindKey(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "pinEnter", this::handleLogin);
    }

    private void bindKey(KeyStroke stroke, String name, Runnable action) {
        JRootPane pane = getRootPane();
        pane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(stroke, name);
        pane.getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    private static JLabel label(String text, int size, int style, Color color) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(new Font("SansSerif", style, size));
        l.setForeground(color);
        l.setAlignmentX(Component.CENTER_ALIGNMENT);
        return l;
    }

    // ====================================================== Custom components

    /** Panel with a top-to-bottom gradient background. */
    private static class GradientPanel extends JPanel {
        GradientPanel(LayoutManager layout) {
            super(layout);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setPaint(new GradientPaint(0, 0, BG_TOP, 0, getHeight(), BG_BOTTOM));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
        }
    }

    /** Panel with rounded corners and a (semi-transparent) fill colour. */
    private static class RoundedPanel extends JPanel {
        private final Color fill;
        private final int arc;

        RoundedPanel(LayoutManager layout, Color fill, int arc) {
            super(layout);
            this.fill = fill;
            this.arc = arc;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Flat rounded button with hover and pressed colours. */
    private static class RoundedButton extends JButton {
        private final Color base;
        private boolean hovering = false;

        RoundedButton(String text, Color base) {
            super(text);
            this.base = base;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setFocusable(false);
            setOpaque(false);
            setForeground(Color.WHITE);
            setFont(new Font("SansSerif", Font.BOLD, 15));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovering = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovering = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color c;
            if (!isEnabled()) {
                c = base.darker().darker();
            } else if (getModel().isPressed()) {
                c = base.darker();
            } else if (hovering) {
                c = base.brighter();
            } else {
                c = base;
            }
            g2.setColor(c);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // ------------------------------------------------------------------ Main

    public static void main(String[] args) {
        try {
            // Cross-platform look and feel so the custom-painted buttons look the same everywhere
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ex) {
            // fall back to the default look and feel
        }
        SwingUtilities.invokeLater(() -> {
            Account account = new Account("1001234567", "Demo User", 1234, 5000.00);
            new ATMGui(account).setVisible(true);
        });
    }
}