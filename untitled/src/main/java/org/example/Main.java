package org.example;

import java.awt.Frame;
import javax.swing.SwingUtilities;
import org.example.config.DatabaseConfig;
import org.example.config.DatabaseSeeder;
import org.example.dao.ArticleDAO;
import org.example.dao.CategoryDAO;
import org.example.dao.MemberDAO;
import org.example.dao.SaleDAO;
import org.example.dao.UserDAO;
import org.example.mvc.controller.AuthController;
import org.example.mvc.controller.PosController;
import org.example.mvc.view.MainFrame;
import org.example.mvc.view.WindowedFullscreenHelper;
import org.example.observer.ConsoleMessageObserver;
import org.example.observer.MessageGenerator;
import org.example.observer.MessageSubject;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            MessageSubject messageSubject = new MessageSubject();
            messageSubject.addObserver(new ConsoleMessageObserver());
            MessageGenerator messageGenerator = new MessageGenerator(messageSubject);

            DatabaseConfig.initializeDatabase();
            new DatabaseSeeder(messageGenerator).seedAdminIfEmpty();

            CategoryDAO categoryDAO = new CategoryDAO(messageGenerator);
            ArticleDAO articleDAO = new ArticleDAO(messageGenerator);
            UserDAO userDAO = new UserDAO(messageGenerator);
            MemberDAO memberDAO = new MemberDAO(messageGenerator);
            SaleDAO saleDAO = new SaleDAO(messageGenerator, articleDAO);

            MainFrame mainFrame = new MainFrame(messageSubject);
            PosController posController = new PosController(
                    categoryDAO,
                    articleDAO,
                    saleDAO,
                    userDAO,
                    mainFrame.getPosMainView(),
                    messageGenerator
            );

            new AuthController(
                    userDAO,
                    memberDAO,
                    mainFrame,
                    messageGenerator,
                    posController::onUserLoggedIn,
                    posController::onUserLoggedOut
            );

            WindowedFullscreenHelper.applyWindowedFullscreen(mainFrame);
            mainFrame.setExtendedState(mainFrame.getExtendedState() | Frame.MAXIMIZED_BOTH);
        });
    }
}
