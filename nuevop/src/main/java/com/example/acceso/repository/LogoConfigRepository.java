// src/main/java/com/example/acceso/repository/LogoConfigRepository.java
package com.example.acceso.repository;

import com.example.acceso.model.LogoConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LogoConfigRepository extends JpaRepository<LogoConfig, Long> {
}