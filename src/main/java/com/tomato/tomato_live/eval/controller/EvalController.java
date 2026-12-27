package com.tomato.tomato_live.eval.controller;

import com.tomato.tomato_live.eval.dto.EvalActorsRequest;
import com.tomato.tomato_live.eval.dto.EvalActorsResponse;
import com.tomato.tomato_live.eval.service.EvalService;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/eval")
@ConditionalOnProperty(
        name = "app.eval.enabled",
        havingValue = "true"
)
public class EvalController {

    private final EvalService evalService;

    public EvalController(EvalService evalService) {
        this.evalService = evalService;
    }

    @PostMapping("/actors")
    @ResponseStatus(HttpStatus.CREATED)
    public EvalActorsResponse createActors(
            @Valid @RequestBody EvalActorsRequest request) {

        return evalService.createActors(request);
    }
}