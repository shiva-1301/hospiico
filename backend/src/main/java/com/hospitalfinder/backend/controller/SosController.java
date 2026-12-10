package com.hospitalfinder.backend.controller;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.hospitalfinder.backend.dto.NearbyClinicDTO;
import com.hospitalfinder.backend.dto.SosRequestDTO;
import com.hospitalfinder.backend.dto.SosResponseDTO;
import com.hospitalfinder.backend.entity.Clinic;
import com.hospitalfinder.backend.entity.SosAlert;
import com.hospitalfinder.backend.entity.User;
import com.hospitalfinder.backend.repository.ClinicRepository;
import com.hospitalfinder.backend.repository.SosAlertRepository;
import com.hospitalfinder.backend.repository.UserRepository;

/**
 * Emergency SOS endpoint used by the LifeLink Android app.
 *
 * POST /api/sos      - authenticated (Bearer JWT). Stores the alert with the caller's location and
 *                      returns the 3 nearest hospitals so the app can show / call them immediately.
 * GET  /api/sos/mine - authenticated. The caller's previous alerts, newest first.
 *
 * Both paths fall under anyRequest().authenticated() in SecurityConfig, so no security changes are needed.
 * Errors are returned as JSON ({"error": "..."}) so mobile clients can parse them.
 */
@RestController
@RequestMapping("/api/sos")
public class SosController {

    private static final int NEAREST_LIMIT = 3;

    private final SosAlertRepository sosAlertRepository;
    private final ClinicRepository clinicRepository;
    private final UserRepository userRepository;

    public SosController(SosAlertRepository sosAlertRepository, ClinicRepository clinicRepository,
            UserRepository userRepository) {
        this.sosAlertRepository = sosAlertRepository;
        this.clinicRepository = clinicRepository;
        this.userRepository = userRepository;
    }

    @PostMapping
    public ResponseEntity<?> raiseSos(@RequestBody SosRequestDTO request) {
        User user = currentUser();
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }
        if (request == null || request.getLatitude() == null || request.getLongitude() == null
                || request.getLatitude() < -90 || request.getLatitude() > 90
                || request.getLongitude() < -180 || request.getLongitude() > 180) {
            return ResponseEntity.badRequest().body(Map.of("error", "Valid latitude and longitude are required"));
        }

        double lat = request.getLatitude();
        double lng = request.getLongitude();
        List<NearbyClinicDTO> nearest = nearestClinics(lat, lng);

        SosAlert alert = new SosAlert();
        alert.setUserId(user.getId());
        alert.setUserName(user.getName());
        alert.setUserPhone(user.getPhone());
        alert.setLatitude(lat);
        alert.setLongitude(lng);
        alert.setMessage(request.getMessage() != null && request.getMessage().length() > 500
                ? request.getMessage().substring(0, 500)
                : request.getMessage());
        alert.setStatus("OPEN");
        alert.setCreatedAt(LocalDateTime.now());
        if (!nearest.isEmpty()) {
            alert.setNearestClinicId(nearest.get(0).getClinicId());
            alert.setNearestClinicName(nearest.get(0).getName());
        }
        alert = sosAlertRepository.save(alert);

        return ResponseEntity.status(HttpStatus.CREATED).body(new SosResponseDTO(alert, nearest));
    }

    @GetMapping("/mine")
    public ResponseEntity<?> myAlerts() {
        User user = currentUser();
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }
        List<SosResponseDTO> alerts = sosAlertRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(a -> new SosResponseDTO(a, List.of()))
                .toList();
        return ResponseEntity.ok(alerts);
    }

    private User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
            return null;
        }
        return userRepository.findByEmail(auth.getName());
    }

    private List<NearbyClinicDTO> nearestClinics(double lat, double lng) {
        return clinicRepository.findAll().stream()
                .filter(c -> c.getLatitude() != null && c.getLongitude() != null)
                .map(c -> toNearby(c, haversineKm(lat, lng, c.getLatitude(), c.getLongitude())))
                .sorted(Comparator.comparingDouble(NearbyClinicDTO::getDistanceKm))
                .limit(NEAREST_LIMIT)
                .toList();
    }

    private NearbyClinicDTO toNearby(Clinic clinic, double distanceKm) {
        double rounded = Math.round(distanceKm * 100.0) / 100.0;
        // Same speed heuristic as ClinicController (20/30/40 km/h by distance band).
        double speed = distanceKm < 5 ? 20.0 : distanceKm < 20 ? 30.0 : 40.0;
        int etaMinutes = (int) Math.round(distanceKm / speed * 60);
        return new NearbyClinicDTO(clinic, rounded, etaMinutes);
    }

    private static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        final double r = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                        * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
