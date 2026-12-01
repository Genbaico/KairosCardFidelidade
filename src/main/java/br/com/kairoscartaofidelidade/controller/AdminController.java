package br.com.kairoscartaofidelidade.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.kairoscartaofidelidade.dto.CarimboDTORequest;
import br.com.kairoscartaofidelidade.dto.CarimboDTOResponse;
import br.com.kairoscartaofidelidade.dto.ResumoAdminDTOResponse;
import br.com.kairoscartaofidelidade.services.AdminService;
import br.com.kairoscartaofidelidade.services.CarimboService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
	
	private final CarimboService carimboService;
	private final AdminService adminService;
	
	public AdminController(CarimboService carimboservice,
			 			   AdminService adminService) {
		this.carimboService = carimboservice;
		this.adminService = adminService;
	}
	
	@PostMapping("/carimbos")
	public CarimboDTOResponse carimbar(@Valid @RequestBody CarimboDTORequest req, Authentication auth) {
		return carimboService.carimbar(req.token(), auth.getName());
	}
	
	@GetMapping("/resumo")
	public ResumoAdminDTOResponse resumo() {
		return adminService.resumo();
	}
	
}
