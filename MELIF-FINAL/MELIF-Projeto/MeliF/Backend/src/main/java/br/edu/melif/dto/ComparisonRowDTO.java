package br.edu.melif.dto;

import br.edu.melif.model.Analysis;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/** Uma linha da tabela de comparação: a análise e, para cada parâmetro escolhido, valor + desvio padrão. */
@Data
@AllArgsConstructor
public class ComparisonRowDTO {

    private Analysis analysis;
    private List<Cell> cells;

    /** Valor de um parâmetro e o desvio padrão vinculado a ele (qualquer um pode ser null). */
    @Data
    @AllArgsConstructor
    public static class Cell {
        private Double value;
        private Double sd;
    }
}
