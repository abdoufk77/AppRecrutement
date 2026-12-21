package com.emsi.iaservice.controller;

import com.emsi.iaservice.assistant.AssistantDtos.AssistantRequest;
import com.emsi.iaservice.assistant.AssistantDtos.AssistantResponse;
import com.emsi.iaservice.assistant.AssistantService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ia/assistant")
public class AssistantController {

    private final AssistantService service;

    public AssistantController(AssistantService service) {
        this.service = service;
    }

    @PostMapping
    public AssistantResponse poser(@Valid @RequestBody AssistantRequest requete) {
        return new AssistantResponse(service.repondre(requete));
    }
}
