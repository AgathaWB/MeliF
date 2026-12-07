package br.edu.melif.dto;

import lombok.Data;

import java.util.List;

@Data
public class AnalysisFilterDTO {
    private Integer yearFrom;
    private Integer yearTo;
    private List<String> species;
    private List<String> parameters;
    private Long userId;
    private String sampleCode;
    private String amostra;
}
