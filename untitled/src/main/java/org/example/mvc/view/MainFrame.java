package org.example.mvc.view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import javax.swing.JFrame;
import javax.swing.JPanel;

import lombok.Getter;
import org.example.observer.MessagePublisher;

@Getter
public class MainFrame extends JFrame {
    public static final String CARD_LOGIN = "LOGIN";
    public static final String CARD_POS = "POS";
    public static final String CARD_MEMBERS = "MEMBERS";

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardContainer = new JPanel(cardLayout);
    private final LoginView loginView = new LoginView();
    private final PosMainView posMainView = new PosMainView();
    private final BarMembersView barMembersView = new BarMembersView();
    private final AlertStatusPanel alertStatusPanel = new AlertStatusPanel();

    public MainFrame(MessagePublisher messagePublisher) {
        super("Bar POS");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 620);
        setMinimumSize(new Dimension(900, 580));
        setLocationRelativeTo(null);

        if (messagePublisher != null) {
            messagePublisher.addObserver(alertStatusPanel);
        }

        cardContainer.add(loginView, CARD_LOGIN);
        cardContainer.add(posMainView, CARD_POS);
        cardContainer.add(barMembersView, CARD_MEMBERS);

        setLayout(new BorderLayout());
        add(cardContainer, BorderLayout.CENTER);
        add(alertStatusPanel, BorderLayout.SOUTH);

        showScreen(CARD_LOGIN);
    }

    public void showScreen(String cardName) {
        cardLayout.show(cardContainer, cardName);
    }
}
