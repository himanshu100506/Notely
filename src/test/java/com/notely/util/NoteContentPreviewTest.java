package com.notely.util;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NoteContentPreviewTest {
    @Test void emptyAndNullContentReturnEmptyText() {
        assertEquals("", NoteContentPreview.extractPlainText(null));
        assertEquals("", NoteContentPreview.extractPlainText("   "));
        assertEquals("", NoteContentPreview.preview("", 90));
    }

    @Test void extractsBlockTextAndFindsFirstNonEmptyLine() {
        String json = "{\"version\":1,\"blocks\":[{\"type\":\"paragraph\",\"text\":\"\"},{\"type\":\"h1\",\"text\":\"  Heading  \"},{\"type\":\"paragraph\",\"text\":\"Body\"}]}";
        assertEquals("Heading\nBody", NoteContentPreview.extractPlainText(json));
        assertEquals("Heading", NoteContentPreview.firstNonEmptyLine(json));
    }

    @Test void malformedJsonDoesNotThrowAndPreviewIsEllipsized() {
        assertDoesNotThrow(() -> NoteContentPreview.extractPlainText("{not valid json"));
        assertEquals("", NoteContentPreview.extractPlainText("{not valid json"));
        assertEquals("This...", NoteContentPreview.preview("This is a long preview", 8));
    }

    @Test void legacyPlainTextRemainsReadable() {
        assertEquals("legacy note", NoteContentPreview.preview("legacy\nnote", 90));
    }

    @Test void previewSkipsFallbackTitleAndUsesNextNonEmptyLine() {
        String content = "{\"blocks\":[{\"type\":\"paragraph\",\"text\":\"Title\"},{\"type\":\"paragraph\",\"text\":\"  \"},{\"type\":\"paragraph\",\"text\":\"Body line\"}]}";
        assertEquals("Body line", NoteContentPreview.previewAfterFirstNonEmptyLine(content, 90));
    }

    @Test void previewAfterFallbackTitleIsEmptyWhenThereIsNoNextLine() {
        assertEquals("", NoteContentPreview.previewAfterFirstNonEmptyLine(
                "{\"blocks\":[{\"type\":\"paragraph\",\"text\":\"Only title\"},{\"type\":\"paragraph\",\"text\":\" \"}]}", 90));
        assertEquals("", NoteContentPreview.previewAfterFirstNonEmptyLine("", 90));
    }
}
