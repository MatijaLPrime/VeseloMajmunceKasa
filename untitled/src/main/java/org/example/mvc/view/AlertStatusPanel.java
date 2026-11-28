package org.example.mvc.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import org.example.observer.Message;
import org.example.observer.MessageObserver;
import org.example.observer.MessageType;

public class AlertStatusPanel extends JPanel implements MessageObserver {
    private final JLabel statusLabel = new JLabel("Ready.");
    private final JLabel lowStockBadge = new JLabel("");
    private final List<String> activeLowStockItems = new ArrayList<>();

    public AlertStatusPanel() {
        setLayout(new BorderLayout(10, 0));
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Color.GRAY),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));

        statusLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        lowStockBadge.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        lowStockBadge.setForeground(new Color(153, 51, 0));

        add(statusLabel, BorderLayout.CENTER);
        add(lowStockBadge, BorderLayout.EAST);
    }

    @Override
    public void onMessage(Message message) {
        if (message == null) {
            return;
        }
        SwingUtilities.invokeLater(() -> applyMessage(message));
    }

    private void applyMessage(Message message) {
        statusLabel.setText(message.getTitle() + ": " + message.getText());

        switch (message.getType()) {
            case ERROR:
                setBackground(new Color(255, 225, 225));
                statusLabel.setForeground(new Color(140, 0, 0));
                JOptionPane.showMessageDialog(
                        this,
                        message.getText(),
                        message.getTitle(),
                        JOptionPane.ERROR_MESSAGE
                );
                break;

            case WARNING:
                setBackground(new Color(255, 245, 210));
                statusLabel.setForeground(new Color(120, 75, 0));
                break;

            case LOW_STOCK:
                setBackground(new Color(255, 238, 204));
                statusLabel.setForeground(new Color(140, 55, 0));
                if (!activeLowStockItems.contains(message.getText())) {
                    activeLowStockItems.add(message.getText());
                }
                lowStockBadge.setText("LOW STOCK (" + activeLowStockItems.size() + ")");
                break;

            case INFO:
            default:
                setBackground(new Color(235, 245, 235));
                statusLabel.setForeground(new Color(25, 80, 35));
                break;
        }
    }

    public void clearLowStockCount() {
        activeLowStockItems.clear();
        lowStockBadge.setText("");
    }
}