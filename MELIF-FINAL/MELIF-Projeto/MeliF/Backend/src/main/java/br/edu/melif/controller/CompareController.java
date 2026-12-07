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

import java.io.IOException;
import java.util.List;

/** Tela "Comparação": filtra por ano/espécie, escolhe análises e parâmetros e gera o gráfico. */
@Controller
@RequestMapping("/analysis/compare")
@RequiredArgsConstructor
public class CompareController {

    private final AnalysisService analysisService;
    private final UserService userService;
    private final ChartService chartService;

    @GetMapping
    public String page(@AuthenticationPrincipal UserDetails principal, Model model) {
        fillCommon(principal, model, new AnalysisFilterDTO(), "bar", false);
        model.addAttribute("selectedIds", List.of());
        return "analysis/compare";
    }

    @PostMapping
    public String compare(@AuthenticationPrincipal UserDetails principal,
                          @ModelAttribute AnalysisFilterDTO filter,
                          @RequestParam(required = false) List<Long> selectedIds,
                          @RequestParam(defaultValue = "bar") String chartType,
                          @RequestParam(defaultValue = "false") boolean normalize,
                          Model model) {
        User user = fillCommon(principal, model, filter, chartType, normalize);

        // a busca já respeita o perfil (aluno só enxerga as próprias análises)
        List<Analysis> results = analysisService.search(filter, user);
        List<Long> ids = selectedIds != null ? selectedIds : List.of();
        model.addAttribute("results", results);
        model.addAttribute("selectedIds", ids);
        model.addAttribute("searched", true);

        List<String> params = filter.getParameters() != null ? filter.getParameters() : List.of();
        List<Analysis> selected = results.stream().filter(a -> ids.contains(a.getId())).toList();

        if (selected.isEmpty() || params.isEmpty()) {
            if (!ids.isEmpty() || !params.isEmpty()) {
                model.addAttribute("chartError",
                        "Marque ao menos uma análise na tabela e um parâmetro para gerar o gráfico.");
            }
        } else {
            model.addAttribute("chartJson",
                    chartService.buildComparisonJson(selected, params, chartType, normalize));
            // tabela valor ± desvio padrão das análises selecionadas
            model.addAttribute("tableParams", params.stream()
                    .map(p -> chartService.paramOptions().getOrDefault(p, p)).toList());
            model.addAttribute("tableRows", chartService.buildComparisonTable(selected, params));
        }
        return "analysis/compare";
    }

    /** Exporta para Excel a tabela de comparação: análises marcadas (ou todas as filtradas, se nenhuma) e parâmetros marcados. */
    @PostMapping("/export")
    public ResponseEntity<byte[]> export(@AuthenticationPrincipal UserDetails principal,
                                         @ModelAttribute AnalysisFilterDTO filter,
                                         @RequestParam(required = false) List<Long> selectedIds) throws IOException {
        User user = userService.findByEmail(principal.getUsername());
        List<Analysis> results = analysisService.search(filter, user);
        List<Analysis> data = (selectedIds == null || selectedIds.isEmpty())
                ? results
                : results.stream().filter(a -> selectedIds.contains(a.getId())).toList();
        byte[] bytes = analysisService.exportToExcel(data, filter.getParameters());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=melif_comparacao.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(bytes);
    }

    private User fillCommon(UserDetails principal, Model model, AnalysisFilterDTO filter,
                            String chartType, boolean normalize) {
        User user = userService.findByEmail(principal.getUsername());
        boolean isAdmin = user.getRole() == User.Role.ADMIN;
        model.addAttribute("user", user);
        model.addAttribute("isAdmin", isAdmin);
        model.addAttribute("species", analysisService.distinctSpecies());
        model.addAttribute("years", analysisService.distinctYears());
        if (isAdmin) model.addAttribute("users", userService.findAll());
        model.addAttribute("paramOptions", chartService.paramOptions());
        model.addAttribute("filter", filter);
        model.addAttribute("chartType", chartType);
        model.addAttribute("normalize", normalize);
        model.addAttribute("searched", false);
        model.addAttribute("results", List.of());
        return user;
    }
}
