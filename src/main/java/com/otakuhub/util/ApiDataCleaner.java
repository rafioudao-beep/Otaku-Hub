package com.otakuhub.util;

public class ApiDataCleaner {
    
    public static String cleanSynopsis(String synopsis) {

        if (synopsis == null) return "";

        synopsis = synopsis.replaceAll("\\[Written by.*?\\]", "");

        // Replace multiple newlines with a single newline
        synopsis = synopsis.replaceAll("\\n{2,}", "\n");

        return synopsis.trim();
    }

}
