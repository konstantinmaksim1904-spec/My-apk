package com.example.myapk;

import java.net.URI;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Links {
    static final String HOME = "https://www.instagram.com/";
    private static final Pattern URL = Pattern.compile("https://[^\\s<>\\\"']+", Pattern.CASE_INSENSITIVE);
    private static final Pattern PATH = Pattern.compile("/(?:[A-Za-z0-9_.]{1,30}/?|(?:p|reel|tv)/[A-Za-z0-9_-]{1,128}/?)?");
    static String canonical(String value) {
        if (value == null || value.length() > 8192) return null;
        Matcher m = URL.matcher(value.trim());
        while (m.find()) {
            try {
                URI u = new URI(m.group().replaceAll("[),.;]+$", ""));
                String host = u.getHost();
                if (!"https".equalsIgnoreCase(u.getScheme()) || host == null || u.getRawUserInfo() != null || u.getPort() != -1) continue;
                if (!host.equalsIgnoreCase("instagram.com") && !host.equalsIgnoreCase("www.instagram.com")) continue;
                String path = u.getRawPath();
                if (path == null || path.isEmpty()) path = "/";
                if (!PATH.matcher(path).matches() || path.contains("..")) continue;
                if (!path.endsWith("/")) path += "/";
                return "https://www.instagram.com" + path;
            } catch (Exception ignored) { }
        }
        return null;
    }
    static String directMedia(String value) {
        try {
            if (value == null || value.length() > 8192) return null;
            URI u = new URI(value.trim());
            String host = u.getHost();
            if (!"https".equalsIgnoreCase(u.getScheme()) || host == null || u.getRawUserInfo() != null || u.getPort() != -1) return null;
            host = host.toLowerCase(Locale.ROOT);
            if (!(host.equals("cdninstagram.com") || host.endsWith(".cdninstagram.com") || host.equals("fbcdn.net") || host.endsWith(".fbcdn.net"))) return null;
            String path = u.getPath().toLowerCase(Locale.ROOT);
            if (!(path.endsWith(".mp4") || path.endsWith(".jpg") || path.endsWith(".jpeg") || path.endsWith(".png") || path.endsWith(".webp"))) return null;
            return u.toASCIIString();
        } catch (Exception ignored) { return null; }
    }
}
