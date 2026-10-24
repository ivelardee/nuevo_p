// src/main/java/com/example/acceso/service/SliderService.java
package com.example.acceso.service;

import com.example.acceso.model.Slider;
import com.example.acceso.repository.SliderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class SliderService {
    @Autowired
    private SliderRepository sliderRepository;

    public List<Slider> listarTodos() {
        return sliderRepository.findAll().stream().filter(s -> s.getEstado() == null || s.getEstado() != 2).toList();
    }

    public List<Slider> listarActivos() {
        return sliderRepository.findByActivoTrueOrderByOrdenAsc().stream()
                .filter(s -> s.getEstado() == null || s.getEstado() != 2).toList();
    }

    public Slider guardar(Slider slider) {
        return sliderRepository.save(slider);
    }

    public Slider buscarPorId(Long id) {
        return sliderRepository.findById(id).orElse(null);
    }

    public void eliminar(Long id) {
        Slider slider = buscarPorId(id);
        if (slider != null) {
            slider.setEstado(2);
            slider.setActivo(false);
            sliderRepository.save(slider);
        }
    }
}
