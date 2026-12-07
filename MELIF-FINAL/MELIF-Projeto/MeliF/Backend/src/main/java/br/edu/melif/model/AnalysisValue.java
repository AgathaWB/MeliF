package br.edu.melif.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Valor (e desvio padrão vinculado) de um parâmetro cadastrado, em uma análise. */
@Entity
@Table(name = "analysis_values",
        uniqueConstraints = @UniqueConstraint(columnNames = {"analysis_id", "parameter_id"}))
@Getter
@Setter
@NoArgsConstructor
public class AnalysisValue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "analysis_id", nullable = false)
    private Analysis analysis;

    @ManyToOne(optional = false)
    @JoinColumn(name = "parameter_id", nullable = false)
    private Parameter parameter;

    @Column(name = "valor")
    private Double value;

    @Column(name = "desvio_padrao")
    private Double desvio;
}
