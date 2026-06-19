package com.brightsso.gate.oauth.exception;

import com.brightsso.auth.exception.AuthException;
import com.brightsso.auth.exception.InvalidTokenException;
import com.brightsso.gate.oauth.dto.OAuth2ErrorResponse;
import com.brightsso.identity.exception.IdentityException;
import com.brightsso.identity.exception.InvalidClientException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackages = "com.brightsso.gate.oauth")
public class OAuth2ExceptionHandler {

    @ExceptionHandler(OAuth2Exception.class)
    public ResponseEntity<OAuth2ErrorResponse> handleOAuth2Exception(OAuth2Exception ex) {
        return ResponseEntity.badRequest().body(new OAuth2ErrorResponse(ex.getErrorCode(), ex.getMessage()));
    }

    @ExceptionHandler(InvalidClientException.class)
    public ResponseEntity<OAuth2ErrorResponse> handleInvalidClient(InvalidClientException ex) {
        return ResponseEntity.badRequest().body(new OAuth2ErrorResponse("invalid_client", ex.getMessage()));
    }

    @ExceptionHandler({InvalidTokenException.class, AuthException.class})
    public ResponseEntity<OAuth2ErrorResponse> handleInvalidGrant(AuthException ex) {
        return ResponseEntity.badRequest().body(new OAuth2ErrorResponse("invalid_grant", ex.getMessage()));
    }

    @ExceptionHandler(IdentityException.class)
    public ResponseEntity<OAuth2ErrorResponse> handleIdentityException(IdentityException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new OAuth2ErrorResponse("invalid_request", ex.getMessage()));
    }
}
