package com.hospitalfinder.backend.dto;

import java.util.List;

import com.hospitalfinder.backend.entity.SosAlert;

import lombok.Getter;
import lombok.Setter;

/** Response of POST /api/sos: the stored alert plus the nearest hospitals to call. */
@Getter
@Setter
public class SosResponseDTO {
    private String id;
    private String status;
    private Double latitude;
    private Double longitude;
    private String message;
    private String createdAt;
    private List<NearbyClinicDTO> nearestHospitals;

    public SosResponseDTO(SosAlert alert, List<NearbyClinicDTO> nearestHospitals) {
        this.id = alert.getId();
        this.status = alert.getStatus();
        this.latitude = alert.getLatitude();
        this.longitude = alert.getLongitude();
        this.message = alert.getMessage();
        this.createdAt = alert.getCreatedAt() != null ? alert.getCreatedAt().toString() : null;
        this.nearestHospitals = nearestHospitals;
    }
}
