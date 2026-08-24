package br.edu.melif.service;

import br.edu.melif.dto.AnalysisFilterDTO;
import br.edu.melif.model.Analysis;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public class AnalysisSpecification {

    public static Specification<Analysis> withFilter(AnalysisFilterDTO filter, Long currentUserId, boolean isAdmin) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (!isAdmin) {
                predicates.add(cb.equal(root.get("user").get("id"), currentUserId));
            } else if (filter.getUserId() != null) {
                predicates.add(cb.equal(root.get("user").get("id"), filter.getUserId()));
            }

            if (filter.getYearFrom() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("year"), filter.getYearFrom()));
            }
            if (filter.getYearTo() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("year"), filter.getYearTo()));
            }
            if (filter.getSpecies() != null && !filter.getSpecies().isEmpty()) {
                predicates.add(root.get("species").in(filter.getSpecies()));
            }
            if (filter.getSampleCode() != null && !filter.getSampleCode().isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("sampleCode")),
                        "%" + filter.getSampleCode().toLowerCase() + "%"));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
