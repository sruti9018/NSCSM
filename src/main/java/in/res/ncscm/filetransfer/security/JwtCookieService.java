package in.res.ncscm.filetransfer.security;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Reads and writes the JWT as an HttpOnly cookie. HttpOnly prevents browser
 * JavaScript from reading the token, which reduces the impact of XSS.
 */
@Service
public class JwtCookieService {

    private final String cookieName;
    private final boolean secure;
    private final long expirationMs;

    public JwtCookieService(@Value("${security.jwt.cookie-name:jwt}") String cookieName,
                            @Value("${security.jwt.cookie-secure:false}") boolean secure,
                            @Value("${security.jwt.expiration-ms:86400000}") long expirationMs) {
        this.cookieName = cookieName;
        this.secure = secure;
        this.expirationMs = expirationMs;
    }

    public void write(HttpServletResponse response, String token) {
        ResponseCookie cookie = ResponseCookie.from(cookieName, token)
                .httpOnly(true)
                .secure(secure)
                .path("/")
                .sameSite("Lax")
                .maxAge(Duration.ofMillis(expirationMs))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    public void clear(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(cookieName, "")
                .httpOnly(true)
                .secure(secure)
                .path("/")
                .sameSite("Lax")
                .maxAge(Duration.ZERO)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    public String extract(HttpServletRequest request) {
        if (request.getCookies() == null) {
            return null;
        }
        for (Cookie cookie : request.getCookies()) {
            if (cookieName.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
