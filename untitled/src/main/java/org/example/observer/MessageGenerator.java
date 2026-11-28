package org.example.observer;

import org.example.mvc.model.Article;

public class MessageGenerator {
    private final MessagePublisher publisher;

    public MessageGenerator(MessagePublisher publisher) {
        this.publisher = publisher;
    }

    public void info(String title, String text) {
        publisher.publish(new Message(MessageType.INFO, title, text));
    }

    public void warning(String title, String text) {
        publisher.publish(new Message(MessageType.WARNING, title, text));
    }

    public void error(String title, String userMessage, Throwable ex) {
        String details = (ex != null && ex.getMessage() != null && !ex.getMessage().isBlank())
                ? userMessage + " (" + ex.getMessage() + ")"
                : userMessage;
        publisher.publish(new Message(MessageType.ERROR, title, details));
    }

    public void stockUpdated(Article article) {
        if (article == null) {
            return;
        }
        publisher.publish(new Message(
                MessageType.INFO,
                "Stock Updated",
                String.format("%s now has %d in stock.", article.getName(), article.getStockQty())
        ));
        if (article.isLowStock()) {
            publisher.publish(new Message(
                    MessageType.LOW_STOCK,
                    "Low Stock Alert",
                    String.format("%s is low (%d left; threshold: %d).",
                            article.getName(), article.getStockQty(), article.getLowStockThreshold())
            ));
        }
    }
}