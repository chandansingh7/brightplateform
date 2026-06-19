package com.brightsso.auth.mfa;

public interface SmsService {

    void sendOtp(String phoneNumber, String code);
}
