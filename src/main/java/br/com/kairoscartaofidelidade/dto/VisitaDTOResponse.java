package br.com.kairoscartaofidelidade.dto;

import java.time.LocalDateTime;

import br.com.kairoscartaofidelidade.model.Visita;

public record VisitaDTOResponse(
		Long id,
		LocalDateTime data
		) {
	
	
	public static VisitaDTOResponse de(Visita v) {
		return new VisitaDTOResponse(v.getId(), v.getData());
	}
	
}
