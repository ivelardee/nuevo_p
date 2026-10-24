package com.example.acceso.repository;
import com.example.acceso.model.CuponConvenio;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface CuponConvenioRepository extends JpaRepository<CuponConvenio,Long>{ Optional<CuponConvenio> findByCodigoIgnoreCase(String codigo); }
