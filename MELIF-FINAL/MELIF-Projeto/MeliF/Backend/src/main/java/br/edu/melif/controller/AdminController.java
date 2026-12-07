package br.edu.melif.controller;

import br.edu.melif.model.User;
import br.edu.melif.service.AnalysisService;
import br.edu.melif.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;
    private final AnalysisService analysisService;

    @GetMapping
    public String adminPage(@AuthenticationPrincipal UserDetails principal, Model model) {
        model.addAttribute("user", userService.findByEmail(principal.getUsername()));
        model.addAttribute("isAdmin", true);
        model.addAttribute("users", userService.findAll());
        model.addAttribute("analyses", analysisService.findAll());
        model.addAttribute("totalUsers", userService.findAll().size());
        model.addAttribute("totalAnalyses", analysisService.findAll().size());
        return "admin/index";
    }

    @PostMapping("/users/add")
    public String addUser(@RequestParam String name,
                          @RequestParam String email,
                          @RequestParam String password,
                          @RequestParam String role,
                          RedirectAttributes ra) {
        try {
            User.Role r = "ADMIN".equalsIgnoreCase(role) ? User.Role.ADMIN : User.Role.USER;
            userService.register(name, email, password, r);
            ra.addFlashAttribute("success", "Usuário adicionado.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin";
    }

    @PostMapping("/users/{id}/delete")
    public String deleteUser(@PathVariable Long id,
                             @AuthenticationPrincipal UserDetails principal,
                             RedirectAttributes ra) {
        User current = userService.findByEmail(principal.getUsername());
        if (current.getId().equals(id)) {
            ra.addFlashAttribute("error", "Você não pode excluir a própria conta enquanto está logado.");
            return "redirect:/admin";
        }
        try {
            userService.delete(id);
            ra.addFlashAttribute("success", "Usuário excluído.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Não foi possível excluir o usuário: " + e.getMessage());
        }
        return "redirect:/admin";
    }
}