package com.MCIT.ArchiveManagementSystem.controller;

import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CustomErrorController implements ErrorController {

    // Every method: a failed PUT, POST or DELETE is forwarded here with its own
    // method. With GET only, the real error was hidden behind a 405.
    @RequestMapping("/error")
    public String handleError() {
        return "Resource not found or unexpected error.";
    }
}

