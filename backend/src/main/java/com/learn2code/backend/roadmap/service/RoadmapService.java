package com.learn2code.backend.roadmap.service;

import com.learn2code.backend.roadmap.dto.RoadmapStepDTO;
import com.learn2code.backend.roadmap.model.RoadmapStep;
import com.learn2code.backend.roadmap.model.UserProgress;
import com.learn2code.backend.roadmap.repository.RoadmapStepRepository;
import com.learn2code.backend.roadmap.repository.UserProgressRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class RoadmapService {

    public RoadmapService(RoadmapStepRepository stepRepository, UserProgressRepository progressRepository) {
        this.stepRepository = stepRepository;
        this.progressRepository = progressRepository;
    }

    private final RoadmapStepRepository stepRepository;

    private final UserProgressRepository progressRepository;

    // Logic: Get all steps + check if user completed them
    public List<RoadmapStepDTO> getRoadmapForUser(String topic, Long userId) {
        List<RoadmapStep> steps = stepRepository.findByTopicOrderByStepOrderAsc(topic);
        List<RoadmapStepDTO> response = new ArrayList<>();

        for (RoadmapStep step : steps) {
            boolean isCompleted = false;
            if (userId != null) {
                Optional<UserProgress> prog = progressRepository.findByUserIdAndStepId(userId, step.getId());
                if (prog.isPresent() && prog.get().isCompleted()) {
                    isCompleted = true;
                }
            }
            response.add(new RoadmapStepDTO(step.getId(), step.getTitle(), step.getDescription(), isCompleted));
        }
        return response;
    }

    // Explicit state plus a row lock makes concurrent writes safe.
    @org.springframework.transaction.annotation.Transactional
    public void setProgress(Long userId, Long stepId, boolean completed) {
        stepRepository.lockById(stepId).orElseThrow(() -> new com.learn2code.backend.common.exception.ResourceNotFoundException("Step not found"));
        Optional<UserProgress> existing = progressRepository.findByUserIdAndStepId(userId, stepId);

        if (existing.isPresent()) {
            UserProgress prog = existing.get();
            prog.setCompleted(completed);
            progressRepository.save(prog);
        } else {
            UserProgress newProg = new UserProgress(userId, stepId, completed);
            progressRepository.save(newProg);
        }
    }

    // Logic: Add new step (Admin)
    public RoadmapStep addStep(RoadmapStep step) {
        return stepRepository.save(step);
    }
    public RoadmapStep saveStep(Long id, com.learn2code.backend.roadmap.dto.SaveStepRequest request) {
        RoadmapStep step = id == null ? new RoadmapStep() : stepRepository.findById(id)
            .orElseThrow(() -> new com.learn2code.backend.common.exception.ResourceNotFoundException("Step not found"));
        if (id == null) {
            step.setTopic(request.topic());
            int nextOrder = stepRepository.findByTopicOrderByStepOrderAsc(request.topic()).stream().mapToInt(RoadmapStep::getStepOrder).max().orElse(0) + 1;
            step.setStepOrder(nextOrder);
        }
        step.setTitle(request.title()); step.setDescription(request.description());
        return stepRepository.save(step);
    }
    @org.springframework.transaction.annotation.Transactional
    public void deleteStep(Long id) {
        if (!stepRepository.existsById(id)) throw new com.learn2code.backend.common.exception.ResourceNotFoundException("Step not found");
        progressRepository.deleteByStepId(id); stepRepository.deleteById(id);
    }
}
