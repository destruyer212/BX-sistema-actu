package com.factura.sistemafactura.controller.view;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping
public class ViewController {

    @GetMapping("/")
    public String root() {
        return "redirect:/login";
    }

    @GetMapping("/dashboard")
    public String dashboard() {
        return "forward:/frontend/pages/dashboard/index.html";
    }

    @GetMapping("/sunat")
    public String sunat() {
        return "sunat";
    }
}
