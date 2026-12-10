package com.hospitalfinder.backend.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Body of POST /api/sos sent by the LifeLink Android app. */
@Getter
@Setter
@NoArgsConstructor
public class SosRequestDTO {
    private Double latitude;
    private Double longitude;
    private String message;
}
