package br.edu.melif.service;

import br.edu.melif.model.Analysis;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ChartService {

    private static final String QUICKCHART_URL = "https://quickchart.io/chart?c=";

    private static final Map<String, String> PARAM_LABELS = Map.ofEntries(
            Map.entry("umidade", "Umidade (%)"),
            Map.entry("acucaresRedutores", "Açúcares redutores (%)"),
            Map.entry("sacaroseAparente", "Sacarose aparente (%)"),
            Map.entry("solidosInsolaveis", "Sólidos insolúveis (%)"),
            Map.entry("cinzas", "Cinzas (%)"),
            Map.entry("acidezLivre", "Acidez livre (meq/kg)"),
            Map.entry("hmf", "HMF (mg/kg)"),
            Map.entry("atividadeDiastatica", "Atividade diastásica (UD)"),
            Map.entry("ph", "pH"),
            Map.entry("cor", "Cor (mm Pfund)"),
            Map.entry("condutividadeEletrica", "Condutividade (mS/cm)")
    );

    private static final String[] PALETTE = {
            "#f0a500", "#8c5e00", "#d97706", "#b45309", "#78350f", "#fbbf24", "#92400e"
    };

    /** Gráfico de barras: HMF de cada amostra (usado no dashboard) */
    public String buildHmfChartUrl(List<Analysis> analyses) {
        String labels = analyses.stream()
                .map(Analysis::getSampleCode)
                .collect(Collectors.joining("','", "'", "'"));

        String data = analyses.stream()
                .map(a -> String.valueOf(a.getHmf() != null ? a.getHmf() : 0))
                .collect(Collectors.joining(","));

        String config = """
                {
                  type: 'bar',
                  data: {
                    labels: [%s],
                    datasets: [{
                      label: 'HMF (mg/kg)',
                      data: [%s],
                      backgroundColor: '#f0a500'
                    }]
                  },
                  options: {
                    plugins: { title: { display: true, text: 'HMF por amostra' } }
                  }
                }
                """.formatted(labels, data);

        return QUICKCHART_URL + URLEncoder.encode(config, StandardCharsets.UTF_8);
    }

    /**
     * Gráfico de comparação: cada análise selecionada vira uma série (uma cor),
     * cada parâmetro escolhido vira um grupo no eixo X.
     * Ex: comparar MEL-001, MEL-002 e MEL-003 nos parâmetros Umidade, pH e HMF.
     */
    public String buildComparisonChartUrl(List<Analysis> analyses, List<String> parameters) {
        String labels = parameters.stream()
                .map(p -> "'" + PARAM_LABELS.getOrDefault(p, p).replace("'", "") + "'")
                .collect(Collectors.joining(","));

        StringBuilder datasets = new StringBuilder();
        for (int i = 0; i < analyses.size(); i++) {
            Analysis a = analyses.get(i);
            String values = parameters.stream()
                    .map(p -> {
                        Double v = getParamValue(a, p);
                        return String.valueOf(v != null ? v : 0);
                    })
                    .collect(Collectors.joining(","));

            if (i > 0) datasets.append(",");
            datasets.append("""
                    { label: '%s', data: [%s], backgroundColor: '%s' }
                    """.formatted(a.getSampleCode(), values, PALETTE[i % PALETTE.length]));
        }

        String config = """
                {
                  type: 'bar',
                  data: {
                    labels: [%s],
                    datasets: [%s]
                  },
                  options: {
                    plugins: { title: { display: true, text: 'Comparação de amostras' } }
                  }
                }
                """.formatted(labels, datasets);

        return QUICKCHART_URL + URLEncoder.encode(config, StandardCharsets.UTF_8);
    }

    private Double getParamValue(Analysis a, String param) {
        return switch (param) {
            case "umidade" -> a.getUmidade();
            case "acucaresRedutores" -> a.getAcucaresRedutores();
            case "sacaroseAparente" -> a.getSacaroseAparente();
            case "solidosInsolaveis" -> a.getSolidosInsolaveis();
            case "cinzas" -> a.getCinzas();
            case "acidezLivre" -> a.getAcidezLivre();
            case "hmf" -> a.getHmf();
            case "atividadeDiastatica" -> a.getAtividadeDiastatica();
            case "ph" -> a.getPh();
            case "cor" -> a.getCor();
            case "condutividadeEletrica" -> a.getCondutividadeEletrica();
            default -> null;
        };
    }
}