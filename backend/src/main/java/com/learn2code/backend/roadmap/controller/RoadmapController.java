package com.learn2code.backend.roadmap.controller;
import java.security.Principal;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import com.learn2code.backend.roadmap.dto.*;
import com.learn2code.backend.roadmap.model.RoadmapStep;
import com.learn2code.backend.roadmap.service.RoadmapService;
import com.learn2code.backend.auth.service.CurrentUser;
@RestController @RequestMapping("/api/v1/roadmaps")
public class RoadmapController {
 private final com.learn2code.backend.roadmap.service.ProgressCommands progress;
 private final RoadmapService roadmaps; private final CurrentUser current;
 public RoadmapController(RoadmapService roadmaps, CurrentUser current, com.learn2code.backend.roadmap.service.ProgressCommands progress) { this.progress=progress; this.roadmaps=roadmaps; this.current=current; }
 @GetMapping("/{topic}")
 public List<RoadmapStepDTO> get(@PathVariable String topic, Principal principal) {
  return roadmaps.getRoadmapForUser(topic,principal == null ? null : current.require(principal).getId());
 }
 @PutMapping("/{stepId}/progress")
 public ProgressRequest setProgress(@PathVariable Long stepId, @RequestHeader("Idempotency-Key") String key,
         @Valid @RequestBody ProgressRequest request, Principal principal) {
  return progress.set(current.require(principal).getId(), stepId, key, request);
 }
 @PostMapping @PreAuthorize("hasRole('ADMIN')")
 public RoadmapStep add(@Valid @RequestBody SaveStepRequest request) { return roadmaps.saveStep(null,request); }
 @PutMapping("/{id}") @PreAuthorize("hasRole('ADMIN')")
 public RoadmapStep update(@PathVariable Long id, @Valid @RequestBody SaveStepRequest request) { return roadmaps.saveStep(id,request); }
 @DeleteMapping("/{id}") @PreAuthorize("hasRole('ADMIN')")
 public void delete(@PathVariable Long id) { roadmaps.deleteStep(id); }
}
