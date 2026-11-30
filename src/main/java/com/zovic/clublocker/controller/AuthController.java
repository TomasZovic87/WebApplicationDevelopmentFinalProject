package com.zovic.clublocker.controller;

import com.zovic.clublocker.dto.RegisterForm;
import com.zovic.clublocker.model.Role;
import com.zovic.clublocker.model.User;
import com.zovic.clublocker.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/access-denied")
    public String accessDenied() {
        return "access-denied";
    }

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("form", new RegisterForm());
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegisterForm form, BindingResult result) {

        if (!result.hasFieldErrors("password") && !result.hasFieldErrors("confirmPassword")
                && !form.getPassword().equals(form.getConfirmPassword())) {
            result.rejectValue("confirmPassword", "mismatch", "The two passwords do not match.");
        }
        if (!result.hasFieldErrors("username")
                && userRepository.existsByUsernameIgnoreCase(form.getUsername())) {
            result.rejectValue("username", "taken", "That username is already taken.");
        }
        if (!result.hasFieldErrors("email")
                && userRepository.existsByEmailIgnoreCase(form.getEmail())) {
            result.rejectValue("email", "taken", "An account with that email already exists.");
        }
        if (result.hasErrors()) {
            return "register";
        }

        User user = new User();
        user.setUsername(form.getUsername());
        user.setEmail(form.getEmail().toLowerCase());
        user.setPassword(passwordEncoder.encode(form.getPassword()));   // BCrypt hash
        user.setRole(Role.GOLFER);   // public sign-up is always a Golfer; admins promote users
        userRepository.save(user);

        return "redirect:/login?registered";
    }
}
