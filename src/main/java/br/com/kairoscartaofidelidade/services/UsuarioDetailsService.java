package br.com.kairoscartaofidelidade.services;

import java.util.Optional;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import br.com.kairoscartaofidelidade.model.Admin;
import br.com.kairoscartaofidelidade.repository.AdminRepository;
import br.com.kairoscartaofidelidade.repository.ClienteRepository;

@Service
public class UsuarioDetailsService implements UserDetailsService {
	
	private final AdminRepository adminRepository;
	private final ClienteRepository clienteRepository;
	public UsuarioDetailsService(AdminRepository adminRepository, 
			                     ClienteRepository clienteRepository) {
		this.adminRepository = adminRepository;
		this.clienteRepository = clienteRepository;
	}
	
	@Override
	public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
		String email = username.trim().toLowerCase();
		
		Optional<Admin> admin = adminRepository.findByEmail(email);
		if (admin.isPresent()) {
			return User.withUsername(admin.get().getEmail()).password(admin.get()
					.getSenha()).roles("ADMIN").build();
		}
		
		return clienteRepository.findByEmail(email).map(c -> User.withUsername(c.getEmail())
				.password(c.getSenha()).roles("CLIENTE").build())
				.orElseThrow(() -> new UsernameNotFoundException("Usuario não Encontrado"));
		
		
	}
	
	
}
