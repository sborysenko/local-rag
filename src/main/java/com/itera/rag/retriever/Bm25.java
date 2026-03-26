package com.itera.rag.retriever;

import java.util.*;
import java.util.stream.Collectors;

public class Bm25 {

    private static final double K1 = 1.5;
    private static final double B = 0.75;

    private final List<List<String>> corpus;
    private final Map<String, Integer> df;
    private final double avgdl;
    private final int n;

    public Bm25(List<String> documents) {
        this.corpus = documents.stream().map(Bm25::tokenize).collect(Collectors.toList());
        this.n = corpus.size();
        this.df = new HashMap<>();
        for (List<String> tokens : corpus) {
            new HashSet<>(tokens).forEach(t -> df.merge(t, 1, Integer::sum));
        }
        this.avgdl = corpus.stream().mapToInt(List::size).average().orElse(1.0);
    }

    public double[] score(String query) {
        List<String> queryTokens = tokenize(query);
        double[] scores = new double[n];
        for (int i = 0; i < n; i++) {
            for (String term : queryTokens) {
                scores[i] += termScore(term, corpus.get(i));
            }
        }
        return scores;
    }

    private double termScore(String term, List<String> doc) {
        int tf = Collections.frequency(doc, term);
        if (tf == 0) return 0.0;
        int docFreq = df.getOrDefault(term, 0);
        double idf = Math.log((n - docFreq + 0.5) / (docFreq + 0.5) + 1.0);
        double tfNorm = (tf * (K1 + 1)) / (tf + K1 * (1 - B + B * doc.size() / avgdl));
        return idf * tfNorm;
    }

    public static List<String> tokenize(String text) {
        return Arrays.stream(text.toLowerCase().split("[\\s\\p{Punct}]+"))
                .filter(t -> t.length() > 2)
                .collect(Collectors.toList());
    }
}
