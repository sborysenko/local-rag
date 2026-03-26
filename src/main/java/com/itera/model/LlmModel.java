package com.itera.model;

import java.util.Arrays;
import java.util.Optional;

public enum LlmModel {

    MIXTRAL_8X7B(
            "mixtral-8x7b",
            "mistralai/Mixtral-8x7B-Instruct-v0.1",
            InferenceProvider.HUGGING_FACE
    ),
    LLAMA_3_8B(
            "llama-3-8b",
            "meta-llama/Llama-3-8B-Instruct",
            InferenceProvider.HUGGING_FACE
    ),
    MISTRAL_7B(
            "mistral-7b",
            "mistralai/Mistral-7B-Instruct-v0.3",
            InferenceProvider.HUGGING_FACE
    ),
    PHI_3_MINI(
            "phi-3-mini",
            "microsoft/Phi-3-mini-4k-instruct",
            InferenceProvider.HUGGING_FACE
    );

    private final String code;
    private final String modelName;
    private final InferenceProvider inferenceProvider;

    LlmModel(String code, String modelName, InferenceProvider inferenceProvider) {
        this.code = code;
        this.modelName = modelName;
        this.inferenceProvider = inferenceProvider;
    }

    public String getCode() {
        return code;
    }

    public String getModelName() {
        return modelName;
    }

    public InferenceProvider getInferenceProvider() {
        return inferenceProvider;
    }

    public static Optional<LlmModel> fromCode(String code) {
        return Arrays.stream(values())
                .filter(m -> m.code.equals(code))
                .findFirst();
    }
}
