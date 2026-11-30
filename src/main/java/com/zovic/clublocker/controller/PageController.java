package com.zovic.clublocker.controller;

import com.zovic.clublocker.repository.GolfClubRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {

    private final GolfClubRepository repository;

    public PageController(GolfClubRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("total", repository.count());
        model.addAttribute("latest", repository.findTop3ByOrderByCreatedAtDesc());
        return "index";
    }

    @GetMapping("/guide")
    public String guide() {
        return "guide";
    }

    @GetMapping("/about")
    public String about() {
        return "about";
    }
}
