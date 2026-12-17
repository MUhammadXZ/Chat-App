package com.example.chatapp;

import com.example.chatapp.controller.ChatController;
import com.example.chatapp.model.Message;
import com.example.chatapp.service.MessageProducer;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class ChatControllerTest {

    private final MessageProducer producer = mock(MessageProducer.class);
    private final ChatController controller = new ChatController(producer);

    private static Message message(String sender, String content) {
        Message message = new Message();
        message.setSender(sender);
        message.setContent(content);
        return message;
    }

    @Test
    void validMessageIsPublishedAndReturnedForBroadcast() {
        Message result = controller.send(message("  alice ", " hello "));

        assertThat(result).isNotNull();
        assertThat(result.getSender()).isEqualTo("alice");
        assertThat(result.getContent()).isEqualTo("hello");
        assertThat(result.getTimestamp()).isNotNull();
        verify(producer).send(result);
    }

    @Test
    void blankContentIsDropped() {
        assertThat(controller.send(message("alice", "   "))).isNull();
        verify(producer, never()).send(any());
    }

    @Test
    void missingSenderIsDropped() {
        assertThat(controller.send(message(null, "hello"))).isNull();
        verify(producer, never()).send(any());
    }

    @Test
    void tooLongContentIsDropped() {
        String tooLong = "x".repeat(ChatController.MAX_CONTENT_LENGTH + 1);

        assertThat(controller.send(message("alice", tooLong))).isNull();
        verify(producer, never()).send(any());
    }
}
