package com.itera.model;

public enum InferenceProvider {

    HUGGING_FACE("HuggingFace Inference API"),
    OPENAI("OpenAI API");

    private final String displayName;

    InferenceProvider(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
