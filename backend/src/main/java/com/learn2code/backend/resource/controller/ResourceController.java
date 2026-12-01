package com.learn2code.backend.resource.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.learn2code.backend.resource.model.Resource;
import com.learn2code.backend.resource.service.ResourceService;
import com.learn2code.backend.resource.dto.RateResourceRequest;

@RestController
@RequestMapping("/api/v1/resources")
public class ResourceController {

    public ResourceController(ResourceService resourceService, com.learn2code.backend.auth.service.CurrentUser current) {
        this.resourceService = resourceService;
        this.current = current;
    }

    private final ResourceService resourceService;

    private final com.learn2code.backend.auth.service.CurrentUser current;

    @GetMapping("/{topic}")
    public List<Resource> getResource(@PathVariable String topic) {
        return resourceService.getResourcesByTopic(topic);
    }

    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public Resource addResource(@jakarta.validation.Valid @RequestBody com.learn2code.backend.resource.dto.CreateResourceRequest request, java.security.Principal principal) {
        Resource resource = new Resource(request.title(), request.url(), request.description(), request.topic(), current.require(principal).getUsername());
        return resourceService.addResource(resource);
    }

    @PutMapping("/{id}/rate")
    public ResponseEntity<Resource> rateResource(
            @PathVariable Long id,
            @jakarta.validation.Valid @RequestBody RateResourceRequest payload, java.security.Principal principal) {

        if (payload.score() == null) {
            return ResponseEntity.badRequest().build();
        }
        Resource updated = resourceService.rateResource(id, payload.score(), current.require(principal).getId());
        return ResponseEntity.ok(updated);
    }
}
