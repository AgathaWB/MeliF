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
import java.util.List;

@Service
@RequiredArgsConstructor
public class AnalysisService {

    private final AnalysisRepository repo;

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

    public byte[] exportToExcel(List<Analysis> analyses, List<String> params) throws IOException {
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet("Análises MeliF");

            String[] headers = { "Código", "Espécie", "Ano", "Origem", "Analista",
                    "Umidade (%)", "Açúcares Red. (%)", "Sacarose Ap. (%)",
                    "Sólidos Ins. (%)", "Cinzas (%)", "Acidez (meq/kg)",
                    "HMF (mg/kg)", "Diastase (UD)", "pH", "Cor (mm Pfund)", "Condutividade (mS/cm)" };

            CellStyle headerStyle = wb.createCellStyle();
            Font font = wb.createFont();
            font.setBold(true);
            headerStyle.setFont(font);
            headerStyle.setFillForegroundColor(IndexedColors.GOLD.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowNum = 1;
            for (Analysis a : analyses) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(a.getSampleCode());
                row.createCell(1).setCellValue(a.getSpecies());
                row.createCell(2).setCellValue(a.getYear());
                row.createCell(3).setCellValue(a.getOrigin() != null ? a.getOrigin() : "");
                row.createCell(4).setCellValue(a.getUser().getName());
                setCellDouble(row, 5, a.getUmidade());
                setCellDouble(row, 6, a.getAcucaresRedutores());
                setCellDouble(row, 7, a.getSacaroseAparente());
                setCellDouble(row, 8, a.getSolidosInsolaveis());
                setCellDouble(row, 9, a.getCinzas());
                setCellDouble(row, 10, a.getAcidezLivre());
                setCellDouble(row, 11, a.getHmf());
                setCellDouble(row, 12, a.getAtividadeDiastatica());
                setCellDouble(row, 13, a.getPh());
                setCellDouble(row, 14, a.getCor());
                setCellDouble(row, 15, a.getCondutividadeEletrica());
            }

            for (int i = 0; i < headers.length; i++) sheet.autoSizeColumn(i);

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
