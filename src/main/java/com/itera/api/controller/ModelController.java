package com.itera.api.controller;

import com.itera.api.dto.LlmModelDto;
import com.itera.model.LlmModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/models")
public class ModelController {

    @GetMapping
    public ResponseEntity<List<LlmModelDto>> listModels() {
        List<LlmModelDto> models = Arrays.stream(LlmModel.values())
                .map(m -> new LlmModelDto(
                        m.getCode(),
                        m.getModelName(),
                        m.getInferenceProvider().getDisplayName()
                ))
                .toList();
        return ResponseEntity.ok(models);
    }
}
