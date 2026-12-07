package br.edu.melif.repository;

import br.edu.melif.model.Sample;
import br.edu.melif.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SampleRepository extends JpaRepository<Sample, Long> {

    List<Sample> findAllByOrderByCodeAsc();

    boolean existsByCodeIgnoreCase(String code);

    @Modifying
    @Query("UPDATE Sample s SET s.createdBy = NULL WHERE s.createdBy = :user")
    int clearCreator(@Param("user") User user);
}
