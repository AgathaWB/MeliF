package br.edu.melif.repository;

import br.edu.melif.model.AnalysisValue;
import br.edu.melif.model.Parameter;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnalysisValueRepository extends JpaRepository<AnalysisValue, Long> {

    long countByParameter(Parameter parameter);
}
