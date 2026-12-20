package org.example.mvc.view;

import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;

public class LoginView extends JPanel {
    private final JPasswordField passwordField = new JPasswordField(16);
    private final JButton loginButton = new JButton("Log In");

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

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0;
        gbc.gridy = 0;
        card.add(new JLabel("Password / PIN:"), gbc);

        gbc.gridx = 1;
        card.add(passwordField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.CENTER;
        card.add(loginButton, gbc);

        passwordField.addActionListener(e -> loginButton.doClick());
        add(card);
    }

    public char[] getPassword() {
        return passwordField.getPassword();
    }

    public void clearInputs() {
        passwordField.setText("");
    }

    public void onLoginSubmit(ActionListener listener) {
        loginButton.addActionListener(listener);
    }
}
