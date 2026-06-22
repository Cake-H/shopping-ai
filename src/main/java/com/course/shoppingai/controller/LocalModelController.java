package com.course.shoppingai.controller;

import com.course.shoppingai.service.LocalAiService;
import com.course.shoppingai.service.LocalDataAgentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/local-model")
public class LocalModelController {
    private final LocalAiService localAiService;
    private final LocalDataAgentService localDataAgentService;

    public LocalModelController(LocalAiService localAiService, LocalDataAgentService localDataAgentService) {
        this.localAiService = localAiService;
        this.localDataAgentService = localDataAgentService;
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        return localAiService.status();
    }

    @PostMapping("/chat")
    public Map<String, Object> chat(@RequestBody Map<String, String> payload) {
        String question = payload.getOrDefault("question", "请用一句话介绍你自己。");
        return localDataAgentService.ask(question);
    }
}
