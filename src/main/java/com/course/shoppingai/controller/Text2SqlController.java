package com.course.shoppingai.controller;

import com.course.shoppingai.common.RequireRole;
import com.course.shoppingai.common.Result;
import com.course.shoppingai.model.QueryResponse;
import com.course.shoppingai.service.Text2SqlService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/query")
@RequireRole("ADMIN")
public class Text2SqlController {
    private static final Logger log = LoggerFactory.getLogger(Text2SqlController.class);

    private final Text2SqlService text2SqlService;

    public Text2SqlController(Text2SqlService text2SqlService) {
        this.text2SqlService = text2SqlService;
    }

    @PostMapping
    public Result<QueryResponse> ask(@RequestBody Map<String, String> payload) {
        String question = payload.getOrDefault("question", "按品类统计销售额");
        log.info("调用 Text2SqlService.ask，自然语言转 SQL 查询，question={}", question);
        return Result.ok(text2SqlService.ask(question));
    }
}
