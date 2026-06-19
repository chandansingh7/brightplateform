package com.brightsso.gate.oauth.controller;

import com.brightsso.auth.password.PasswordResetService;
import com.brightsso.gate.security.RequestContext;
import com.brightsso.identity.audit.AuditContext;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class PasswordResetController {

    private final PasswordResetService passwordResetService;

    public PasswordResetController(PasswordResetService passwordResetService) {
        this.passwordResetService = passwordResetService;
    }

    @GetMapping("/login/forgot")
    public String forgotPasswordPage(@RequestParam(value = "sent", required = false) Boolean sent, Model model) {
        if (sent != null && sent) {
            model.addAttribute("message", "If an account exists for that email, a reset link has been sent.");
        }
        return "login-forgot";
    }

    @PostMapping("/login/forgot")
    public String requestPasswordReset(
            @RequestParam("email") String email,
            HttpServletRequest request
    ) {
        AuditContext auditContext = AuditContext.anonymous(
                RequestContext.clientIp(request),
                request.getHeader("User-Agent")
        );
        passwordResetService.requestPasswordReset(email, auditContext);
        return "redirect:/login/forgot?sent=true";
    }

    @GetMapping("/login/reset")
    public String resetPasswordPage(@RequestParam(value = "token", required = false) String token, Model model) {
        if (token == null || !passwordResetService.isValidPasswordResetToken(token)) {
            model.addAttribute("error", "This reset link is invalid or has expired.");
            return "login-reset";
        }
        model.addAttribute("token", token);
        return "login-reset";
    }

    @PostMapping("/login/reset")
    public String resetPassword(
            @RequestParam("token") String token,
            @RequestParam("password") String password,
            @RequestParam("confirmPassword") String confirmPassword,
            HttpServletRequest request,
            Model model
    ) {
        if (!password.equals(confirmPassword)) {
            model.addAttribute("error", "Passwords do not match.");
            model.addAttribute("token", token);
            return "login-reset";
        }
        if (password.length() < 12) {
            model.addAttribute("error", "Password must be at least 12 characters.");
            model.addAttribute("token", token);
            return "login-reset";
        }

        AuditContext auditContext = AuditContext.anonymous(
                RequestContext.clientIp(request),
                request.getHeader("User-Agent")
        );
        try {
            passwordResetService.resetPassword(token, password, auditContext);
            return "redirect:/login?reset=success";
        } catch (Exception ex) {
            model.addAttribute("error", "This reset link is invalid or has expired.");
            return "login-reset";
        }
    }

    @GetMapping("/login/verify-email")
    public String verifyEmail(
            @RequestParam("token") String token,
            HttpServletRequest request,
            Model model
    ) {
        AuditContext auditContext = AuditContext.anonymous(
                RequestContext.clientIp(request),
                request.getHeader("User-Agent")
        );
        try {
            passwordResetService.verifyEmail(token, auditContext);
            model.addAttribute("message", "Email verified. You can sign in now.");
        } catch (Exception ex) {
            model.addAttribute("error", "This verification link is invalid or has expired.");
        }
        return "login-verify-email";
    }
}
