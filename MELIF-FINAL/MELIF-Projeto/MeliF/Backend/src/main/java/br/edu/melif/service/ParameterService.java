package br.edu.melif.service;

import br.edu.melif.dto.ResultRowDTO;
import br.edu.melif.model.Analysis;
import br.edu.melif.model.AnalysisValue;
import br.edu.melif.model.Parameter;
import br.edu.melif.repository.AnalysisValueRepository;
import br.edu.melif.repository.ParameterRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ParameterService {

    public static final String CUSTOM_PREFIX = "custom_";
    public static final String COR = "cor";

    /** Parâmetros numéricos fixos (ordem = ordem exibida nas telas). */
    public static final Map<String, String> BUILTIN_LABELS = new LinkedHashMap<>();
    static {
        BUILTIN_LABELS.put("umidade", "Umidade (%)");
        BUILTIN_LABELS.put("acucaresRedutores", "Açúcares redutores (%)");
        BUILTIN_LABELS.put("sacaroseAparente", "Sacarose aparente (%)");
        BUILTIN_LABELS.put("solidosInsolaveis", "Sólidos insolúveis (%)");
        BUILTIN_LABELS.put("cinzas", "Cinzas (%)");
        BUILTIN_LABELS.put("acidezLivre", "Acidez livre (meq/kg)");
        BUILTIN_LABELS.put("hmf", "HMF (mg/kg)");
        BUILTIN_LABELS.put("atividadeDiastatica", "Atividade diastásica (UD)");
        BUILTIN_LABELS.put("ph", "pH");
        BUILTIN_LABELS.put("condutividadeEletrica", "Condutividade (mS/cm)");
    }

    private final ParameterRepository parameterRepo;
    private final AnalysisValueRepository valueRepo;

    // ── Cadastro ───────────────────────────────────────────────────────────────

    public List<Parameter> findAll() {
        return parameterRepo.findAllByOrderByNameAsc();
    }

    /** @throws IllegalArgumentException com mensagem pronta para mostrar ao usuário */
    public Parameter create(String name, String unit) {
        String n = name == null ? "" : name.trim();
        if (n.isEmpty()) throw new IllegalArgumentException("Informe o nome do parâmetro.");
        if (parameterRepo.existsByNameIgnoreCase(n) || isBuiltinName(n)) {
            throw new IllegalArgumentException("Já existe um parâmetro chamado \"" + n + "\".");
        }
        Parameter p = new Parameter();
        p.setName(n);
        p.setUnit(unit == null || unit.isBlank() ? null : unit.trim());
        return parameterRepo.save(p);
    }

    /** @throws IllegalArgumentException se o parâmetro já tem valores em alguma análise */
    public void delete(Long id) {
        Parameter p = parameterRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Parâmetro não encontrado."));
        if (valueRepo.countByParameter(p) > 0) {
            throw new IllegalArgumentException(
                    "\"" + p.getName() + "\" já tem valores em análises e não pode ser excluído.");
        }
        parameterRepo.delete(p);
    }

    private boolean isBuiltinName(String n) {
        for (String label : BUILTIN_LABELS.values()) {
            String base = label.contains(" (") ? label.substring(0, label.indexOf(" (")) : label;
            if (base.equalsIgnoreCase(n)) return true;
        }
        return "cor".equalsIgnoreCase(n);
    }

    // ── Opções para as telas ───────────────────────────────────────────────────

    /** Parâmetros numéricos (fixos + cadastrados) — usados na comparação/gráfico. */
    public Map<String, String> numericOptions() {
        Map<String, String> map = new LinkedHashMap<>(BUILTIN_LABELS);
        for (Parameter p : findAll()) map.put(p.getKey(), p.getLabel());
        return map;
    }

    /** Todos os parâmetros, incluindo a cor (texto) — usados na busca e na exportação. */
    public Map<String, String> searchOptions() {
        Map<String, String> map = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : BUILTIN_LABELS.entrySet()) {
            if (e.getKey().equals("condutividadeEletrica")) map.put(COR, "Cor");
            map.put(e.getKey(), e.getValue());
        }
        for (Parameter p : findAll()) map.put(p.getKey(), p.getLabel());
        return map;
    }

    /** Colunas a mostrar: só os parâmetros escolhidos; se nenhum foi escolhido, todos. */
    public Map<String, String> columns(List<String> selected) {
        Map<String, String> all = searchOptions();
        if (selected == null || selected.stream().noneMatch(all::containsKey)) return all;
        Map<String, String> cols = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : all.entrySet()) {
            if (selected.contains(e.getKey())) cols.put(e.getKey(), e.getValue());
        }
        return cols;
    }

    public List<ResultRowDTO> buildRows(List<Analysis> analyses, Map<String, String> columns) {
        List<ResultRowDTO> rows = new ArrayList<>();
        for (Analysis a : analyses) {
            List<ResultRowDTO.Cell> cells = new ArrayList<>();
            for (String key : columns.keySet()) {
                if (COR.equals(key)) {
                    cells.add(new ResultRowDTO.Cell(a.getCor(), null));
                } else {
                    cells.add(new ResultRowDTO.Cell(fmt(getValue(a, key)), fmt(getDesvio(a, key))));
                }
            }
            rows.add(new ResultRowDTO(a, cells));
        }
        return rows;
    }

    private static String fmt(Double v) {
        return v == null ? null : String.format(Locale.forLanguageTag("pt-BR"), "%.2f", v);
    }

    // ── Leitura de valor / desvio ──────────────────────────────────────────────

    public Double getValue(Analysis a, String key) {
        if (key.startsWith(CUSTOM_PREFIX)) {
            AnalysisValue v = findCustom(a, key);
            return v == null ? null : v.getValue();
        }
        return switch (key) {
            case "umidade" -> a.getUmidade();
            case "acucaresRedutores" -> a.getAcucaresRedutores();
            case "sacaroseAparente" -> a.getSacaroseAparente();
            case "solidosInsolaveis" -> a.getSolidosInsolaveis();
            case "cinzas" -> a.getCinzas();
            case "acidezLivre" -> a.getAcidezLivre();
            case "hmf" -> a.getHmf();
            case "atividadeDiastatica" -> a.getAtividadeDiastatica();
            case "ph" -> a.getPh();
            case "condutividadeEletrica" -> a.getCondutividadeEletrica();
            default -> null;
        };
    }

    public Double getDesvio(Analysis a, String key) {
        if (key.startsWith(CUSTOM_PREFIX)) {
            AnalysisValue v = findCustom(a, key);
            return v == null ? null : v.getDesvio();
        }
        return switch (key) {
            case "umidade" -> a.getUmidadeDesvio();
            case "acucaresRedutores" -> a.getAcucaresRedutoresDesvio();
            case "sacaroseAparente" -> a.getSacaroseAparenteDesvio();
            case "solidosInsolaveis" -> a.getSolidosInsolaveisDesvio();
            case "cinzas" -> a.getCinzasDesvio();
            case "acidezLivre" -> a.getAcidezLivreDesvio();
            case "hmf" -> a.getHmfDesvio();
            case "atividadeDiastatica" -> a.getAtividadeDiastaticaDesvio();
            case "ph" -> a.getPhDesvio();
            case "condutividadeEletrica" -> a.getCondutividadeEletricaDesvio();
            default -> null;
        };
    }

    private AnalysisValue findCustom(Analysis a, String key) {
        for (AnalysisValue v : a.getCustomValues()) {
            if (v.getParameter() != null && v.getParameter().getKey().equals(key)) return v;
        }
        return null;
    }
}
