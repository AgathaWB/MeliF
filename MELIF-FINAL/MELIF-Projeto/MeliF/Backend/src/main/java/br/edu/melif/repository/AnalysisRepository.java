package br.edu.melif.repository;

import br.edu.melif.model.Analysis;
import br.edu.melif.model.Sample;
import br.edu.melif.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AnalysisRepository extends JpaRepository<Analysis, Long>,
        JpaSpecificationExecutor<Analysis> {

    List<Analysis> findByUser(User user);

    List<Analysis> findByUserOrderByCreatedAtDesc(User user);

    List<Analysis> findAllByOrderByCreatedAtDesc();

    boolean existsBySampleCodeIgnoreCase(String sampleCode);

    @Query("SELECT DISTINCT a.species FROM Analysis a ORDER BY a.species")
    List<String> findDistinctSpecies();

    @Query("SELECT DISTINCT a.year FROM Analysis a ORDER BY a.year DESC")
    List<Integer> findDistinctYears();

    @Query("SELECT COUNT(a) FROM Analysis a WHERE a.user = :user")
    long countByUser(@Param("user") User user);

    long countBySample(Sample sample);

    @Query("SELECT a.sample.id, COUNT(a) FROM Analysis a WHERE a.sample IS NOT NULL GROUP BY a.sample.id")
    List<Object[]> countGroupedBySample();
}
