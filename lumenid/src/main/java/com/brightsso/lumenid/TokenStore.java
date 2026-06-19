package com.brightsso.lumenid;

import java.util.Optional;

public interface TokenStore {

    void save(String key, String accessToken, String refreshToken);

    Optional<String> getAccessToken(String key);

    Optional<String> getRefreshToken(String key);

    void clear(String key);
}
