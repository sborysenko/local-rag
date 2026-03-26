package com.itera.rag.splitter;

import org.springframework.ai.document.Document;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component("articleSplitter")
public class ArticleDocumentSplitter implements DocumentSplitter {

    private static final Pattern ARTICLE_PATTERN = Pattern.compile("Стаття\\s+(\\d+)\\.");
    private static final Pattern SENTENCE_END = Pattern.compile("(?<=[;.])\\r?\\n|(?<=[;.])\\s{2,}");

    @Override
    public String getName() {
        return "Article split";
    }

    @Override
    public List<Document> split(String text, String documentName, int chunkSize) {
        Matcher matcher = ARTICLE_PATTERN.matcher(text);
        List<int[]> articles = new ArrayList<>(); // [start, articleNum]
        while (matcher.find()) {
            articles.add(new int[]{matcher.start(), Integer.parseInt(matcher.group(1))});
        }

        if (articles.isEmpty()) {
            // Fallback to simple chunking if no articles found
            return fallback(text, documentName, chunkSize);
        }

        List<Document> docs = new ArrayList<>();
        for (int i = 0; i < articles.size(); i++) {
            int start = articles.get(i)[0];
            int articleNum = articles.get(i)[1];
            int end = (i + 1 < articles.size()) ? articles.get(i + 1)[0] : text.length();
            String articleText = text.substring(start, end).strip();

            if (articleText.length() <= chunkSize) {
                docs.add(new Document(articleText, buildMeta(documentName, articleNum, docs.size())));
            } else {
                docs.addAll(splitArticle(articleText, documentName, articleNum, chunkSize, docs.size()));
            }
        }
        return docs;
    }

    private List<Document> splitArticle(String text, String documentName, int articleNum, int chunkSize, int startIndex) {
        String[] sentences = SENTENCE_END.split(text);
        List<Document> chunks = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int idx = startIndex;

        for (String sentence : sentences) {
            String s = sentence.strip();
            if (s.isEmpty()) continue;
            if (!current.isEmpty() && current.length() + s.length() + 1 > chunkSize) {
                chunks.add(new Document(current.toString().strip(), buildMeta(documentName, articleNum, idx++)));
                current = new StringBuilder();
            }
            if (!current.isEmpty()) current.append(' ');
            current.append(s);
        }
        if (!current.isEmpty()) {
            chunks.add(new Document(current.toString().strip(), buildMeta(documentName, articleNum, idx)));
        }
        return chunks;
    }

    private List<Document> fallback(String text, String documentName, int chunkSize) {
        List<Document> docs = new ArrayList<>();
        int start = 0;
        int idx = 0;
        while (start < text.length()) {
            int end = Math.min(start + chunkSize, text.length());
            docs.add(new Document(text.substring(start, end), buildMeta(documentName, idx, idx)));
            start += chunkSize - 100;
            idx++;
        }
        return docs;
    }

    private Map<String, Object> buildMeta(String documentName, int article, int chunkIndex) {
        Map<String, Object> meta = new HashMap<>();
        meta.put("document", documentName);
        meta.put("article", article);
        meta.put("chunkIndex", chunkIndex);
        return meta;
    }
}
