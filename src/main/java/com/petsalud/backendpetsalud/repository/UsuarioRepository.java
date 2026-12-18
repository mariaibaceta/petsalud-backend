package com.petsalud.backendpetsalud.repository;

import com.petsalud.backendpetsalud.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Acceso a los usuarios. Solo usa consultas derivadas de Spring Data, que se ejecutan parametrizadas (sin SQL concatenado).
 */
@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    /** Usuario con ese correo; el correo debe venir en minúsculas. */
    Optional<Usuario> findByEmail(String email);
}
