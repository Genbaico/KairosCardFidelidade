package br.com.kairoscartaofidelidade.services;

import java.security.SecureRandom;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import br.com.kairoscartaofidelidade.dto.ClienteCadastroDTORequest;
import br.com.kairoscartaofidelidade.dto.ClienteDTOResponse;
import br.com.kairoscartaofidelidade.dto.VisitaDTOResponse;
import br.com.kairoscartaofidelidade.model.Cliente;
import br.com.kairoscartaofidelidade.repository.AdminRepository;
import br.com.kairoscartaofidelidade.repository.ClienteRepository;
import br.com.kairoscartaofidelidade.repository.VisitaRepository;


@Service
public class ClienteService {
	
	private static final String PREFIXO_COD = "KR-";
	private final SecureRandom random = new SecureRandom();
	
	private final ClienteRepository clienteRepository;
	private final AdminRepository adminRepository;
	private final VisitaRepository visitaRepository;
	private final PasswordEncoder passwordEncoder;
	
	
	public ClienteService(ClienteRepository clienteRepository,
						  AdminRepository adminRepository,
						  VisitaRepository visitaRepository,
						  PasswordEncoder passwordEncoder) {
		this.clienteRepository = clienteRepository;
		this.adminRepository = adminRepository;
		this.visitaRepository = visitaRepository;
		this.passwordEncoder = passwordEncoder;
	}
	
	
	@Transactional
	public ClienteDTOResponse cadastrar(ClienteCadastroDTORequest req) {
		
		String email = normalizarEmail(req.email());
		
		if (clienteRepository.existsByEmail(email) || adminRepository.existsByEmail(email)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Email já cadastrado");
		}
		
		if (clienteRepository.existsByCpf(req.cpf())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "CPF já cadastrado");
		}
		
		Cliente cliente = new Cliente();
		cliente.setNome(req.nome().trim());
		cliente.setCpf(req.cpf());
		cliente.setEmail(email);
		cliente.setSenha(passwordEncoder.encode(req.senha()));
		cliente.setCodCliente(gerarCodigoUnico());
		
		Cliente salvo = clienteRepository.save(cliente);
		return ClienteDTOResponse.de(salvo);
	}
	
	@Transactional(readOnly = true)
	public ClienteDTOResponse buscarEmail(String email) {
		return ClienteDTOResponse.de(buscarEntidade(email));
	}
	
	@Transactional(readOnly = true)
	public List<VisitaDTOResponse> historico(String email){
		Cliente cliente = buscarEntidade(email);
		return visitaRepository.findTop20ByClienteIdOrderByDataDesc(cliente.getId())
				.stream().map(VisitaDTOResponse::de).toList();
	}
	
	
	private Cliente buscarEntidade(String email) {
		return clienteRepository.findByEmail(normalizarEmail(email)).orElseThrow(() 
				-> new ResponseStatusException(HttpStatus.NOT_FOUND, "cliente não encontrado"));
	}

	private String normalizarEmail(String email) {
		return email.trim().toLowerCase();
	}
	
	private String gerarCodigoUnico() {
		String codigo;
		do {
			codigo = PREFIXO_COD + String.format("%04x", random.nextInt(0x10000));
		} while (clienteRepository.existsByCodCliente(codigo));
		
		return codigo;
		
	}
	
}