package com.example.chatapp.controller;

import com.example.chatapp.model.Message;
import com.example.chatapp.service.MessageProducer;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;

import java.time.Instant;

@Controller
public class ChatController {

    public static final int MAX_CONTENT_LENGTH = 2000;
    public static final int MAX_SENDER_LENGTH = 50;

    private final MessageProducer producer;

    public ChatController(MessageProducer producer) {
        this.producer = producer;
    }

    /**
     * Receives a chat message over STOMP, publishes it to Kafka for persistence and
     * broadcasts it to all subscribers of /topic/messages. Invalid messages are dropped.
     */
    @MessageMapping("/send")
    @SendTo("/topic/messages")
    public Message send(Message incoming) {
        if (incoming == null || isBlank(incoming.getSender()) || isBlank(incoming.getContent())) {
            return null;
        }
        String sender = incoming.getSender().trim();
        String content = incoming.getContent().trim();
        if (sender.length() > MAX_SENDER_LENGTH || content.length() > MAX_CONTENT_LENGTH) {
            return null;
        }

        Message message = new Message();
        message.setSender(sender);
        message.setContent(content);
        message.setTimestamp(Instant.now());

        producer.send(message);
        return message;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
