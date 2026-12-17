package com.example.chatapp.controller;

import com.example.chatapp.model.Message;
import com.example.chatapp.repository.MessageRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/messages")
public class MessageController {

    public static final int MAX_LIMIT = 100;

    private final MessageRepository repository;

    public MessageController(MessageRepository repository) {
        this.repository = repository;
    }

    /** Returns the most recent messages, newest first. */
    @GetMapping
    public List<Message> latest(@RequestParam(defaultValue = "50") int limit) {
        int size = Math.max(1, Math.min(limit, MAX_LIMIT));
        return repository.findAll(PageRequest.of(0, size, Sort.by(Sort.Direction.DESC, "timestamp")))
                .getContent();
    }
}
