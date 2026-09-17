package br.edu.melif.controller;

import br.edu.melif.dto.AnalysisFilterDTO;
import br.edu.melif.model.Analysis;
import br.edu.melif.model.User;
import br.edu.melif.service.AnalysisService;
import br.edu.melif.service.ChartService;
import br.edu.melif.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.List;

@Controller
@RequestMapping("/analysis")
@RequiredArgsConstructor
public class AnalysisController {

    private final AnalysisService analysisService;
    private final UserService userService;
    private final ChartService chartService;

    // ── Busca ──────────────────────────────────────────────────────────────────

    @GetMapping("/search")
    public String searchPage(@AuthenticationPrincipal UserDetails principal, Model model) {
        User user = userService.findByEmail(principal.getUsername());
        model.addAttribute("user", user);
        model.addAttribute("isAdmin", user.getRole() == User.Role.ADMIN);
        model.addAttribute("species", analysisService.distinctSpecies());
        model.addAttribute("years", analysisService.distinctYears());
        if (user.getRole() == User.Role.ADMIN) {
            model.addAttribute("users", userService.findAll());
        }
        model.addAttribute("filter", new AnalysisFilterDTO());
        return "analysis/search";
    }

    @PostMapping("/search")
    public String doSearch(@AuthenticationPrincipal UserDetails principal,
                           @ModelAttribute AnalysisFilterDTO filter,
                           Model model) {
        User user = userService.findByEmail(principal.getUsername());
        List<Analysis> results = analysisService.search(filter, user);
        model.addAttribute("user", user);
        model.addAttribute("isAdmin", user.getRole() == User.Role.ADMIN);
        model.addAttribute("species", analysisService.distinctSpecies());
        model.addAttribute("years", analysisService.distinctYears());
        if (user.getRole() == User.Role.ADMIN) model.addAttribute("users", userService.findAll());
        model.addAttribute("filter", filter);
        model.addAttribute("results", results);
        model.addAttribute("searched", true);
        return "analysis/search";
    }

    // ── Gráfico comparativo ────────────────────────────────────────────────────

    @PostMapping("/chart")
    public String generateChart(@AuthenticationPrincipal UserDetails principal,
                                @ModelAttribute AnalysisFilterDTO filter,
                                @RequestParam(required = false) List<Long> selectedIds,
                                Model model) {
        User user = userService.findByEmail(principal.getUsername());
        List<Analysis> results = analysisService.search(filter, user);

        model.addAttribute("user", user);
        model.addAttribute("isAdmin", user.getRole() == User.Role.ADMIN);
        model.addAttribute("species", analysisService.distinctSpecies());
        model.addAttribute("years", analysisService.distinctYears());
        if (user.getRole() == User.Role.ADMIN) model.addAttribute("users", userService.findAll());
        model.addAttribute("filter", filter);
        model.addAttribute("results", results);
        model.addAttribute("searched", true);
        model.addAttribute("selectedIds", selectedIds != null ? selectedIds : List.of());

        boolean hasSelection = selectedIds != null && !selectedIds.isEmpty();
        boolean hasParameters = filter.getParameters() != null && !filter.getParameters().isEmpty();

        if (hasSelection && hasParameters) {
            List<Analysis> selected = analysisService.findByIds(selectedIds);
            model.addAttribute("chartUrl", chartService.buildComparisonChartUrl(selected, filter.getParameters()));
        } else {
            model.addAttribute("chartError",
                    "Selecione ao menos uma análise (checkbox na tabela) e um parâmetro para gerar o gráfico.");
        }

        return "analysis/search";
    }

    // ── Exportar Excel ─────────────────────────────────────────────────────────

    @PostMapping("/export")
    public ResponseEntity<byte[]> export(@AuthenticationPrincipal UserDetails principal,
                                         @ModelAttribute AnalysisFilterDTO filter) throws IOException {
        User user = userService.findByEmail(principal.getUsername());
        List<Analysis> data = analysisService.search(filter, user);
        byte[] bytes = analysisService.exportToExcel(data, filter.getParameters());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=melif_export.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(bytes);
    }

    // ── Nova análise ───────────────────────────────────────────────────────────

    @GetMapping("/new")
    public String newForm(@AuthenticationPrincipal UserDetails principal, Model model) {
        User user = userService.findByEmail(principal.getUsername());
        model.addAttribute("user", user);
        model.addAttribute("isAdmin", user.getRole() == User.Role.ADMIN);
        model.addAttribute("analysis", new Analysis());
        return "analysis/form";
    }

    @PostMapping("/new")
    public String saveNew(@AuthenticationPrincipal UserDetails principal,
                          @ModelAttribute Analysis analysis,
                          RedirectAttributes ra) {
        User user = userService.findByEmail(principal.getUsername());
        analysis.setUser(user);
        analysisService.save(analysis);
        ra.addFlashAttribute("success", "Análise registrada com sucesso!");
        return "redirect:/analysis/new";
    }

    // ── Sala de aula ───────────────────────────────────────────────────────────

    @GetMapping("/classroom")
    public String classroom(@AuthenticationPrincipal UserDetails principal,
                            @RequestParam(required = false) Long userId,
                            @RequestParam(required = false) Integer year,
                            Model model) {
        User current = userService.findByEmail(principal.getUsername());
        boolean isAdmin = current.getRole() == User.Role.ADMIN;

        List<Analysis> analyses;
        if (isAdmin) {
            analyses = userId != null
                    ? analysisService.findByUser(userService.findAll().stream().filter(u -> u.getId().equals(userId)).findFirst().orElse(current))
                    : analysisService.findAll();
        } else {
            analyses = analysisService.findByUser(current);
        }

        if (year != null) analyses = analyses.stream().filter(a -> a.getYear().equals(year)).toList();

        model.addAttribute("user", current);
        model.addAttribute("isAdmin", isAdmin);
        model.addAttribute("analyses", analyses);
        model.addAttribute("years", analysisService.distinctYears());
        if (isAdmin) model.addAttribute("users", userService.findAll());
        model.addAttribute("selectedUserId", userId);
        model.addAttribute("selectedYear", year);
        return "analysis/classroom";
    }
}