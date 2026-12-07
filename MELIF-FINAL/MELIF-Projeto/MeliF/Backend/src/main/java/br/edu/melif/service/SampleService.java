package br.edu.melif.service;

import br.edu.melif.model.Sample;
import br.edu.melif.model.User;
import br.edu.melif.repository.AnalysisRepository;
import br.edu.melif.repository.SampleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SampleService {

    private final SampleRepository sampleRepo;
    private final AnalysisRepository analysisRepo;

    public List<Sample> findAll() {
        return sampleRepo.findAllByOrderByCodeAsc();
    }

    public Sample find(Long id) {
        return id == null ? null : sampleRepo.findById(id).orElse(null);
    }

    /** Quantidade de análises de cada amostra (id da amostra -> total). */
    public Map<Long, Long> analysisCounts() {
        Map<Long, Long> map = new HashMap<>();
        for (Object[] row : analysisRepo.countGroupedBySample()) {
            map.put((Long) row[0], (Long) row[1]);
        }
        return map;
    }

    /** @throws IllegalArgumentException com mensagem pronta para mostrar ao usuário */
    public Sample create(String code, String species, String origin, String notes, User creator) {
        String c = code == null ? "" : code.trim();
        String sp = species == null ? "" : species.trim();
        if (c.isEmpty()) throw new IllegalArgumentException("Informe o código da amostra.");
        if (sp.isEmpty()) throw new IllegalArgumentException("Informe a espécie da amostra.");
        if (sampleRepo.existsByCodeIgnoreCase(c)) {
            throw new IllegalArgumentException("Já existe uma amostra com o código \"" + c + "\".");
        }
        Sample s = new Sample();
        s.setCode(c);
        s.setSpecies(sp);
        s.setOrigin(origin == null || origin.isBlank() ? null : origin.trim());
        s.setNotes(notes == null || notes.isBlank() ? null : notes.trim());
        s.setCreatedBy(creator);
        return sampleRepo.save(s);
    }

    /** @throws IllegalArgumentException se a amostra já tem análises */
    public void delete(Long id) {
        Sample s = sampleRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Amostra não encontrada."));
        if (analysisRepo.countBySample(s) > 0) {
            throw new IllegalArgumentException(
                    "A amostra \"" + s.getCode() + "\" já tem análises e não pode ser excluída.");
        }
        sampleRepo.delete(s);
    }
}
