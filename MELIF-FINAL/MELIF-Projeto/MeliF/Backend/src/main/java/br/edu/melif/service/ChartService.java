package br.edu.melif.service;

import br.edu.melif.dto.ComparisonRowDTO;
import br.edu.melif.model.Analysis;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ChartService {

    private final ObjectMapper mapper = new ObjectMapper();
    private final ParameterService parameterService;

    private static final String[] PALETTE = {
            "#f0a500", "#8c5e00", "#d97706", "#b45309", "#78350f", "#fbbf24", "#92400e",
            "#65a30d", "#0e7490", "#7c3aed"
    };

    /** Parâmetros disponíveis para comparação (fixos + cadastrados), na ordem exibida na tela. */
    public Map<String, String> paramOptions() {
        return parameterService.numericOptions();
    }

    /**
     * Dados da tela de comparação (JSON para o Chart.js no navegador).
     * Cada análise vira uma série; cada parâmetro vira um grupo no eixo X.
     * Valores não preenchidos ficam null (lacuna) em vez de virar 0.
     *
     * @param normalize se true, cada parâmetro é convertido em % do maior valor entre as amostras,
     *                  permitindo comparar grandezas de escalas diferentes (pH x HMF, por exemplo).
     */
    public String buildComparisonJson(List<Analysis> analyses, List<String> parameters,
                                      String chartType, boolean normalize) {
        Map<String, String> labelsByParam = parameterService.numericOptions();
        List<String> labels = new ArrayList<>();
        Map<String, Double> maxByParam = new LinkedHashMap<>();
        for (String p : parameters) {
            labels.add(labelsByParam.getOrDefault(p, p));
            double max = 0;
            for (Analysis a : analyses) {
                Double v = getParamValue(a, p);
                if (v != null && Math.abs(v) > max) max = Math.abs(v);
            }
            maxByParam.put(p, max);
        }

        List<Map<String, Object>> datasets = new ArrayList<>();
        for (int i = 0; i < analyses.size(); i++) {
            Analysis a = analyses.get(i);
            List<Double> values = new ArrayList<>();
            List<Double> sds = new ArrayList<>();
            for (String p : parameters) {
                Double v = getParamValue(a, p);
                Double sd = getDesvioValue(a, p);
                if (normalize) {
                    double max = maxByParam.get(p);
                    if (v != null) v = max == 0 ? 0.0 : Math.round(v / max * 1000.0) / 10.0;
                    if (sd != null) sd = max == 0 ? 0.0 : Math.round(sd / max * 1000.0) / 10.0;
                }
                values.add(v);
                sds.add(sd);
            }
            String color = PALETTE[i % PALETTE.length];
            Map<String, Object> ds = new LinkedHashMap<>();
            ds.put("label", a.getSpecies() + " (" + a.getYear() + ")");
            ds.put("data", values);
            ds.put("sd", sds); // desvio padrão de cada valor (usado no tooltip do gráfico)
            ds.put("backgroundColor", color);
            ds.put("borderColor", color);
            ds.put("borderWidth", 2);
            datasets.add(ds);
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("type", "line".equals(chartType) || "radar".equals(chartType) ? chartType : "bar");
        payload.put("normalized", normalize);
        payload.put("labels", labels);
        payload.put("datasets", datasets);

        try {
            return mapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Erro ao montar dados do gráfico", e);
        }
    }

    /** Tabela da tela de comparação: para cada análise selecionada, valor ± desvio padrão de cada parâmetro. */
    public List<ComparisonRowDTO> buildComparisonTable(List<Analysis> analyses, List<String> parameters) {
        List<ComparisonRowDTO> rows = new ArrayList<>();
        for (Analysis a : analyses) {
            List<ComparisonRowDTO.Cell> cells = new ArrayList<>();
            for (String p : parameters) {
                cells.add(new ComparisonRowDTO.Cell(getParamValue(a, p), getDesvioValue(a, p)));
            }
            rows.add(new ComparisonRowDTO(a, cells));
        }
        return rows;
    }

    public Double getParamValue(Analysis a, String param) {
        return parameterService.getValue(a, param);
    }

    /** Desvio padrão vinculado a cada parâmetro. */
    public Double getDesvioValue(Analysis a, String param) {
        return parameterService.getDesvio(a, param);
    }
}
