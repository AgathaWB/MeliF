package br.edu.melif.dto;

import br.edu.melif.model.Analysis;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/** Linha da tabela de busca: a análise e só as colunas de parâmetros escolhidas. */
@Data
@AllArgsConstructor
public class ResultRowDTO {

    private Analysis analysis;
    private List<Cell> cells;

    /** Valor já formatado e, quando houver, o desvio padrão formatado (null se não informado). */
    @Data
    @AllArgsConstructor
    public static class Cell {
        private String value;
        private String sd;
    }
}
