package com.itera.rag.splitter;

import org.springframework.ai.document.Document;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component("recursiveSplitter")
public class RecursiveDocumentSplitter implements DocumentSplitter {

    private static final List<String> SEPARATORS = List.of("\n\n", "\n", " ", "");
    private static final int OVERLAP = 100;

    @Override
    public String getName() {
        return "Recursive";
    }

    @Override
    public List<Document> split(String text, String documentName, int chunkSize) {
        List<String> rawChunks = splitText(text, SEPARATORS, chunkSize);
        List<Document> docs = new ArrayList<>();
        for (int i = 0; i < rawChunks.size(); i++) {
            docs.add(new Document(rawChunks.get(i), buildMeta(documentName, i)));
        }
        return docs;
    }

    private List<String> splitText(String text, List<String> separators, int chunkSize) {
        List<String> finalChunks = new ArrayList<>();
        String separator = separators.get(separators.size() - 1);
        List<String> newSeparators = null;
        for (int i = 0; i < separators.size(); i++) {
            String sep = separators.get(i);
            if (sep.isEmpty() || text.contains(sep)) {
                separator = sep;
                if (i + 1 < separators.size()) {
                    newSeparators = separators.subList(i + 1, separators.size());
                }
                break;
            }
        }

        List<String> splits = splitBySeparator(text, separator);
        List<String> goodSplits = new ArrayList<>();
        for (String split : splits) {
            if (split.length() <= chunkSize) {
                goodSplits.add(split);
            } else {
                if (!goodSplits.isEmpty()) {
                    finalChunks.addAll(mergeSplits(goodSplits, separator, chunkSize));
                    goodSplits.clear();
                }
                if (newSeparators == null || newSeparators.isEmpty()) {
                    finalChunks.add(split);
                } else {
                    finalChunks.addAll(splitText(split, newSeparators, chunkSize));
                }
            }
        }
        if (!goodSplits.isEmpty()) {
            finalChunks.addAll(mergeSplits(goodSplits, separator, chunkSize));
        }
        return finalChunks;
    }

    private List<String> splitBySeparator(String text, String separator) {
        if (separator.isEmpty()) {
            List<String> chars = new ArrayList<>();
            for (char c : text.toCharArray()) chars.add(String.valueOf(c));
            return chars;
        }
        return List.of(text.split(java.util.regex.Pattern.quote(separator), -1));
    }

    private List<String> mergeSplits(List<String> splits, String separator, int chunkSize) {
        List<String> merged = new ArrayList<>();
        List<String> current = new ArrayList<>();
        int currentLen = 0;
        for (String split : splits) {
            int splitLen = split.length();
            if (currentLen + splitLen + (current.isEmpty() ? 0 : separator.length()) > chunkSize) {
                if (!current.isEmpty()) {
                    merged.add(String.join(separator, current));
                    while (!current.isEmpty() && currentLen > OVERLAP) {
                        currentLen -= current.get(0).length() + separator.length();
                        current.remove(0);
                    }
                }
            }
            current.add(split);
            currentLen += splitLen + (current.size() > 1 ? separator.length() : 0);
        }
        if (!current.isEmpty()) {
            merged.add(String.join(separator, current));
        }
        return merged;
    }

    private Map<String, Object> buildMeta(String documentName, int index) {
        Map<String, Object> meta = new HashMap<>();
        meta.put("document", documentName);
        meta.put("chunkIndex", index);
        return meta;
    }
}
