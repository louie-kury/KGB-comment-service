package com.louiekury.comment.adapter.in.web.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;

@Component
public class GatewayCommentAuthor {

    private final JwtParser jwtParser;

    public GatewayCommentAuthor(@Value("${INTERNAL_JWT_SECRET}") String secret) {
        this.jwtParser = Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))
                .requireIssuer("gateway")
                .requireAudience("comment-service")
                .build();
    }

    public UUID optionalAuthorUuid(WebRequest webRequest) {
        if (webRequest.getHeaderValues("X-Account-Id") == null && webRequest.getHeaderValues("X-Internal-Token") == null) {
            return null;
        }
        return requireAuthorUuid(webRequest);
    }

    public UUID requireAuthorUuid(WebRequest webRequest) {
        String accountId = singleHeader(webRequest, "X-Account-Id");
        String token = singleHeader(webRequest, "X-Internal-Token");
        try {
            Claims claims = jwtParser.parseSignedClaims(token).getPayload();
            UUID accountUuid = UUID.fromString(accountId);
            if (claims.getExpiration() == null || !accountUuid.toString().equalsIgnoreCase(accountId)
                    || !accountId.equals(claims.getSubject()) || !accountId.equals(claims.get("accountId"))) {
                throw unauthorized();
            }
            return accountUuid;
        } catch (JwtException | IllegalArgumentException exception) {
            throw unauthorized();
        }
    }

    private static String singleHeader(WebRequest webRequest, String name) {
        String[] values = webRequest.getHeaderValues(name);
        if (values == null || values.length != 1 || values[0].isBlank()) {
            throw unauthorized();
        }
        return values[0];
    }

    private static ResponseStatusException unauthorized() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
    }
}
