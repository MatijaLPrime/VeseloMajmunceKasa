package org.example.observer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MessageSubject implements MessagePublisher {
    private final List<MessageObserver> observers = new ArrayList<>();

    @Override
    public void addObserver(MessageObserver observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    @Override
    public void removeObserver(MessageObserver observer) {
        observers.remove(observer);
    }

    public List<MessageObserver> getObservers() {
        return Collections.unmodifiableList(observers);
    }

    @Override
    public void publish(Message message) {
        if (message == null) {
            return;
        }
        for (MessageObserver observer : new ArrayList<>(observers)) {
            observer.onMessage(message);
        }
    }
}