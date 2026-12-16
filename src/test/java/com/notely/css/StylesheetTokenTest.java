package com.notely.css;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StylesheetTokenTest {
    private static final Pattern ROOT_BLOCK = Pattern.compile("(?s)\\.root\\s*\\{(.*?)\\}");
    private static final Pattern DECLARATION = Pattern.compile("(?m)^\\s*(-notely-[a-z0-9-]+)\\s*:");
    private static final Pattern VALUE = Pattern.compile("(?m):([^;]+);");
    private static final Pattern TOKEN = Pattern.compile("-notely-[a-z0-9-]+");

    @Test void everyLookedUpColorHasStandaloneLightAndDarkDefinitions() throws IOException {
        String base = stylesheet("style.css");
        String root = match(ROOT_BLOCK, base);
        Set<String> rootDefinitions = definitions(root);
        Set<String> used = references(base);
        Set<String> lightDefinitions = definitions(stylesheet("light-theme.css"));
        Set<String> darkDefinitions = definitions(stylesheet("dark-theme.css"));

        Set<String> missingRoot = missing(used, rootDefinitions);
        Set<String> missingLight = missing(used, lightDefinitions);
        Set<String> missingDark = missing(used, darkDefinitions);
        assertTrue(missingRoot.isEmpty(), "style.css .root is missing tokens: " + missingRoot);
        assertTrue(missingLight.isEmpty(), "light-theme.css is missing tokens: " + missingLight);
        assertTrue(missingDark.isEmpty(), "dark-theme.css is missing tokens: " + missingDark);
    }

    private String stylesheet(String file) throws IOException {
        return Files.readString(Path.of("src/main/resources/com/notely/css", file));
    }

    private String match(Pattern pattern, String content) {
        Matcher matcher = pattern.matcher(content);
        if (!matcher.find()) throw new AssertionError("Missing .root block");
        return matcher.group(1);
    }

    private Set<String> definitions(String content) {
        Set<String> result = new HashSet<>();
        Matcher matcher = DECLARATION.matcher(content);
        while (matcher.find()) result.add(matcher.group(1));
        return result;
    }

    private Set<String> references(String content) {
        Set<String> result = new HashSet<>();
        Matcher values = VALUE.matcher(content);
        while (values.find()) {
            Matcher tokens = TOKEN.matcher(values.group(1));
            while (tokens.find()) result.add(tokens.group());
        }
        return result;
    }

    private Set<String> missing(Set<String> required, Set<String> provided) {
        Set<String> result = new HashSet<>(required);
        result.removeAll(provided);
        return result;
    }
}
