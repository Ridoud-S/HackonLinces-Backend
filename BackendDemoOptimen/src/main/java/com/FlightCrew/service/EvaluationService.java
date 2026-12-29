package com.FlightCrew.service;

import com.FlightCrew.dto.EvaluationDTO;
import com.FlightCrew.model.Evaluation;
import com.FlightCrew.repository.EvaluationRepository;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class EvaluationService {

    private final EvaluationRepository evaluationRepository;

    public EvaluationService(EvaluationRepository evaluationRepository) {
        this.evaluationRepository = evaluationRepository;
    }

    public Evaluation saveOfflineEvaluation(EvaluationDTO dto) {
        Evaluation eval = convertToEntity(dto);
        return evaluationRepository.save(eval);
    }

    private Evaluation convertToEntity(EvaluationDTO dto) {
        Evaluation entity = new Evaluation();
        entity.setId(dto.getId() != null && !dto.getId().isEmpty()
                ? dto.getId()
                : UUID.randomUUID().toString());
        entity.setFlightNumber(dto.getFlightNumber());
        entity.setEvaluatorId(dto.getEvaluatorId());
        entity.setEvaluatorName(dto.getEvaluatorName());
        entity.setEvaluatedId(dto.getEvaluatedId());
        entity.setEvaluatedName(dto.getEvaluatedName());
        entity.setDestination(dto.getDestination());
        entity.setEvaluationDate(dto.getEvaluationDate() != null
                ? dto.getEvaluationDate()
                : LocalDateTime.now());
        entity.setScore(dto.getScore());
        entity.setEvaluatedAreas(dto.getEvaluatedAreas());
        entity.setStatus(dto.getStatus());
        entity.setLastModified(LocalDateTime.now());
        return entity;
    }
}