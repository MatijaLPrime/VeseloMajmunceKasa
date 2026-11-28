package org.example.observer;

public class ConsoleMessageObserver implements MessageObserver {
    @Override
    public void onMessage(Message message) {
        if (message.getType() == MessageType.ERROR) {
            System.err.println(message.formatSimple());
        } else {
            System.out.println(message.formatSimple());
        }
    }
}