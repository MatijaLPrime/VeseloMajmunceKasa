package org.example.mvc.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import lombok.Getter;
import org.example.mvc.model.Role;

@Getter
public class UserManagementDialog extends JDialog {
    private final JTextField usernameField = new JTextField(16);
    private final JPasswordField passwordField = new JPasswordField(16);
    private final JComboBox<Role> roleCombo = new JComboBox<>(Role.values());
    private final JButton createUserButton = new JButton("Create User");
    private final JButton closeButton = new JButton("Close");

    public UserManagementDialog(JFrame owner) {
        super(owner, "Create User", true);
        setSize(380, 210);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(8, 8));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(10, 12, 6, 12));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0;
        gbc.gridy = 0;
        form.add(new JLabel("Username:"), gbc);
        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        form.add(usernameField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.fill = GridBagConstraints.NONE;
        form.add(new JLabel("Password:"), gbc);
        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        form.add(passwordField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.fill = GridBagConstraints.NONE;
        form.add(new JLabel("Role:"), gbc);
        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        roleCombo.setSelectedItem(Role.WAITER);
        form.add(roleCombo, gbc);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        footer.add(createUserButton);
        footer.add(closeButton);

        closeButton.addActionListener(e -> dispose());

        add(form, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
    }

    public String getUsernameInput() {
        return usernameField.getText().trim();
    }

    public String getPasswordInput() {
        return new String(passwordField.getPassword());
    }

    public Role getSelectedRole() {
        return (Role) roleCombo.getSelectedItem();
    }

    public void clearInputs() {
        usernameField.setText("");
        passwordField.setText("");
        roleCombo.setSelectedItem(Role.WAITER);
        usernameField.requestFocusInWindow();
    }
}