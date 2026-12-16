package com.otakuhub.util;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import javafx.application.HostServices;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;

/**
 * Opens trailer and streaming links from AniList in the user's browser.
 * Only https links are opened, and never through a shell.
 */
public final class LinkOpener {

    private static final System.Logger LOGGER = System.getLogger(LinkOpener.class.getName());

    private static final boolean IS_WSL = detectWsl();

    private static HostServices hostServices;

    private LinkOpener() {
    }

    /** Called once by Main at startup. */
    public static void setHostServices(HostServices services) {
        hostServices = services;
    }

    /** True for a well-formed https URL with a host. */
    public static boolean isSafe(String url) {
        if (url == null || url.isBlank()) {
            return false;
        }
        try {
            URI uri = new URI(url);
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null;
        } catch (URISyntaxException e) {
            return false;
        }
    }

    /**
     * Open the link in the browser. Under WSL there is no Linux browser, so the Windows one is
     * reached through explorer.exe (URL passed as an argument, no shell). If nothing can open it,
     * the link is copied to the clipboard and onCopied runs.
     */
    public static void open(String url, Runnable onCopied) {

        if (!isSafe(url)) {
            LOGGER.log(System.Logger.Level.WARNING, "Refusing to open a non-https link");
            return;
        }

        if (IS_WSL) {
            try {
                new ProcessBuilder("explorer.exe", url).start();
                return;
            } catch (IOException e) {
                LOGGER.log(System.Logger.Level.WARNING, "explorer.exe could not open the link", e);
            }
        } else if (hostServices != null) {
            hostServices.showDocument(url);
            return;
        }

        ClipboardContent content = new ClipboardContent();
        content.putString(url);
        Clipboard.getSystemClipboard().setContent(content);
        onCopied.run();
    }

    private static boolean detectWsl() {
        try {
            return Files.readString(Path.of("/proc/version")).toLowerCase(Locale.ROOT).contains("microsoft");
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }
}
