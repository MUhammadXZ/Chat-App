package com.example.chatapp.service;

import com.example.chatapp.model.Message;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class MessageProducer {

    private final KafkaTemplate<String, Message> kafkaTemplate;
    private final String topic;

    public MessageProducer(KafkaTemplate<String, Message> kafkaTemplate,
                           @Value("${spring.kafka.topic.chat-messages}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    public void send(Message message) {
        kafkaTemplate.send(topic, message.getSender(), message);
    }
}
