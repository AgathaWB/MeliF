package br.edu.melif.controller;

import br.edu.melif.model.User;
import br.edu.melif.service.ParameterService;
import br.edu.melif.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Cadastro de novos parâmetros físico-químicos*/
@Controller
@RequestMapping("/parameters")
@RequiredArgsConstructor
public class ParameterController {

    private final ParameterService parameterService;
    private final UserService userService;

    @GetMapping
    public String page(@AuthenticationPrincipal UserDetails principal, Model model) {
        User user = userService.findByEmail(principal.getUsername());
        model.addAttribute("user", user);
        model.addAttribute("isAdmin", user.getRole() == User.Role.ADMIN);
        model.addAttribute("parameters", parameterService.findAll());
        model.addAttribute("builtin", ParameterService.BUILTIN_LABELS.values());
        return "parameters/index";
    }

    @PostMapping
    public String create(@RequestParam String name,
                         @RequestParam(required = false) String unit,
                         RedirectAttributes ra) {
        try {
            var p = parameterService.create(name, unit);
            ra.addFlashAttribute("success", "Parâmetro \"" + p.getLabel() + "\" cadastrado. Ele já aparece em Nova Análise, Busca e Comparação.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/parameters";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        try {
            parameterService.delete(id);
            ra.addFlashAttribute("success", "Parâmetro excluído.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/parameters";
    }
}
