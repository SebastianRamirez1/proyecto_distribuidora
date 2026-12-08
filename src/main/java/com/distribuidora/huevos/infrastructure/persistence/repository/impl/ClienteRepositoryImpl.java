package com.distribuidora.huevos.infrastructure.persistence.repository.impl;

import com.distribuidora.huevos.domain.entities.Cliente;
import com.distribuidora.huevos.domain.repositories.ClienteRepository;
import com.distribuidora.huevos.infrastructure.persistence.mapper.ClienteJpaMapper;
import com.distribuidora.huevos.infrastructure.persistence.repository.ClienteJpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;

@Repository
public class ClienteRepositoryImpl implements ClienteRepository {

    private final ClienteJpaRepository jpaRepository;
    private final ClienteJpaMapper mapper;

    public ClienteRepositoryImpl(ClienteJpaRepository jpaRepository, ClienteJpaMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public Cliente save(Cliente cliente) {
        return mapper.toDomain(jpaRepository.save(mapper.toJpa(cliente)));
    }

    @Override
    public Optional<Cliente> findById(Long id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<Cliente> findAll() {
        return jpaRepository.findAll().stream().map(mapper::toDomain).collect(Collectors.toList());
    }

    @Override
    public boolean existeOtroConNombre(String nombre, Long excluirId) {
        return excluirId == null
                ? jpaRepository.existsByNombreIgnoreCase(nombre)
                : jpaRepository.existsByNombreIgnoreCaseAndIdNot(nombre, excluirId);
    }

    @Override
    public void deleteById(Long id) {
        jpaRepository.deleteById(id);
    }
}
