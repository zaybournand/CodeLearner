package com.learn2code.backend.roadmap.service;

import com.learn2code.backend.reliability.IdempotentRequests;
import com.learn2code.backend.roadmap.dto.ProgressRequest;
import org.springframework.stereotype.Service;

@Service
public class ProgressCommands {
    private final IdempotentRequests requests;
    private final RoadmapService roadmaps;
    public ProgressCommands(IdempotentRequests requests, RoadmapService roadmaps) { this.requests = requests; this.roadmaps = roadmaps; }
    public ProgressRequest set(long userId, long stepId, String key, ProgressRequest request) {
        return requests.execute(userId, key, "progress.set:" + stepId, request, ProgressRequest.class, () -> {
            roadmaps.setProgress(userId, stepId, request.completed());
            return request;
        });
    }
}
