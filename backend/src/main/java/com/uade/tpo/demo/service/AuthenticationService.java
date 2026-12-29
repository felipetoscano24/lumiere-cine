package com.uade.tpo.demo.service;

import java.util.UUID;

import java.time.LocalDateTime;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.uade.tpo.demo.controllers.auth.AuthenticationRequest;
import com.uade.tpo.demo.controllers.auth.AuthenticationResponse;
import com.uade.tpo.demo.controllers.auth.RegisterRequest;
import com.uade.tpo.demo.controllers.config.JwtService;
import com.uade.tpo.demo.entity.Rol;
import com.uade.tpo.demo.entity.Usuario;
import com.uade.tpo.demo.exceptions.EmailYaRegistradoException;
import com.uade.tpo.demo.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthenticationService {
        private static final int MAXIMO_DEMOS_POR_HORA = 60;

        private final UsuarioRepository repository;
        private final PasswordEncoder passwordEncoder;
        private final JwtService jwtService;
        private final AuthenticationManager authenticationManager;

        @Transactional
        public AuthenticationResponse register(RegisterRequest request) throws EmailYaRegistradoException {
                if (repository.existsByEmail(request.getEmail())) {
                        throw new EmailYaRegistradoException();
                }

                var user = Usuario.builder()
                                .nombreUsuario(request.getUsername())
                                .email(request.getEmail())
                                .password(passwordEncoder.encode(request.getPassword()))
                                .nombre(request.getNombre())
                                .apellido(request.getApellido())
                                .telefono(request.getTelefono())
                                // El rol no se acepta desde el request: el registro siempre crea USER.
                                .rol(Rol.USER)
                                .creadoEn(LocalDateTime.now())
                                .build();

                repository.save(user);
                var jwtToken = jwtService.generateToken(user);
                return AuthenticationResponse.builder()
                                .accessToken(jwtToken)
                                .rol(user.getRol().name())
                                .nombre(user.getNombre())
                                .fotoPerfil(user.getFotoPerfil())
                                .build();
        }

        // Cada visita tiene su propio usuario demo: si compartieran uno, compartirian tambien el carrito.
        // UsuariosDemoScheduler los borra al dia siguiente.
        @Transactional
        public AuthenticationResponse crearDemo() {
                if (repository.countByRolAndCreadoEnAfter(Rol.ADMIN_DEMO, LocalDateTime.now().minusHours(1)) >= MAXIMO_DEMOS_POR_HORA) {
                        throw new IllegalStateException("Hay muchas visitas en este momento. Probá de nuevo en un rato.");
                }

                String codigo = UUID.randomUUID().toString();
                var user = Usuario.builder()
                                .nombreUsuario("demo")
                                .email("demo-" + codigo + "@demo.invalid")
                                // Nadie conoce esta clave: al demo solo se entra por este endpoint.
                                .password(passwordEncoder.encode(UUID.randomUUID().toString()))
                                .nombre("Usuario")
                                .apellido("Demo")
                                .rol(Rol.ADMIN_DEMO)
                                .creadoEn(LocalDateTime.now())
                                .build();
                repository.save(user);
                return AuthenticationResponse.builder()
                                .accessToken(jwtService.generateToken(user))
                                .rol(user.getRol().name())
                                .nombre(user.getNombre())
                                .build();
        }

        public AuthenticationResponse authenticate(AuthenticationRequest request) {
                authenticationManager.authenticate(
                                new UsernamePasswordAuthenticationToken(
                                                request.getEmail(),
                                                request.getPassword()));
                var user = repository.findByEmail(request.getEmail())
                                .orElseThrow();
                var jwtToken = jwtService.generateToken(user);
                return AuthenticationResponse.builder()
                                .accessToken(jwtToken)
                                .rol(user.getRol() != null ? user.getRol().name() : null)
                                .nombre(user.getNombre())
                                .fotoPerfil(user.getFotoPerfil())
                                .build();
        }
}
