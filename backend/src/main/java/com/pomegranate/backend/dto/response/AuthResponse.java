package com.pomegranate.backend.dto.response;

public class AuthResponse {

    private String token;
    private String tokenType = "Bearer";
    private long expiresInHours;
    private UserProfileResponse user;

    public AuthResponse() {}

    public AuthResponse(String token, long expiresInHours, UserProfileResponse user) {
        this.token = token;
        this.tokenType = "Bearer";
        this.expiresInHours = expiresInHours;
        this.user = user;
    }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public String getTokenType() { return tokenType; }
    public void setTokenType(String tokenType) { this.tokenType = tokenType; }

    public long getExpiresInHours() { return expiresInHours; }
    public void setExpiresInHours(long expiresInHours) { this.expiresInHours = expiresInHours; }

    public UserProfileResponse getUser() { return user; }
    public void setUser(UserProfileResponse user) { this.user = user; }
}
