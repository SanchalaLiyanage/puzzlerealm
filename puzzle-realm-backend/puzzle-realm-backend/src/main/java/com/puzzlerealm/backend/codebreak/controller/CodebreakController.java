package com.puzzlerealm.backend.codebreak.controller;

import com.puzzlerealm.backend.codebreak.api.CodebreakApi;
import com.puzzlerealm.backend.codebreak.dto.*;
import com.puzzlerealm.backend.codebreak.service.CodebreakGuessService;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CodebreakController implements CodebreakApi {
    private final CodebreakGuessService service;

    public CodebreakController(CodebreakGuessService service) {
        this.service = service;
    }

    public CodebreakRoundResponse round(UUID sessionId) {
        return service.round(sessionId);
    }

    public CodebreakGuessResponse submit(UUID sessionId, CodebreakGuessRequest request) {
        return service.submit(sessionId, request);
    }

    public List<CodebreakGuessResponse> history(UUID sessionId) {
        return service.history(sessionId);
    }
}
