package br.com.kairoscartaofidelidade.services;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.kairoscartaofidelidade.dto.ResumoAdminDTOResponse;
import br.com.kairoscartaofidelidade.dto.VisitaAdminDTOResponse;
import br.com.kairoscartaofidelidade.repository.ClienteRepository;
import br.com.kairoscartaofidelidade.repository.VisitaRepository;

@Service
public class AdminService {
	
	private final ClienteRepository clienteRepository;
	private final VisitaRepository visitaRepository;
	public AdminService(ClienteRepository clienteRepository,
			            VisitaRepository visitaRepository) {
		this.clienteRepository = clienteRepository;
		this.visitaRepository = visitaRepository;
	}
	
	@Transactional(readOnly = true)
	public ResumoAdminDTOResponse resumo() {
		
		LocalDate hoje = LocalDate.now();
		Long visitasHoje = visitaRepository.countByDataBetween(hoje.atStartOfDay(), hoje.atTime(LocalTime.MAX));
		
		List<VisitaAdminDTOResponse> ultimas = visitaRepository.findTop10ByOrderByDataDesc()
				.stream().map(VisitaAdminDTOResponse::de).toList();
		
		return new ResumoAdminDTOResponse(clienteRepository.count(),
				visitasHoje,
				visitaRepository.count(),
				clienteRepository.somarCartoesCompletos(),
				ultimas);
	}
	
	
	
}
