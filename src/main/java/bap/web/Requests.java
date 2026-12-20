package bap.web;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Reads what the page sends: form fields, and the player's cookie. */
final class Requests {
    /** The cookie that holds the player's id. */
    static final String COOKIE = "bap-player";
    /** The browser keeps the player's id for 365 days from the last sign-up. */
    static final int COOKIE_DAYS = 365;

    private Requests() {}

    /** The fields of a form sent as application/x-www-form-urlencoded. */
    static Map<String, String> form(String body) {
        Map<String, String> fields = new HashMap<>();
        for (String pair : body.split("&")) {
            if (pair.isEmpty()) continue;
            int eq = pair.indexOf('=');
            String name = eq < 0 ? pair : pair.substring(0, eq);
            String value = eq < 0 ? "" : pair.substring(eq + 1);
            fields.put(URLDecoder.decode(name, StandardCharsets.UTF_8), URLDecoder.decode(value, StandardCharsets.UTF_8));
        }
        return fields;
    }

    /** The player's id from a Cookie header, or null. */
    static String playerId(String cookieHeader) {
        if (cookieHeader == null) return null;
        for (String part : cookieHeader.split(";")) {
            String c = part.strip();
            if (c.startsWith(COOKIE + "=")) return c.substring(COOKIE.length() + 1);
        }
        return null;
    }

    /** The Set-Cookie header that gives the browser the player's id. */
    static String playerCookie(String id) {
        return COOKIE + "=" + id + "; Path=/; Max-Age=" + (COOKIE_DAYS * 24 * 60 * 60) + "; HttpOnly; SameSite=Strict";
    }
}
