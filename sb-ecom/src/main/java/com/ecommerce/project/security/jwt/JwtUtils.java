package com.ecommerce.project.security.jwt;

import com.ecommerce.project.security.services.UserDetailsImpl;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.WeakKeyException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;

import javax.crypto.SecretKey;
import java.util.Date;

@Component
public class JwtUtils {

    private static final Logger log = LoggerFactory.getLogger(JwtUtils.class);

    /** JWT validity window in milliseconds (e.g., 15 min = 900_000) */
    @Value("${spring.app.jwtExpirationMs}")
    private long jwtExpirationMs;

    @Value("${spring.ecom.app.jwtCookieName}")
    private String jwtCookie;

    /**
     * Base64-encoded secret for HMAC (HS256/HS384/HS512).
     * Must be strong enough; otherwise JJWT will throw WeakKeyException.
     */
    @Value("${spring.app.jwtSecret}")
    private String jwtSecretB64;

    /** Read JWT from the Authorization header as "Bearer <token>" */
//    public String getJwtFromHeader(HttpServletRequest request) {
//        String bearer = request.getHeader("Authorization");
//        if (bearer != null && bearer.startsWith("Bearer ")) {
//            return bearer.substring(7); // strip "Bearer "
//        }
//        return null;
//    }

    public String getJwtFromCookies(HttpServletRequest request) {
        Cookie cookie= WebUtils.getCookie(request, jwtCookie);
        if(cookie != null){
            System.out.println("COOKIE_NAME: "+cookie.getValue());
            return cookie.getValue();
        } else {
            return null;
        }
    }

    public ResponseCookie generateJwtCookie(UserDetailsImpl userPrincipal){
        String jwt=generateTokenFromUsername(userPrincipal.getUsername());
        ResponseCookie cookie=ResponseCookie.from(jwtCookie, jwt)
                .path("/api")
                .maxAge(24*60*60)
                .httpOnly(false)
                .build();
        return cookie;
    }


    /** Create a signed JWT from a UserDetails (subject = username). */
    public String generateTokenFromUsername(String username) {
        return Jwts.builder()
                .subject(username)
                .issuedAt(new Date())
                .expiration(new Date((new Date()).getTime() + jwtExpirationMs))
                .signWith(signingKey())            // JJWT picks HS algo based on key size
                .compact();
    }

    /** Extract username (the 'sub' claim) from a valid JWT. */
    public String getUsername(String token) {
        return Jwts.parser()
                .verifyWith(signingKey())          // verify signature
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    /** Validate signature, structure, and expiration. */
    public boolean validate(String token) {
        try {
            Jwts.parser()
                    .verifyWith(signingKey())
                    .build()
                    .parseSignedClaims(token);
            return true;
        } catch (MalformedJwtException e) {
            log.error("Invalid JWT: {}", e.getMessage());
        } catch (ExpiredJwtException e) {
            log.error("Expired JWT: {}", e.getMessage());
        } catch (UnsupportedJwtException e) {
            log.error("Unsupported JWT: {}", e.getMessage());
        } catch (IllegalArgumentException e) {
            log.error("JWT claims string is empty: {}", e.getMessage());
        } catch (WeakKeyException e) {
            log.error("JWT secret key too weak: {}", e.getMessage());
        }
        return false;
    }

    /** Build a SecretKey from the Base64-encoded secret string. */
    private SecretKey signingKey() {
        byte[] raw = Decoders.BASE64.decode(jwtSecretB64);
        return Keys.hmacShaKeyFor(raw);  // returns a SecretKey for HSxxx
    }
}
