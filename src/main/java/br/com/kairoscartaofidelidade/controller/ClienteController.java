package br.com.kairoscartaofidelidade.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.kairoscartaofidelidade.dto.ClienteCadastroDTORequest;
import br.com.kairoscartaofidelidade.dto.ClienteDTOResponse;
import br.com.kairoscartaofidelidade.dto.QrTokenDTOResponse;
import br.com.kairoscartaofidelidade.dto.VisitaDTOResponse;
import br.com.kairoscartaofidelidade.services.CarimboService;
import br.com.kairoscartaofidelidade.services.ClienteService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class ClienteController {

	private final ClienteService clienteService;
	private final CarimboService carimboService;
	public ClienteController(ClienteService clienteService,
			                 CarimboService carimboService) {
		this.clienteService = clienteService;
		this.carimboService = carimboService;
	}
	
	@PostMapping("/auth/cadastro")
	@ResponseStatus(HttpStatus.CREATED)
	public ClienteDTOResponse cadastrar(@Valid @RequestBody ClienteCadastroDTORequest req) {
		return clienteService.cadastrar(req);
	}
	
	@GetMapping("/clientes/me")
	public ClienteDTOResponse minhaConta(Authentication auth) {
		return clienteService.buscarEmail(auth.getName());
	}
	
	@PostMapping("/clientes/me/historico")
	public List<VisitaDTOResponse> historico(Authentication auth){
		return clienteService.historico(auth.getName());
	}
	
	@PostMapping("/clientes/me/qr")
	public QrTokenDTOResponse gerarQr(Authentication auth) {
		return carimboService.gerarToken(auth.getName());
	}
	
}
