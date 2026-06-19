package com.brightsso.auth.mfa;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(prefix = "bright.plateform.sms", name = "enabled", havingValue = "false", matchIfMissing = true)
public class LoggingSmsService implements SmsService {

    private static final Logger log = LoggerFactory.getLogger(LoggingSmsService.class);

    @Override
    public void sendOtp(String phoneNumber, String code) {
        log.info("SMS OTP (dev mode) to {} — code: {}", phoneNumber, code);
    }
}
