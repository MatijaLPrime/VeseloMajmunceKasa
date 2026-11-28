package org.example.mvc.controller;

import java.util.Optional;
import java.util.function.Consumer;
import org.example.dao.UserDAO;
import org.example.mvc.model.User;
import org.example.mvc.view.LoginView;
import org.example.mvc.view.MainFrame;
import org.example.observer.MessageGenerator;

public class AuthController {
    private final UserDAO userDAO;
    private final MainFrame mainFrame;
    private final LoginView loginView;
    private final MessageGenerator messageGenerator;
    private final Consumer<User> onLoginSuccess;
    private final Runnable onLogout;

    private User currentUser;

    public AuthController(
            UserDAO userDAO,
            MainFrame mainFrame,
            MessageGenerator messageGenerator,
            Consumer<User> onLoginSuccess,
            Runnable onLogout
    ) {
        this.userDAO = userDAO;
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
    }

    private void handleLogin() {
        String username = loginView.getUsername();
        char[] rawPassword = loginView.getPassword();
        String password = new String(rawPassword);
        java.util.Arrays.fill(rawPassword, '\0');

        if (username == null || username.isBlank() || password.isBlank()) {
            messageGenerator.warning("Login Required", "Enter both username and password.");
            return;
        }

        Optional<User> authenticated = userDAO.authenticate(username, password);
        if (authenticated.isEmpty()) {
            messageGenerator.warning("Login Failed", "Invalid username or password.");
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