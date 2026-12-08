package com.distribuidora.huevos.domain.repositories;

import com.distribuidora.huevos.domain.entities.Cliente;
import java.util.List;
import java.util.Optional;

public interface ClienteRepository {

    Cliente save(Cliente cliente);

    Optional<Cliente> findById(Long id);

    List<Cliente> findAll();

    void deleteById(Long id);

    /**
     * {@code true} si otro cliente ya usa ese nombre, sin distinguir mayúsculas.
     *
     * @param excluirId el propio cliente al editarlo; {@code null} al crear
     */
    boolean existeOtroConNombre(String nombre, Long excluirId);
}
