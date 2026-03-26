package com.itera.rag.splitter;

import org.springframework.ai.document.Document;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component("numberingSplitter")
public class NumberingDocumentSplitter implements DocumentSplitter {

    // Matches numbering like "1. ", "1.1. ", "1.2.3. " but not "№1." (document numbers)
    private static final Pattern NUM_PATTERN = Pattern.compile("(?m)^((?:\\d+\\.)+)\\s");

    @Override
    public String getName() {
        return "Numbering split";
    }

    @Override
    public List<Document> split(String text, String documentName, int chunkSize) {
        Matcher matcher = NUM_PATTERN.matcher(text);
        List<int[]> sections = new ArrayList<>();
        while (matcher.find()) {
            // Filter out cases where the number follows "№"
            int start = matcher.start();
            if (start > 0) {
                String before = text.substring(Math.max(0, start - 3), start).strip();
                if (before.endsWith("№")) continue;
            }
            sections.add(new int[]{start});
        }

        if (sections.isEmpty()) {
            return fallback(text, documentName, chunkSize);
        }

        List<Document> docs = new ArrayList<>();
        for (int i = 0; i < sections.size(); i++) {
            int start = sections.get(i)[0];
            int end = (i + 1 < sections.size()) ? sections.get(i + 1)[0] : text.length();
            String sectionText = text.substring(start, end).strip();

            if (sectionText.length() <= chunkSize) {
                docs.add(new Document(sectionText, buildMeta(documentName, sectionText, docs.size())));
            } else {
                // Split long sections by word boundary near chunkSize
                docs.addAll(splitByWords(sectionText, documentName, chunkSize, docs.size()));
            }
        }
        return docs;
    }

    private List<Document> splitByWords(String text, String documentName, int chunkSize, int startIdx) {
        List<Document> chunks = new ArrayList<>();
        int start = 0;
        int idx = startIdx;
        while (start < text.length()) {
            int end = Math.min(start + chunkSize, text.length());
            if (end < text.length()) {
                // Find word boundary
                int wordEnd = text.lastIndexOf(' ', end);
                if (wordEnd > start) end = wordEnd;
            }
            chunks.add(new Document(text.substring(start, end).strip(), buildMeta(documentName, text, idx++)));
            start = end;
        }
        return chunks;
    }

    private List<Document> fallback(String text, String documentName, int chunkSize) {
        List<Document> docs = new ArrayList<>();
        int start = 0;
        int idx = 0;
        while (start < text.length()) {
            int end = Math.min(start + chunkSize, text.length());
            docs.add(new Document(text.substring(start, end), buildMeta(documentName, "", idx)));
            start += chunkSize - 100;
            idx++;
        }
        return docs;
    }

    private Map<String, Object> buildMeta(String documentName, String sectionText, int chunkIndex) {
        Map<String, Object> meta = new HashMap<>();
        meta.put("document", documentName);
        meta.put("chunkIndex", chunkIndex);
        // Extract article number from start of section
        Matcher m = NUM_PATTERN.matcher(sectionText);
        if (m.find()) {
            meta.put("article", m.group(1));
        }
        return meta;
    }
}
