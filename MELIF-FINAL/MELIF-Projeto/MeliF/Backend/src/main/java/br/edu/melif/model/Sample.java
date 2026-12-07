package br.edu.melif.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * Amostra de mel cadastrada. Várias análises (inclusive de usuários diferentes)
 * podem apontar para a mesma amostra.
 */
@Entity
@Table(name = "samples")
@Getter
@Setter
@NoArgsConstructor
public class Sample {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Código único da amostra (ex.: MEL-2026-001). */
    @Column(nullable = false, unique = true, length = 100)
    private String code;

    @Column(nullable = false)
    private String species;

    private String origin;

    @Column(length = 500)
    private String notes;

    @Column(nullable = false)
    private LocalDate createdAt = LocalDate.now();

    /** Quem cadastrou a amostra. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    public String getLabel() {
        return code + " — " + species;
    }
}
