package com.brightsso.lumenid;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class InMemoryTokenStore implements TokenStore {

    private final Map<String, StoredTokens> tokens = new HashMap<>();

    @Override
    public void save(String key, String accessToken, String refreshToken) {
        tokens.put(key, new StoredTokens(accessToken, refreshToken));
    }

    @Override
    public Optional<String> getAccessToken(String key) {
        return Optional.ofNullable(tokens.get(key)).map(StoredTokens::accessToken);
    }

    @Override
    public Optional<String> getRefreshToken(String key) {
        return Optional.ofNullable(tokens.get(key)).map(StoredTokens::refreshToken);
    }

    @Override
    public void clear(String key) {
        tokens.remove(key);
    }

    private record StoredTokens(String accessToken, String refreshToken) {
    }
}
