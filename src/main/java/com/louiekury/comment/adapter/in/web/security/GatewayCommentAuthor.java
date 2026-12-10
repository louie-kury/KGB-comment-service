package com.louiekury.comment.adapter.in.web.security;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;

@Component
public class GatewayCommentAuthor {

    public UUID optionalAuthorUuid(WebRequest webRequest) {
        String[] accountIds = webRequest.getHeaderValues("X-Account-Id");
        if (accountIds == null) {
            return null;
        }
        if (accountIds.length != 1) {
            throw unauthorized();
        }
        String accountId = accountIds[0];
        try {
            UUID accountUuid = UUID.fromString(accountId);
            if (!accountUuid.toString().equalsIgnoreCase(accountId)) {
                throw unauthorized();
            }
            return accountUuid;
        } catch (IllegalArgumentException exception) {
            throw unauthorized();
        }
    }

    public UUID requireAuthorUuid(WebRequest webRequest) {
        UUID accountUuid = optionalAuthorUuid(webRequest);
        if (accountUuid == null) {
            throw unauthorized();
        }
        return accountUuid;
    }

    private static ResponseStatusException unauthorized() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
    }
}
