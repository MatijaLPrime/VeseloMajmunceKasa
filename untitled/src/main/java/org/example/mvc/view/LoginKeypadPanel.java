package org.example.mvc.view;

import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JPasswordField;

public class LoginKeypadPanel extends JPanel {
    private final JPasswordField targetField;
    private final Runnable onSubmit;

    public LoginKeypadPanel(JPasswordField targetField, Runnable onSubmit) {
        this.targetField = targetField;
        this.onSubmit = onSubmit;

        setLayout(new GridLayout(4, 3, 6, 6));
        Font keyFont = new Font(Font.SANS_SERIF, Font.BOLD, 18);

        String[] keys = {
                "7", "8", "9",
                "4", "5", "6",
                "1", "2", "3",
                "CLR", "0", "⌫"
        };

        for (String key : keys) {
            JButton btn = new JButton(key);
            btn.setFont(keyFont);
            btn.setPreferredSize(new Dimension(68, 52));
            btn.setFocusable(false);
            btn.addActionListener(e -> handleKey(key));
            add(btn);
        }
    }

    private void handleKey(String key) {
        if ("CLR".equals(key)) {
            targetField.setText("");
            return;
        }
        if ("⌫".equals(key)) {
            char[] current = targetField.getPassword();
            if (current.length > 0) {
                targetField.setText(new String(current, 0, current.length - 1));
            }
            return;
        }
        targetField.setText(new String(targetField.getPassword()) + key);
    }

    public void triggerSubmit() {
        if (onSubmit != null) {
            onSubmit.run();
        }
    }
}
