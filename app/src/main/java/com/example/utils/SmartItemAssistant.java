package com.example.utils;

import android.content.Context;
import android.net.Uri;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * On-device AI assistant combining Google ML Kit Text Recognition (OCR)
 * and intelligent keyword-based category & title suggestions for item reports.
 */
public final class SmartItemAssistant {

    public interface OcrCallback {
        void onSuccess(@NonNull String extractedText, @Nullable String suggestedCategory, @Nullable String suggestedTitle);

        void onNoTextDetected();

        void onError(@NonNull String message);
    }

    private static final Map<String, String[]> CATEGORY_KEYWORDS = new LinkedHashMap<>();

    static {
        CATEGORY_KEYWORDS.put("ID & Cards", new String[]{
                "student id", "id card", "campus card", "university", "badge", "passport",
                "driver license", "license", "credit card", "debit card", "library card", "card", "sid"
        });
        CATEGORY_KEYWORDS.put("Electronics", new String[]{
                "macbook", "laptop", "charger", "usb-c", "usb", "iphone", "samsung", "phone",
                "airpods", "earbuds", "headphones", "calculator", "ti-84", "ipad", "tablet",
                "smartwatch", "camera", "powerbank", "flash drive", "ssd", "mouse", "keyboard", "apple"
        });
        CATEGORY_KEYWORDS.put("Books & Notes", new String[]{
                "textbook", "book", "notebook", "binder", "algorithms", "calculus", "chemistry",
                "physics", "edition", "isbn", "chapter", "notes", "journal", "workbook", "manual"
        });
        CATEGORY_KEYWORDS.put("Keys & Bags", new String[]{
                "keyring", "lanyard", "key", "keys", "backpack", "bag", "duffel", "tote",
                "wallet", "purse", "dorm key", "padlock", "lock", "pouch"
        });
        CATEGORY_KEYWORDS.put("Accessories", new String[]{
                "hydroflask", "water bottle", "bottle", "thermos", "sunglasses", "glasses",
                "umbrella", "jacket", "hoodie", "scarf", "hat", "cap", "watch", "ring"
        });
    }

    private SmartItemAssistant() {
    }

    public static void extractTextFromImage(
            @NonNull Context context,
            @NonNull Uri imageUri,
            @NonNull OcrCallback callback
    ) {
        try {
            InputImage image = InputImage.fromFilePath(context, imageUri);
            TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            recognizer.process(image)
                    .addOnSuccessListener(visionText -> {
                        try {
                            recognizer.close();
                        } catch (Exception ignored) {
                        }
                        String cleaned = cleanupRecognizedText(visionText != null ? visionText.getText() : "");
                        if (TextUtils.isEmpty(cleaned)) {
                            callback.onNoTextDetected();
                            return;
                        }
                        String category = suggestCategory(cleaned);
                        String title = suggestTitleFromText(cleaned);
                        callback.onSuccess(cleaned, category, title);
                    })
                    .addOnFailureListener(e -> {
                        try {
                            recognizer.close();
                        } catch (Exception ignored) {
                        }
                        String msg = e.getLocalizedMessage();
                        callback.onError(msg != null ? msg : "OCR unavailable");
                    });
        } catch (Exception e) {
            String msg = e.getLocalizedMessage();
            callback.onError(msg != null ? msg : "Unable to read image");
        }
    }

    @NonNull
    public static String cleanupRecognizedText(@Nullable String rawText) {
        if (rawText == null) return "";
        String[] lines = rawText.split("\\r?\\n");
        StringBuilder sb = new StringBuilder();
        for (String line : lines) {
            String trimmed = line.trim().replaceAll("\\s{2,}", " ");
            if (!trimmed.isEmpty()) {
                if (sb.length() > 0) sb.append('\n');
                sb.append(trimmed);
            }
        }
        return sb.toString().trim();
    }

    /**
     * Suggests the best matching CampusLostFound category based on OCR text or typed description.
     */
    @Nullable
    public static String suggestCategory(@Nullable String inputText) {
        if (inputText == null || inputText.trim().isEmpty()) {
            return null;
        }
        String normalized = inputText.toLowerCase(Locale.US);
        String bestCategory = null;
        int bestScore = 0;

        for (Map.Entry<String, String[]> entry : CATEGORY_KEYWORDS.entrySet()) {
            int score = 0;
            for (String keyword : entry.getValue()) {
                if (normalized.contains(keyword)) {
                    // Weight multi-word matches higher than single short tokens
                    score += keyword.contains(" ") ? 3 : 2;
                }
            }
            if (score > bestScore) {
                bestScore = score;
                bestCategory = entry.getKey();
            }
        }
        return bestScore > 0 ? bestCategory : null;
    }

    @Nullable
    public static String suggestTitleFromText(@Nullable String cleanedText) {
        if (cleanedText == null || cleanedText.trim().isEmpty()) {
            return null;
        }
        String[] lines = cleanedText.split("\\r?\\n");
        for (String line : lines) {
            String candidate = line.trim();
            if (candidate.length() >= 4 && candidate.length() <= 48) {
                return candidate;
            }
        }
        String single = cleanedText.replace('\n', ' ').trim();
        return single.length() > 48 ? single.substring(0, 48).trim() : single;
    }
}
