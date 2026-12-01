package com.pixguard.backend.controller;

import java.util.List;

import com.pixguard.backend.dto.TipoGolpeResponse;
import com.pixguard.backend.service.TipoGolpeService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TipoGolpeController {

    private final TipoGolpeService service;

    public TipoGolpeController(TipoGolpeService service) {
        this.service = service;
    }

    @GetMapping("/api/public/tipos-golpe")
    public List<TipoGolpeResponse> listar() {
        return service.listarAtivos();
    }
}
