package com.itera.api.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class WebController {

    @GetMapping("/")
    public String index() { return "forward:/index.html"; }

    @GetMapping("/upload")
    public String upload() { return "forward:/upload.html"; }

    @GetMapping("/manage")
    public String manage() { return "forward:/manage.html"; }

    @GetMapping("/prompts")
    public String prompts() { return "forward:/prompts.html"; }
}
