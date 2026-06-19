package com.brightsso.gate.admin;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin")
public class AdminRedirectController {

    @GetMapping({"", "/"})
    public String adminRoot() {
        return "forward:/admin/index.html";
    }

    /** Legacy path — portal login until React auth is implemented. */
    @GetMapping("/login")
    public String redirectLogin() {
        return "redirect:/portal/login";
    }
}
