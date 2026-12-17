package com.example.chatapp;

import com.example.chatapp.controller.MessageController;
import com.example.chatapp.model.Message;
import com.example.chatapp.repository.MessageRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MessageControllerTest {

    private final MessageRepository repository = mock(MessageRepository.class);
    private final MessageController controller = new MessageController(repository);

    private Pageable requestedPage(int limit) {
        when(repository.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(new Message())));
        controller.latest(limit);
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findAll(captor.capture());
        return captor.getValue();
    }

    @Test
    void returnsMessagesFromRepository() {
        Message stored = new Message();
        stored.setContent("hi");
        when(repository.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(stored)));

        assertThat(controller.latest(50)).containsExactly(stored);
    }

    @Test
    void requestsNewestFirst() {
        Pageable page = requestedPage(20);

        assertThat(page.getPageSize()).isEqualTo(20);
        assertThat(page.getSort().getOrderFor("timestamp").getDirection()).isEqualTo(Sort.Direction.DESC);
    }

    @Test
    void limitIsCappedAtMaximum() {
        assertThat(requestedPage(10_000).getPageSize()).isEqualTo(MessageController.MAX_LIMIT);
    }

    @Test
    void limitHasMinimumOfOne() {
        assertThat(requestedPage(-5).getPageSize()).isEqualTo(1);
    }
}
