package br.edu.melif.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Parâmetros físico-químicos conforme Instituto Adolf Lutz
 * Métodos Físico-Químicos para Análise de Alimentos, Capítulo 7 (Mel)
 */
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

    @Column(nullable = false, unique = true)
    private String sampleCode;

    @Column(nullable = false)
    private String species;

    @Column(nullable = false)
    private Integer year;

    private String origin;

    // ── Parâmetros Adolf Lutz Cap.7 ──────────────────────────────────────────

    /** Umidade (%) — método refratométrico */
    private Double umidade;

    /** Açúcares redutores (%) — método Lane-Eynon */
    private Double acucaresRedutores;

    /** Sacarose aparente (%) */
    private Double sacaroseAparente;

    /** Sólidos insolúveis em água (%) */
    private Double solidosInsolaveis;

    /** Cinzas (%) — incineração 550°C */
    private Double cinzas;

    /** Acidez livre (meq/kg) — titulação com NaOH */
    private Double acidezLivre;

    /** HMF — Hidroximetilfurfural (mg/kg) — método White-AOAC */
    private Double hmf;

    /** Atividade diastásica (Unidades Diastásicas) — método Schade */
    private Double atividadeDiastatica;

    /** pH */
    private Double ph;

    /** Cor (mm Pfund) — colorimetria */
    private Double cor;

    /** Condutividade elétrica (mS/cm) */
    private Double condutividadeEletrica;

    @Column(nullable = false)
    private LocalDate createdAt = LocalDate.now();

    private String notes;
}
