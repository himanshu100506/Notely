package com.notely.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Extracts readable text from the block JSON stored in a note. */
public final class NoteContentPreview {
    private NoteContentPreview() { }

    public static String extractPlainText(String content) {
        if (content == null || content.isBlank()) return "";
        String trimmed = content.trim();
        if (!trimmed.startsWith("{")) return content;
        try {
            JsonElement parsed = JsonParser.parseString(trimmed);
            if (!parsed.isJsonObject()) return "";
            JsonArray blocks = parsed.getAsJsonObject().getAsJsonArray("blocks");
            if (blocks == null) return "";
            StringBuilder text = new StringBuilder();
            for (JsonElement element : blocks) {
                if (element == null || !element.isJsonObject()) continue;
                JsonObject block = element.getAsJsonObject();
                String type = stringValue(block.get("type"));
                if ("checklist".equals(type)) appendChecklist(text, block.getAsJsonArray("checklist"));
                else if ("bullet".equals(type) || "numbered".equals(type)) appendItems(text, block.getAsJsonArray("items"));
                else append(text, stringValue(block.get("text")));
            }
            return text.toString().strip();
        } catch (RuntimeException ignored) {
            return "";
        }
    }

    public static String firstNonEmptyLine(String content) {
        String plain = extractPlainText(content);
        if (plain.isEmpty()) return "";
        for (String line : plain.split("\\R")) {
            if (!line.isBlank()) return line.strip();
        }
        return "";
    }

    public static String preview(String content, int maxCharacters) {
        if (maxCharacters <= 0) return "";
        return previewText(extractPlainText(content), maxCharacters);
    }

    /** Builds a preview after the first non-empty content line used as a fallback title. */
    public static String previewAfterFirstNonEmptyLine(String content, int maxCharacters) {
        if (maxCharacters <= 0) return "";
        String[] lines = extractPlainText(content).split("\\R", -1);
        StringBuilder remaining = new StringBuilder();
        boolean skippedTitle = false;
        for (String line : lines) {
            if (!skippedTitle && !line.isBlank()) {
                skippedTitle = true;
                continue;
            }
            if (skippedTitle) {
                if (!remaining.isEmpty()) remaining.append(' ');
                remaining.append(line);
            }
        }
        return previewText(remaining.toString(), maxCharacters);
    }

    private static String previewText(String text, int maxCharacters) {
        String plain = text.replaceAll("\\s+", " ").strip();
        if (plain.length() <= maxCharacters) return plain;
        if (maxCharacters <= 3) return plain.substring(0, maxCharacters);
        return plain.substring(0, maxCharacters - 3).stripTrailing() + "...";
    }

    private static void appendItems(StringBuilder out, JsonArray items) {
        if (items == null) return;
        for (JsonElement item : items) append(out, stringValue(item));
    }

    private static void appendChecklist(StringBuilder out, JsonArray items) {
        if (items == null) return;
        for (JsonElement item : items) {
            if (item != null && item.isJsonObject()) append(out, stringValue(item.getAsJsonObject().get("text")));
        }
    }

    private static void append(StringBuilder out, String value) {
        if (value == null || value.isBlank()) return;
        if (!out.isEmpty()) out.append('\n');
        out.append(value.strip());
    }

    private static String stringValue(JsonElement value) {
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()
                ? value.getAsString() : "";
    }
}
