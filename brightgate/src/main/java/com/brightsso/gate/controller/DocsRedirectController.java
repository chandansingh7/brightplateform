package com.brightsso.gate.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DocsRedirectController {

    @GetMapping({"/docs", "/api-docs"})
    public String redirectToSwaggerUi() {
        return "redirect:/swagger-ui/index.html";
    }
}