package com.otakuhub.util;

public class ApiDataCleaner {

    /** Turn an AniList description (light HTML) into plain text. */
    public static String cleanSynopsis(String synopsis) {

        if (synopsis == null) return "";

        // Line breaks, then drop the remaining tags (<i>, <b>, ...)
        synopsis = synopsis.replaceAll("(?i)<br\\s*/?>", "\n");
        synopsis = synopsis.replaceAll("<[^>]+>", "");

        // Common HTML entities (&amp; last so "&amp;quot;" stays literal)
        synopsis = synopsis
                .replace("&quot;", "\"")
                .replace("&#039;", "'")
                .replace("&apos;", "'")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&mdash;", "—")
                .replace("&ndash;", "–")
                .replace("&hellip;", "…")
                .replace("&nbsp;", " ")
                .replace("&amp;", "&");

        // Credits appended to the text: "(Source: Crunchyroll)", "[Written by MAL Rewrite]"
        synopsis = synopsis.replaceAll("\\(Source:[^)]*\\)", "");
        synopsis = synopsis.replaceAll("\\[Written by.*?\\]", "");

        // Replace multiple newlines with a single newline
        synopsis = synopsis.replaceAll("[ \\t]*\\n[\\s]*", "\n");

        return synopsis.trim();
    }

}
