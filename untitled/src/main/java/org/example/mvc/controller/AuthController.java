package org.example.mvc.controller;

import java.util.Arrays;
import java.util.Optional;
import java.util.function.Consumer;
import org.example.dao.MemberDAO;
import org.example.dao.UserDAO;
import org.example.mvc.model.User;
import org.example.mvc.view.LoginView;
import org.example.mvc.view.MainFrame;
import org.example.observer.MessageGenerator;

public class AuthController {
    private static final String MASTER_MEMBERS_PASSCODE = "0000";


    private final UserDAO userDAO;
    private final MemberDAO memberDAO;
    private final MainFrame mainFrame;
    private final LoginView loginView;
    private final MessageGenerator messageGenerator;
    private final Consumer<User> onLoginSuccess;
    private final Runnable onLogout;

    private User currentUser;

    public AuthController(
            UserDAO userDAO,
            MemberDAO memberDAO,
            MainFrame mainFrame,
            MessageGenerator messageGenerator,
            Consumer<User> onLoginSuccess,
            Runnable onLogout
    ) {
        this.userDAO = userDAO;
        this.memberDAO = memberDAO;
        this.mainFrame = mainFrame;
        this.loginView = mainFrame.getLoginView();
        this.messageGenerator = messageGenerator;
        this.onLoginSuccess = onLoginSuccess;
        this.onLogout = onLogout;

        bindEvents();
    }

    private void bindEvents() {
        loginView.onLoginSubmit(e -> handleLogin());
        mainFrame.getPosMainView().getLogoutButton().addActionListener(e -> handleLogout());
        mainFrame.getBarMembersView().getBackButton().addActionListener(e -> handleLogout());
    }

    private void handleLogin() {
        char[] rawPassword = loginView.getPassword();
        String password = new String(rawPassword);
        Arrays.fill(rawPassword, '\0');

        if (password.isBlank()) {
            messageGenerator.warning("Login Required", "Enter your password/PIN.");
            return;
        }

        if (MASTER_MEMBERS_PASSCODE.equals(password)) {
            this.currentUser = null;
            loginView.clearInputs();
            mainFrame.getBarMembersView().setMembers(memberDAO.findAll());
            mainFrame.showScreen(MainFrame.CARD_MEMBERS);
            messageGenerator.info("Members", "Opened members roster.");
            return;
        }

        Optional<User> authenticated = userDAO.authenticateByPassword(password);
        if (authenticated.isEmpty()) {
            messageGenerator.warning("Login Failed", "Invalid password/PIN.");
            return;
        }

        this.currentUser = authenticated.get();
        loginView.clearInputs();
        mainFrame.getPosMainView().applyRolePermissions(currentUser);
        mainFrame.showScreen(MainFrame.CARD_POS);
        messageGenerator.info(
                "Signed In",
                "Logged in as " + currentUser.getUsername() + " (" + currentUser.getRole().name() + ")."
        );

        if (onLoginSuccess != null) {
            onLoginSuccess.accept(currentUser);
        }
    }

    public void handleLogout() {
        this.currentUser = null;
        loginView.clearInputs();
        mainFrame.showScreen(MainFrame.CARD_LOGIN);
        messageGenerator.info("Signed Out", "Session ended.");
        if (onLogout != null) {
            onLogout.run();
        }
    }

    public User getCurrentUser() {
        return currentUser;
    }
}
