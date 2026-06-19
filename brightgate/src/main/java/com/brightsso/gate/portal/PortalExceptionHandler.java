package com.brightsso.gate.portal;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice(basePackages = "com.brightsso.gate.portal")
public class PortalExceptionHandler {

    @ExceptionHandler(PortalAccessDeniedException.class)
    public String accessDenied() {
        return "redirect:/portal?error=access_denied";
    }
}
