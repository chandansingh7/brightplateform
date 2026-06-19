package com.brightsso.gate.oauth.controller;

import com.brightsso.auth.exception.AuthException;
import com.brightsso.auth.mfa.MfaType;
import com.brightsso.gate.oauth.service.OAuth2AuthorizationService;
import com.brightsso.gate.security.RequestContext;
import com.brightsso.identity.audit.AuditContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.IOException;
import java.net.URI;

@Controller
public class MfaLoginController {

    private final OAuth2AuthorizationService authorizationService;

    public MfaLoginController(OAuth2AuthorizationService authorizationService) {
        this.authorizationService = authorizationService;
    }

    @GetMapping("/login/mfa")
    public String mfaPage(
            @RequestParam(value = "error", required = false) String error,
            HttpSession session,
            Model model
    ) {
        if (authorizationService.pendingUserId(session) == null) {
            return "redirect:/login?error=missing_mfa_session";
        }

        MfaType mfaType = authorizationService.pendingMfaType(session);
        model.addAttribute("mfaType", mfaType.name());
        model.addAttribute("mfaPrompt", mfaPrompt(mfaType));
        model.addAttribute("canResend", mfaType == MfaType.EMAIL_OTP || mfaType == MfaType.SMS_OTP);
        if ("invalid_code".equals(error)) {
            model.addAttribute("error", "Invalid or expired code.");
        }
        if ("resent".equals(error)) {
            model.addAttribute("message", "A new code was sent.");
        }
        return "login-mfa";
    }

    @PostMapping("/login/mfa")
    public void verifyMfa(
            @RequestParam("code") String code,
            HttpServletRequest request,
            HttpSession session,
            HttpServletResponse response
    ) throws IOException {
        AuditContext auditContext = AuditContext.anonymous(
                RequestContext.clientIp(request),
                request.getHeader("User-Agent")
        );

        try {
            authorizationService.verifyMfaAndCreateSession(session, code, auditContext);
        } catch (AuthException ex) {
            response.sendRedirect("/login/mfa?error=invalid_code");
            return;
        }

        URI redirect = authorizationService.postLoginRedirect(session);
        response.sendRedirect(redirect.toString());
    }

    @PostMapping("/login/mfa/resend")
    public void resendMfa(HttpSession session, HttpServletResponse response) throws IOException {
        try {
            authorizationService.resendMfaCode(session);
            response.sendRedirect("/login/mfa?error=resent");
        } catch (AuthException ex) {
            response.sendRedirect("/login/mfa?error=invalid_code");
        }
    }

    private static String mfaPrompt(MfaType mfaType) {
        return switch (mfaType) {
            case EMAIL_OTP -> "Enter the 6-digit code sent to your email.";
            case SMS_OTP -> "Enter the 6-digit code sent to your phone.";
            case TOTP -> "Enter the 6-digit code from your authenticator app.";
        };
    }
}
