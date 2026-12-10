package com.hospitalfinder.backend.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.hospitalfinder.backend.entity.SosAlert;

public interface SosAlertRepository extends MongoRepository<SosAlert, String> {
    List<SosAlert> findByUserIdOrderByCreatedAtDesc(String userId);
}
