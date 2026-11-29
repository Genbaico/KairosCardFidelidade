package br.com.kairoscartaofidelidade.dto;

import java.time.LocalDateTime;

import br.com.kairoscartaofidelidade.model.Visita;

public record VisitaAdminDTOResponse(
		LocalDateTime data,
		String nomeCliente,
		String codCliente,
		String adminEmail
		) {

	
	public static VisitaAdminDTOResponse de(Visita v) {
		return new VisitaAdminDTOResponse(v.getData(),
				v.getCliente().getNome(),
				v.getCliente().getCodCliente(),
				v.getAdmin().getEmail());
	}
}
