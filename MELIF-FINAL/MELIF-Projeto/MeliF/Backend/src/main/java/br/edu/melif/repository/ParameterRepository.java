package br.edu.melif.repository;

import br.edu.melif.model.Parameter;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ParameterRepository extends JpaRepository<Parameter, Long> {

    List<Parameter> findAllByOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);
}
