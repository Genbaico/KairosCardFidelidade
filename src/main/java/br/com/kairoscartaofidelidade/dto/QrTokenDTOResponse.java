package br.com.kairoscartaofidelidade.dto;

import java.time.LocalDateTime;

public record QrTokenDTOResponse(
		String token,
		LocalDateTime expiraEm,
		int validadeSegundos
		) {

}
