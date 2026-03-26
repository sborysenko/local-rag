package com.itera.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("app")
public record AppProperties(
        @DefaultValue("./database") String databaseRoot,
        @DefaultValue("./uploads") String uploadRoot,
        @DefaultValue("http://localhost:11434") String ollamaBaseUrl,
        @DefaultValue("changeme") String huggingfaceApiKey,
        @DefaultValue("changeme") String openaiApiKey,
        @DefaultValue("https://api.openai.com/v1") String openaiBaseUrl
) {}
