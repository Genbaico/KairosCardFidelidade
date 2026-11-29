package br.com.kairoscartaofidelidade.dto;

import java.util.List;

public record ResumoAdminDTOResponse(
		Long totalCLientes,
		Long visitasHoje,
		Long totalVisitas,
		Long cartoesCompletos,
		List<VisitaAdminDTOResponse> ultimasVisitas
		) {

}
