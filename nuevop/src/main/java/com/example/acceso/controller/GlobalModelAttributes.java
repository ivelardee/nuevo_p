package com.example.acceso.controller;

import com.example.acceso.model.LogoConfig;
import com.example.acceso.service.LogoConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class GlobalModelAttributes {

    @Autowired
    private LogoConfigService logoConfigService;

    @ModelAttribute("appCsrf")
    public String appCsrf(jakarta.servlet.http.HttpSession session) { return com.example.acceso.config.OperacionSecurityInterceptor.token(session); }

    @ModelAttribute("logoConfig")
    public LogoConfig logoConfig() {
        return logoConfigService.obtenerConfig();
    }

    @ModelAttribute("logoDisponible")
    public boolean logoDisponible() {
        return logoConfigService.logoDisponible(logoConfigService.obtenerConfig());
    }
}
