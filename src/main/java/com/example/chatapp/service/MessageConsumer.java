package com.example.chatapp.service;

import com.example.chatapp.model.Message;
import com.example.chatapp.repository.MessageRepository;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class MessageConsumer {

    private final MessageRepository repository;

    public MessageConsumer(MessageRepository repository) {
        this.repository = repository;
    }

    @KafkaListener(topics = "${spring.kafka.topic.chat-messages}",
            groupId = "${spring.kafka.consumer.group-id}")
    public void consume(Message message) {
        repository.save(message);
    }
}
