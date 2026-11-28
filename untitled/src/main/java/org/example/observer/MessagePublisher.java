package org.example.observer;

public interface MessagePublisher {
    void addObserver(MessageObserver observer);

    void removeObserver(MessageObserver observer);

    void publish(Message message);
}