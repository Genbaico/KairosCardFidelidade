package br.com.kairoscartaofidelidade.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.kairoscartaofidelidade.dto.CarimboDTORequest;
import br.com.kairoscartaofidelidade.dto.CarimboDTOResponse;
import br.com.kairoscartaofidelidade.services.CarimboService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
	
	private final CarimboService carimboService;
	
	public AdminController(CarimboService carimboservice) {
		this.carimboService = carimboservice;	
	}
	
	@PostMapping("/carimbos")
	public CarimboDTOResponse carimbar(@Valid @RequestBody CarimboDTORequest req, Authentication auth) {
		return carimboService.carimbar(req.token(), auth.getName());
	}
	
}
