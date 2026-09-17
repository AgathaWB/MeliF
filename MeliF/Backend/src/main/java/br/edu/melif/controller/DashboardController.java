package br.edu.melif.controller;

import br.edu.melif.model.Analysis;
import br.edu.melif.model.User;
import br.edu.melif.service.AnalysisService;
import br.edu.melif.service.ChartService;
import br.edu.melif.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class DashboardController {

    private final AnalysisService analysisService;
    private final UserService userService;
    private final ChartService chartService; // injetei via construtor (Lombok já faz isso pelo @RequiredArgsConstructor)

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal UserDetails principal, Model model) {
        User user = userService.findByEmail(principal.getUsername());
        boolean isAdmin = user.getRole() == User.Role.ADMIN;

        List<Analysis> analyses = isAdmin
                ? analysisService.findAll()
                : analysisService.findByUser(user);

        long totalAnalyses = analyses.size();
        long totalSpecies = analyses.stream().map(Analysis::getSpecies).distinct().count();

        double avgHmf = analyses.stream()
                .filter(a -> a.getHmf() != null)
                .mapToDouble(Analysis::getHmf)
                .average().orElse(0.0);

        model.addAttribute("user", user);
        model.addAttribute("isAdmin", isAdmin);
        model.addAttribute("analyses", analyses.stream().limit(5).toList());
        model.addAttribute("totalAnalyses", totalAnalyses);
        model.addAttribute("totalSpecies", totalSpecies);
        model.addAttribute("avgHmf", String.format("%.1f", avgHmf));
        model.addAttribute("hmfChartUrl", chartService.buildHmfChartUrl(analyses.stream().limit(5).toList()));
        return "dashboard";
    }

   
}
