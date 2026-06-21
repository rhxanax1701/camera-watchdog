package com.thedoctor.camerawatchdog;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/events")
public class CameraEventController {

    @Autowired
    private CameraEventRepository repository;

    @PostMapping
    public ResponseEntity<CameraEvent> createEvent(@RequestBody CameraEvent event) {
        CameraEvent saved = repository.save(event);
        return ResponseEntity.ok(saved);
    }

    @GetMapping
    public List<CameraEvent> getEvents() {
        return repository.findAllByOrderByOccurredAtDesc();
    }
}
