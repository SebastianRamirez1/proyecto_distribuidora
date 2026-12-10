package com.distribuidora.huevos.domain.repositories;

import com.distribuidora.huevos.domain.entities.EntradaInventario;
import java.time.LocalDate;
import java.util.List;

public interface EntradaInventarioRepository {

    EntradaInventario save(EntradaInventario entrada);

    /** Cargas a la bodega de esa jornada. */
    List<EntradaInventario> findByFecha(LocalDate fecha);
}
