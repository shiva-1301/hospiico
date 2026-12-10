package com.hospitalfinder.backend.entity;

import java.time.LocalDateTime;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * An emergency SOS raised from the LifeLink Android app.
 * Stores who raised it, where they were and the nearest hospital at that moment.
 */
@Document(collection = "sos_alerts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SosAlert {
    @Id
    private String id;
    private String userId;
    private String userName;
    private String userPhone;
    private Double latitude;
    private Double longitude;
    private String message;
    private String status; // OPEN, ACKNOWLEDGED, RESOLVED
    private String nearestClinicId;
    private String nearestClinicName;
    private LocalDateTime createdAt;
}
