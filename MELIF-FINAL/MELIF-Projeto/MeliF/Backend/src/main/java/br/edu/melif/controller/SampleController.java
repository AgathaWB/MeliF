package br.edu.melif.controller;

import br.edu.melif.model.User;
import br.edu.melif.service.AnalysisService;
import br.edu.melif.service.SampleService;
import br.edu.melif.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Cadastro de amostras de mel (compartilhadas entre os usuários). */
@Controller
@RequestMapping("/samples")
@RequiredArgsConstructor
public class SampleController {

    private final SampleService sampleService;
    private final AnalysisService analysisService;
    private final UserService userService;

    @GetMapping
    public String page(@AuthenticationPrincipal UserDetails principal, Model model) {
        User user = userService.findByEmail(principal.getUsername());
        model.addAttribute("user", user);
        model.addAttribute("isAdmin", user.getRole() == User.Role.ADMIN);
        model.addAttribute("samples", sampleService.findAll());
        model.addAttribute("counts", sampleService.analysisCounts());
        model.addAttribute("species", analysisService.distinctSpecies());
        return "samples/index";
    }

    @PostMapping
    public String create(@AuthenticationPrincipal UserDetails principal,
                         @RequestParam String code,
                         @RequestParam String species,
                         @RequestParam(required = false) String origin,
                         @RequestParam(required = false) String notes,
                         RedirectAttributes ra) {
        User user = userService.findByEmail(principal.getUsername());
        try {
            var s = sampleService.create(code, species, origin, notes, user);
            ra.addFlashAttribute("success", "Amostra \"" + s.getCode() + "\" cadastrada. Ela já pode ser escolhida em Nova Análise.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/samples";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        try {
            sampleService.delete(id);
            ra.addFlashAttribute("success", "Amostra excluída.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/samples";
    }
}
