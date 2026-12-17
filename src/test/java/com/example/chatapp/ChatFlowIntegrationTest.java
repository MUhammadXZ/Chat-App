package com.example.chatapp;

import com.example.chatapp.model.Message;
import com.example.chatapp.repository.MessageRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

/**
 * End-to-end check of the main flow with a real STOMP client and an embedded Kafka broker:
 * WebSocket -> controller -> Kafka -> consumer -> repository, plus the broadcast to subscribers.
 * MongoDB is replaced by a mock repository so the test needs no external services.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
                "spring.autoconfigure.exclude="
                        + "org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration,"
                        + "org.springframework.boot.autoconfigure.data.mongo.MongoDataAutoConfiguration,"
                        + "org.springframework.boot.autoconfigure.data.mongo.MongoRepositoriesAutoConfiguration"
        })
@EmbeddedKafka(partitions = 1, topics = "chat-messages")
class ChatFlowIntegrationTest {

    @LocalServerPort
    private int port;

    @MockBean
    private MessageRepository repository;

    @Test
    void messageIsBroadcastAndPersistedThroughKafka() throws Exception {
        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
        ObjectMapper mapper = new ObjectMapper()
                .findAndRegisterModules()
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        MappingJackson2MessageConverter converter = new MappingJackson2MessageConverter();
        converter.setObjectMapper(mapper);
        client.setMessageConverter(converter);

        StompSession session = client
                .connectAsync("ws://localhost:" + port + "/chat/websocket", new StompSessionHandlerAdapter() {
                })
                .get(10, TimeUnit.SECONDS);

        BlockingQueue<Message> received = new LinkedBlockingQueue<>();
        session.subscribe("/topic/messages", new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return Message.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                received.add((Message) payload);
            }
        });
        Thread.sleep(500);

        Message outgoing = new Message();
        outgoing.setSender("alice");
        outgoing.setContent("hello kafka");
        session.send("/app/send", outgoing);

        Message broadcast = received.poll(10, TimeUnit.SECONDS);
        assertThat(broadcast).isNotNull();
        assertThat(broadcast.getSender()).isEqualTo("alice");
        assertThat(broadcast.getContent()).isEqualTo("hello kafka");
        assertThat(broadcast.getTimestamp()).isNotNull();

        ArgumentCaptor<Message> saved = ArgumentCaptor.forClass(Message.class);
        verify(repository, timeout(20_000)).save(saved.capture());
        assertThat(saved.getValue().getSender()).isEqualTo("alice");
        assertThat(saved.getValue().getContent()).isEqualTo("hello kafka");

        session.disconnect();
        client.stop();
    }
}
