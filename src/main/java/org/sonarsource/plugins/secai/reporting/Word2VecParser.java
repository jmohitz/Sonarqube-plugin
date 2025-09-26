package org.sonarsource.plugins.secai.reporting;

import org.deeplearning4j.models.embeddings.loader.WordVectorSerializer;
import org.deeplearning4j.models.word2vec.Word2Vec;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.factory.Nd4j;

import java.io.File;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;

public class Word2VecParser {

    private static Word2Vec model;

    //model loading
    public static void loadModel(String path) throws Exception {
        if (model == null) {
            model = WordVectorSerializer.readWord2VecModel(new File(path));
            System.out.println("Word2Vec model loaded: " + path);
        }
    }

    //label to vector
    public static float[] labelToVector(String label) {
        if (model == null) throw new IllegalStateException("Model not loaded. Call loadModel() first.");

        List<String> tokens = simplePreprocess(label, 40);

        int dim = model.getLayerSize();
        INDArray sum = Nd4j.zeros(dim);
        int count = 0;

        for (String token : tokens) {
            if (model.hasWord(token)) {
                INDArray wordVec = Nd4j.create(model.getWordVector(token));
                sum.addi(wordVec);
                count++;
            }
        }

        if (count > 0) {
            INDArray mean = sum.div(count);
            return mean.toFloatVector();
        } else {
            return new float[dim]; // zero vector
        }
    }

    // -------------------
    // Optional: cosine similarity between two labels
    // -------------------
    public static double similarity(String label1, String label2) {
        float[] v1 = labelToVector(label1);
        float[] v2 = labelToVector(label2);

        INDArray a = Nd4j.create(v1);
        INDArray b = Nd4j.create(v2);

        double dot = a.mul(b).sumNumber().doubleValue();
        double norm = a.norm2Number().doubleValue() * b.norm2Number().doubleValue();

        return norm == 0 ? 0.0 : dot / norm;
    }

    // -------------------
    // Helpers
    // -------------------
    private static List<String> simplePreprocess(String text, int maxLen) {
        if (text == null) return List.of();

        text = stripOuterQuotes(text);

        String lower = text.toLowerCase();
        String deAccented = Normalizer.normalize(lower, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");

        String[] raw = deAccented.split("[^\\p{Alnum}]+");

        List<String> tokens = new ArrayList<>();
        for (String tok : raw) {
            if (tok.length() >= 2) {
                tokens.add(tok);
                if (tokens.size() >= maxLen) break;
            }
        }
        return tokens;
    }

    private static String stripOuterQuotes(String s) {
        String t = s.trim();
        if ((t.startsWith("\"") && t.endsWith("\"")) ||
                (t.startsWith("'") && t.endsWith("'"))) {
            return t.substring(1, t.length() - 1);
        }
        return t;
    }

}
