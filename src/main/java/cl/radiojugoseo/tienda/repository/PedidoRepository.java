package cl.radiojugoseo.tienda.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.radiojugoseo.tienda.entity.Pedido;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    List<Pedido> findByUsuarioIdOrderByFechaCreacionDesc(Long usuarioId);

    List<Pedido> findAllByOrderByFechaCreacionDesc();
}