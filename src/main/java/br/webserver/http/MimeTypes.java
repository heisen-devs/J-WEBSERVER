package br.webserver.http;

import java.util.Locale;
import java.util.Map;

/** Descobre o Content-Type a partir da extensão do arquivo. */
public final class MimeTypes {

    private static final String DEFAULT = "application/octet-stream";

    private static final Map<String, String> TYPES = Map.of(
            "html", "text/html; charset=utf-8",
            "css", "text/css; charset=utf-8",
            "js", "application/javascript; charset=utf-8",
            "png", "image/png",
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg",
            "gif", "image/gif",
            "ico", "image/x-icon",
            "txt", "text/plain; charset=utf-8"
    );

    private MimeTypes() { }

    public static String of(String fileName) {
        if (fileName == null) {
            return DEFAULT;
        }
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return DEFAULT;
        }
        String ext = fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
        return TYPES.getOrDefault(ext, DEFAULT);
    }
}
