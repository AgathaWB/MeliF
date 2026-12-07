package br.edu.melif.controller;

import br.edu.melif.dto.AnalysisFilterDTO;
import br.edu.melif.model.Analysis;
import br.edu.melif.model.AnalysisValue;
import br.edu.melif.model.Parameter;
import br.edu.melif.model.User;
import br.edu.melif.service.AnalysisService;
import br.edu.melif.service.ParameterService;
import br.edu.melif.service.SampleService;
import br.edu.melif.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/analysis")
@RequiredArgsConstructor
public class AnalysisController {

    private final AnalysisService analysisService;
    private final UserService userService;
    private final ParameterService parameterService;
    private final SampleService sampleService;

    /**
     * O formulário só pode preencher os campos de dados; id, dono, amostra e
     * valores extras são tratados no servidor.
     */
    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.setDisallowedFields("id", "user.*", "sample.*", "customValues*", "createdAt");
    }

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
        model.addAttribute("paramOptions", parameterService.searchOptions());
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
        if (user.getRole() == User.Role.ADMIN)
            model.addAttribute("users", userService.findAll());
        model.addAttribute("filter", filter);
        model.addAttribute("results", results);
        // só as colunas dos parâmetros marcados (todas, se nenhum foi marcado)
        Map<String, String> columns = parameterService.columns(filter.getParameters());
        model.addAttribute("paramOptions", parameterService.searchOptions());
        model.addAttribute("columnLabels", columns.values());
        model.addAttribute("rows", parameterService.buildRows(results, columns));
        model.addAttribute("searched", true);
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
                .contentType(
                        MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(bytes);
    }

    // ── Nova análise ───────────────────────────────────────────────────────────

    @GetMapping("/new")
    public String newForm(@AuthenticationPrincipal UserDetails principal, Model model) {
        User user = userService.findByEmail(principal.getUsername());
        model.addAttribute("user", user);
        model.addAttribute("isAdmin", user.getRole() == User.Role.ADMIN);
        model.addAttribute("analysis", new Analysis());
        model.addAttribute("customParams", parameterService.findAll());
        model.addAttribute("samples", sampleService.findAll());
        return "analysis/form";
    }

    @PostMapping("/new")
    public String saveNew(@AuthenticationPrincipal UserDetails principal,
            @ModelAttribute Analysis analysis,
            @RequestParam Map<String, String> form,
            RedirectAttributes ra) {
        User user = userService.findByEmail(principal.getUsername());
        analysis.setId(null);
        analysis.setUser(user);
        // amostra cadastrada (opcional): campo sampleId do formulário
        Long sampleId = null;
        try {
            String sid = form.get("sampleId");
            if (sid != null && !sid.isBlank())
                sampleId = Long.valueOf(sid.trim());
        } catch (NumberFormatException ignored) {
        }
        analysis.setSample(sampleService.find(sampleId));
        if (analysisService.existsBySampleCode(analysis.getSampleCode())) {
            ra.addFlashAttribute("error",
                    "Este código de amostra já está cadastrado. Verifique o código informado.");
            return "redirect:/analysis/new";
        }
        // parâmetros cadastrados: campos cv_{id} (valor) e cvd_{id} (desvio padrão)
        for (Parameter p : parameterService.findAll()) {
            Double value = parseDouble(form.get("cv_" + p.getId()));
            Double desvio = parseDouble(form.get("cvd_" + p.getId()));
            if (value == null && desvio == null)
                continue;
            AnalysisValue av = new AnalysisValue();
            av.setAnalysis(analysis);
            av.setParameter(p);
            av.setValue(value);
            av.setDesvio(desvio);
            analysis.getCustomValues().add(av);
        }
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
                    ? analysisService.findByUser(userService.findAll().stream().filter(u -> u.getId().equals(userId))
                            .findFirst().orElse(current))
                    : analysisService.findAll();
        } else {
            analyses = analysisService.findByUser(current);
        }

        if (year != null)
            analyses = analyses.stream().filter(a -> a.getYear().equals(year)).toList();

        model.addAttribute("user", current);
        model.addAttribute("isAdmin", isAdmin);
        model.addAttribute("analyses", analyses);
        model.addAttribute("years", analysisService.distinctYears());
        if (isAdmin)
            model.addAttribute("users", userService.findAll());
        model.addAttribute("selectedUserId", userId);
        model.addAttribute("selectedYear", year);
        return "analysis/classroom";
    }

    private static Double parseDouble(String s) {
        if (s == null || s.isBlank())
            return null;
        try {
            return Double.valueOf(s.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
