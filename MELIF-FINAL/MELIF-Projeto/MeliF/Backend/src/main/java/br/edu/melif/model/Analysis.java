package br.edu.melif.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "analyses")
@Data
@NoArgsConstructor
public class Analysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private String sampleCode;

    @Column(nullable = false)
    private String species;

    @Column(nullable = false)
    private Integer year;

    private String origin;

    /** Amostra cadastrada a que esta análise pertence (opcional; várias análises podem usar a mesma). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sample_id")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Sample sample;

    /** Código da amostra cadastrada (ou null). Usado nas telas, filtros e no Excel. */
    public String getAmostra() {
        return sample != null ? sample.getCode() : null;
    }

    // ── Parâmetros Adolf Lutz Cap.7 ──────────────────────────────────────────

    /** Umidade (%) — método refratométrico */
    private Double umidade;
    /** Desvio padrão de umidade */
    private Double umidadeDesvio;

    /** Açúcares redutores (%) — método Lane-Eynon */
    private Double acucaresRedutores;
    /** Desvio padrão de acucaresRedutores */
    private Double acucaresRedutoresDesvio;

    /** Sacarose aparente (%) */
    private Double sacaroseAparente;
    /** Desvio padrão de sacaroseAparente */
    private Double sacaroseAparenteDesvio;

    /** Sólidos insolúveis em água (%) */
    private Double solidosInsolaveis;
    /** Desvio padrão de solidosInsolaveis */
    private Double solidosInsolaveisDesvio;

    /** Cinzas (%) — incineração 550°C */
    private Double cinzas;
    /** Desvio padrão de cinzas */
    private Double cinzasDesvio;

    /** Acidez livre (meq/kg) — titulação com NaOH */
    private Double acidezLivre;
    /** Desvio padrão de acidezLivre */
    private Double acidezLivreDesvio;

    /** HMF — Hidroximetilfurfural (mg/kg) — método White-AOAC */
    private Double hmf;
    /** Desvio padrão de hmf */
    private Double hmfDesvio;

    /** Atividade diastásica (Unidades Diastásicas) — método Schade */
    private Double atividadeDiastatica;
    /** Desvio padrão de atividadeDiastatica */
    private Double atividadeDiastaticaDesvio;

    /** pH */
    private Double ph;
    /** Desvio padrão de ph */
    private Double phDesvio;

    /** Cor (texto, ex.: "Âmbar claro") */
    @Column(length = 100)
    private String cor;

    /** Condutividade elétrica (mS/cm) */
    private Double condutividadeEletrica;
    /** Desvio padrão de condutividadeEletrica */
    private Double condutividadeEletricaDesvio;

    @Column(nullable = false)
    private LocalDate createdAt = LocalDate.now();

    private String notes;

    /** Valores (e desvios) dos parâmetros cadastrados pelo usuário. */
    @OneToMany(mappedBy = "analysis", cascade = CascadeType.ALL, orphanRemoval = true)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<AnalysisValue> customValues = new ArrayList<>();
}
