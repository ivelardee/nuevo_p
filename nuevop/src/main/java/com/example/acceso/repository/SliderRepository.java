// src/main/java/com/example/acceso/repository/SliderRepository.java
package com.example.acceso.repository;

import com.example.acceso.model.Slider;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface SliderRepository extends JpaRepository<Slider, Long> {
    List<Slider> findByActivoTrueOrderByOrdenAsc();
}