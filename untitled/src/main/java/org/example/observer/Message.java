package org.example.observer;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import lombok.Getter;

@Getter
public class Message {
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final MessageType type;
    private final String title;
    private final String text;
    private final LocalDateTime timestamp;

    public Message(MessageType type, String title, String text) {
        this.type = type;
        this.title = title;
        this.text = text;
        this.timestamp = LocalDateTime.now();
    }

    public String formatSimple() {
        return String.format("[%s] [%s] %s: %s",
                timestamp.format(TIME_FMT), type, title, text);
    }
}