package br.edu.melif.controller;

import br.edu.melif.model.User;
import br.edu.melif.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @GetMapping("/login")
    public String loginPage(@RequestParam(required = false) String error,
                            @RequestParam(required = false) String logout,
                            Model model) {  
        if (error != null) model.addAttribute("error", "E-mail ou senha inválidos.");
        if (logout != null) model.addAttribute("message", "Sessão encerrada com sucesso.");
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerPage() {
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@RequestParam String name,
                           @RequestParam String email,
                           @RequestParam String password,
                           @RequestParam String role,
                           RedirectAttributes ra) {
        try {
            User.Role r = "ADMIN".equalsIgnoreCase(role) ? User.Role.ADMIN : User.Role.USER;
            userService.register(name, email, password, r);
            ra.addFlashAttribute("success", "Conta criada! Faça login.");
            return "redirect:/auth/login";
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/auth/register";
        }
    }
}
