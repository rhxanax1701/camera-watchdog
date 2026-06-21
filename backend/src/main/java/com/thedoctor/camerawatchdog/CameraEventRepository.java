package com.thedoctor.camerawatchdog;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CameraEventRepository extends JpaRepository<CameraEvent, Long> {
    List<CameraEvent> findAllByOrderByOccurredAtDesc();
}
