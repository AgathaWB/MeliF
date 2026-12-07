package br.edu.melif.service;

import br.edu.melif.dto.AnalysisFilterDTO;
import br.edu.melif.model.Analysis;
import br.edu.melif.model.User;
import br.edu.melif.repository.AnalysisRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AnalysisService {

    private final AnalysisRepository repo;
    private final ParameterService parameterService;

    public List<Analysis> search(AnalysisFilterDTO filter, User currentUser) {
        boolean isAdmin = currentUser.getRole() == User.Role.ADMIN;
        return repo.findAll(
                AnalysisSpecification.withFilter(filter, currentUser.getId(), isAdmin)
        );
    }

    public Analysis save(Analysis analysis) {
        return repo.save(analysis);
    }

    public void delete(Long id) {
        repo.deleteById(id);
    }

    public List<Analysis> findByUser(User user) {
        return repo.findByUserOrderByCreatedAtDesc(user);
    }

    public List<Analysis> findAll() {
        return repo.findAllByOrderByCreatedAtDesc();
    }

    public List<String> distinctSpecies() {
        return repo.findDistinctSpecies();
    }

    public List<Integer> distinctYears() {
        return repo.findDistinctYears();
    }
    
    public List<Analysis> findByIds(List<Long> ids) {
        return repo.findAllById(ids);
    }

    public boolean existsBySampleCode(String sampleCode) {
    return repo.existsBySampleCodeIgnoreCase(sampleCode.trim());
    }

    /** Exporta só os parâmetros escolhidos (todos, se nenhum foi marcado); cada numérico vem com seu desvio padrão. */
    public byte[] exportToExcel(List<Analysis> analyses, List<String> params) throws IOException {
        Map<String, String> cols = parameterService.columns(params);
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet("Análises MeliF");

            List<String> headers = new ArrayList<>(List.of(
                    "Código", "Amostra", "Espécie", "Ano", "Origem", "Analista"));
            for (Map.Entry<String, String> e : cols.entrySet()) {
                headers.add(e.getValue());
                if (!ParameterService.COR.equals(e.getKey())) headers.add("DP " + e.getValue());
            }

            CellStyle headerStyle = wb.createCellStyle();
            Font font = wb.createFont();
            font.setBold(true);
            headerStyle.setFont(font);
            headerStyle.setFillForegroundColor(IndexedColors.GOLD.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.size(); i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers.get(i));
                cell.setCellStyle(headerStyle);
            }

            int rowNum = 1;
            for (Analysis a : analyses) {
                Row row = sheet.createRow(rowNum++);
                int c = 0;
                row.createCell(c++).setCellValue(a.getSampleCode());
                row.createCell(c++).setCellValue(a.getAmostra() != null ? a.getAmostra() : "");
                row.createCell(c++).setCellValue(a.getSpecies());
                row.createCell(c++).setCellValue(a.getYear());
                row.createCell(c++).setCellValue(a.getOrigin() != null ? a.getOrigin() : "");
                row.createCell(c++).setCellValue(a.getUser().getName());
                for (String key : cols.keySet()) {
                    if (ParameterService.COR.equals(key)) {
                        row.createCell(c++).setCellValue(a.getCor() != null ? a.getCor() : "");
                    } else {
                        setCellDouble(row, c++, parameterService.getValue(a, key));
                        setCellDouble(row, c++, parameterService.getDesvio(a, key));
                    }
                }
            }

            for (int i = 0; i < headers.size(); i++) sheet.autoSizeColumn(i);

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            wb.write(out);
            return out.toByteArray();
        }
    }

    private void setCellDouble(Row row, int col, Double val) {
        Cell cell = row.createCell(col);
        if (val != null) cell.setCellValue(val);
        else cell.setCellValue("");
    }
}
