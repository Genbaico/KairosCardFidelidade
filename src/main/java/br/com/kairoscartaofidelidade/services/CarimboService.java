package br.com.kairoscartaofidelidade.services;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import br.com.kairoscartaofidelidade.dto.CarimboDTOResponse;
import br.com.kairoscartaofidelidade.dto.QrTokenDTOResponse;
import br.com.kairoscartaofidelidade.model.Admin;
import br.com.kairoscartaofidelidade.model.Cliente;
import br.com.kairoscartaofidelidade.model.TokenQr;
import br.com.kairoscartaofidelidade.model.Visita;
import br.com.kairoscartaofidelidade.repository.AdminRepository;
import br.com.kairoscartaofidelidade.repository.ClienteRepository;
import br.com.kairoscartaofidelidade.repository.TokenQrRepository;
import br.com.kairoscartaofidelidade.repository.VisitaRepository;

@Service
public class CarimboService {
	
	private static final int VALIDADE_TOKEN_SEGUNDOS = 60;
	private static final int CARIMBOS_POR_CARTAO = 10;
	
	private final ClienteRepository clienteRepository;
	private final TokenQrRepository tokenQrRepository;
	private final AdminRepository adminRepository;
	private final VisitaRepository visitaRepository;
	
	public CarimboService(ClienteRepository clienteRepository,
			              TokenQrRepository tokenQrRepository,
			              AdminRepository adminRepository,
			              VisitaRepository visitaRepository) {
		this.clienteRepository = clienteRepository;
		this.tokenQrRepository = tokenQrRepository;
		this.adminRepository = adminRepository;
		this.visitaRepository = visitaRepository;
	}
	
	@Transactional
	public QrTokenDTOResponse gerarToken(String emailCliente) {
		Cliente cliente = clienteRepository.findByEmail(emailCliente)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente não Encontrado"));
		
		TokenQr token = new TokenQr();
		token.setToken(UUID.randomUUID().toString());
		token.setCliente(cliente);
		token.setExpiraEm(LocalDateTime.now().plusSeconds(VALIDADE_TOKEN_SEGUNDOS));
		
		tokenQrRepository.save(token);
		
		return new QrTokenDTOResponse(token.getToken(),
				                      token.getExpiraEm(),
				                      VALIDADE_TOKEN_SEGUNDOS);
	}
	
	
	@Transactional
	public CarimboDTOResponse carimbar(String token, String emailAdmin) {
		TokenQr tokenQr = tokenQrRepository.findByToken(token.trim())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "QrCode Invalido"));
		
		if (tokenQr.isUsado()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Este QrCode já foi usado");
		}
		
		if (tokenQr.getExpiraEm().isBefore(LocalDateTime.now())) {
			throw new ResponseStatusException(HttpStatus.GONE, "Este QrCode esta expirado, peça ao cliente gerar outro");
		}
		
		Admin admin = adminRepository.findByEmail(emailAdmin)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin não encontrado"));
		
		Cliente cliente = tokenQr.getCliente();
		
		LocalDate hoje = LocalDate.now();
		boolean jaCarimbouHoje = visitaRepository
				.existsByClienteIdAndDataBetween(cliente.getId(), hoje.atStartOfDay(), hoje.atTime(LocalTime.MAX));
		
		if(jaCarimbouHoje) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "O cliente já carimbou hoje");
		}
		
		tokenQr.setUsado(true);
		
		Visita visita = new Visita();
		visita.setCliente(cliente);
		visita.setAdmin(admin);
		visitaRepository.save(visita);
		
		boolean completou = false;
		cliente.setCarimbos(cliente.getCarimbos()+ 1);
		if(cliente.getCarimbos() >= CARIMBOS_POR_CARTAO) {
			cliente.setCarimbos(0);
			cliente.setCartoesCompletos(cliente.getCartoesCompletos() +1);
			completou = true;
		}
		
		
		String mensagem = completou ? "Cartão Completo! " + cliente.getNome() + " ganhou a recompensa."
				: "Carimbo registrado para " + cliente.getNome() + ".";
		
		return new CarimboDTOResponse(cliente.getNome(),
				cliente.getCodCliente(),
				cliente.getCarimbos(),
				cliente.getCartoesCompletos(),
				completou,
				mensagem
				);
	}
	
}
