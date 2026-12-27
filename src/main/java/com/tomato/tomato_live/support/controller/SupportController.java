
package com.tomato.tomato_live.support.controller;

import com.tomato.tomato_live.support.dto.SupportRequest;
import com.tomato.tomato_live.support.dto.SupportResponse;
import com.tomato.tomato_live.support.service.SupportService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/support")
public class SupportController {

    private final SupportService supportService;

    public SupportController(SupportService supportService) {
        this.supportService = supportService;
    }

    @PostMapping("/ask")
    public ResponseEntity<SupportResponse> askQuestion(
            @Valid @RequestBody SupportRequest request,
            Authentication authentication) {

        SupportResponse response =
                supportService.answerQuestion(
                        authentication.getName(),
                        request
                );

        return ResponseEntity.ok(response);
    }
}
