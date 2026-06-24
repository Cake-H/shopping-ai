package com.course.shoppingai.controller;

import com.course.shoppingai.common.RequireRole;
import com.course.shoppingai.common.Result;
import com.course.shoppingai.service.LocalDataAgentService;
import com.course.shoppingai.service.ModelStatusService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/local-model")
public class LocalModelController {
    private static final Logger log = LoggerFactory.getLogger(LocalModelController.class);

    private final ModelStatusService modelStatusService;
    private final LocalDataAgentService localDataAgentService;

    public LocalModelController(ModelStatusService modelStatusService,
                                LocalDataAgentService localDataAgentService) {
        this.modelStatusService = modelStatusService;
        this.localDataAgentService = localDataAgentService;
    }

    @GetMapping("/status")
    @RequireRole("ADMIN")
    public Result<Map<String, Object>> status() {
        log.info("调用 ModelStatusService.status，查询大模型连接状态");
        return Result.ok(modelStatusService.status());
    }

    @PostMapping("/chat")
    public Result<Map<String, Object>> chat(@RequestBody Map<String, Object> payload) {
        String question = String.valueOf(payload.getOrDefault("question", "什么商品卖得最好"));
        boolean consumer = Boolean.TRUE.equals(payload.get("consumer"));
        log.info("调用 LocalDataAgentService.ask，智能问答，question={}，consumer={}", question, consumer);
        return Result.ok(localDataAgentService.ask(question, consumer));
    }
}
