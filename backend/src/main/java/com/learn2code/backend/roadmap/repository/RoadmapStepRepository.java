package com.learn2code.backend.roadmap.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.learn2code.backend.roadmap.model.RoadmapStep;

@Repository
public interface RoadmapStepRepository extends JpaRepository<RoadmapStep, Long> {

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM RoadmapStep r WHERE r.id = :id")
    java.util.Optional<RoadmapStep> lockById(@org.springframework.data.repository.query.Param("id") Long id);

    List<RoadmapStep> findByTopicOrderByStepOrderAsc(String topic);

    @Query("SELECT DISTINCT r.topic FROM RoadmapStep r")
    List<String> findDistinctTopics();
}
