package com.courseqa.document;

public final class TextNormalizer {

    private TextNormalizer() {
    }

    public static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        String text = raw.replace("\r\n", "\n").replace('\r', '\n').replace('\u00A0', ' ');
        text = text.replaceAll("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F]", "");
        text = text.replace("\t", " ");
        String[] lines = text.split("\n", -1);
        StringBuilder normalizedLines = new StringBuilder(text.length());
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) {
                normalizedLines.append('\n');
            }
            normalizedLines.append(lines[i].stripTrailing());
        }
        String result = normalizedLines.toString().replaceAll("\\n{3,}", "\n\n");
        return result.strip();
    }

    public static int meaningfulLength(String text) {
        if (text == null) {
            return 0;
        }
        return text.replaceAll("\\s+", "").length();
    }
}
