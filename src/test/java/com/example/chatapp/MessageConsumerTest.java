package com.example.chatapp;

import com.example.chatapp.model.Message;
import com.example.chatapp.repository.MessageRepository;
import com.example.chatapp.service.MessageConsumer;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class MessageConsumerTest {

    @Test
    void consumedMessageIsPersisted() {
        MessageRepository repository = mock(MessageRepository.class);
        MessageConsumer consumer = new MessageConsumer(repository);
        Message message = new Message();
        message.setSender("alice");
        message.setContent("hello");

        consumer.consume(message);

        verify(repository).save(message);
    }
}
