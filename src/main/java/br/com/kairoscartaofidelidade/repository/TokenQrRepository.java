package br.com.kairoscartaofidelidade.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import br.com.kairoscartaofidelidade.model.TokenQr;

@Repository
public interface TokenQrRepository extends JpaRepository<TokenQr, Long> {
	
	Optional<TokenQr> findByToken(String token);
}
