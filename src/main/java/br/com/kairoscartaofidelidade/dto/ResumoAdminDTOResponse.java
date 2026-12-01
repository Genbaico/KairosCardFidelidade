package br.com.kairoscartaofidelidade.dto;

import java.util.List;

public record ResumoAdminDTOResponse(
		Long totalClientes,
		Long visitasHoje,
		Long totalVisitas,
		Long cartoesCompletos,
		List<VisitaAdminDTOResponse> ultimasVisitas
		) {

}
