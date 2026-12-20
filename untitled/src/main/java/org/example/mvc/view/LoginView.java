package org.example.mvc.view;

import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.SwingUtilities;

public class LoginView extends JPanel {
    private final JPasswordField passwordField = new JPasswordField(16);
    private final char defaultEchoChar = passwordField.getEchoChar();
    private final JButton peekButton = new JButton("👁");
    private final JButton loginButton = new JButton("Log In");
    private final LoginKeypadPanel loginKeypadPanel = new LoginKeypadPanel(passwordField, () -> loginButton.doClick());

    public LoginView() {
        setLayout(new GridBagLayout());

        JPanel card = new JPanel(new GridBagLayout());
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Bar POS Login"),
                BorderFactory.createEmptyBorder(16, 20, 16, 20)
        ));

        Font inputFont = new Font(Font.SANS_SERIF, Font.PLAIN, 14);
        passwordField.setFont(inputFont);
        loginButton.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));

        peekButton.setFocusable(false);
        peekButton.setToolTipText("Hold to show PIN");
        peekButton.setMargin(new Insets(2, 6, 2, 6));
        peekButton.setPreferredSize(new Dimension(38, passwordField.getPreferredSize().height));

        JPanel passwordRow = new JPanel(new GridBagLayout());
        GridBagConstraints rowGbc = new GridBagConstraints();
        rowGbc.gridx = 0;
        rowGbc.gridy = 0;
        rowGbc.weightx = 1.0;
        rowGbc.fill = GridBagConstraints.HORIZONTAL;
        passwordRow.add(passwordField, rowGbc);

        rowGbc.gridx = 1;
        rowGbc.weightx = 0.0;
        rowGbc.fill = GridBagConstraints.NONE;
        rowGbc.insets = new Insets(0, 4, 0, 0);
        passwordRow.add(peekButton, rowGbc);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0;
        gbc.gridy = 0;
        card.add(new JLabel("Password / PIN:"), gbc);

        gbc.gridx = 1;
        card.add(passwordRow, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.CENTER;
        card.add(loginButton, gbc);

        bindPeekBehavior();
        passwordField.addActionListener(e -> loginButton.doClick());

        GridBagConstraints rootGbc = new GridBagConstraints();
        rootGbc.gridx = 0;
        rootGbc.gridy = 0;
        rootGbc.anchor = GridBagConstraints.CENTER;
        rootGbc.fill = GridBagConstraints.HORIZONTAL;
        rootGbc.insets = new Insets(0, 0, 12, 0);
        add(card, rootGbc);

        rootGbc.gridy = 1;
        rootGbc.insets = new Insets(0, 0, 0, 0);
        add(loginKeypadPanel, rootGbc);
    }

    private void bindPeekBehavior() {
        peekButton.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    passwordField.setEchoChar((char) 0);
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                passwordField.setEchoChar(defaultEchoChar);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                passwordField.setEchoChar(defaultEchoChar);
            }
        });
    }

    public char[] getPassword() {
        return passwordField.getPassword();
    }

    public void clearInputs() {
        passwordField.setEchoChar(defaultEchoChar);
        passwordField.setText("");
    }

    public void onLoginSubmit(ActionListener listener) {
        loginButton.addActionListener(listener);
    }
}
