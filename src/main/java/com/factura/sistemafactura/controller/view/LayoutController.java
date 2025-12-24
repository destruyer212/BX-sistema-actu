package com.factura.sistemafactura.controller.view;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LayoutController {

    @GetMapping("/layout/header")
    public String header() {
        return "fragments/header :: header";
    }

    @GetMapping("/layout/sidebar")
    public String sidebar() {
        return "fragments/sidebar :: sidebar";
    }
}
