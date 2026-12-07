package br.edu.melif.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Parâmetro físico-químico cadastrado pelo usuário */
@Entity
@Table(name = "parameters")
@Getter
@Setter
@NoArgsConstructor
public class Parameter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    /** Unidade de medida (ex.: "%", "mg/kg"). Opcional. */
    @Column(length = 30)
    private String unit;

    /** Nome com unidade, ex.: "Proteína (%)". */
    public String getLabel() {
        return (unit == null || unit.isBlank()) ? name : name + " (" + unit + ")";
    }

    /** Chave usada nos formulários, na busca e na comparação. */
    public String getKey() {
        return "custom_" + id;
    }
}
