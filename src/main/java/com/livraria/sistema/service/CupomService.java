package com.livraria.sistema.service;

import com.livraria.sistema.model.Cupom;
import com.livraria.sistema.repository.CupomRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class CupomService {

    @Autowired
    private CupomRepository cupomRepository;

    public Cupom salvar(Cupom cupom) {
        return cupomRepository.save(cupom);
    }

    public List<Cupom> buscarCuponsAtivosDoCliente(Long clienteId) {
        return cupomRepository.findByClienteIdAndAtivoTrue(clienteId);
    }

    public Optional<Cupom> buscarPorCodigo(String codigo) {
        return cupomRepository.findByCodigoAndAtivoTrue(codigo);
    }

    public Optional<Cupom> buscarPorId(Long id) {
        return cupomRepository.findById(id);
    }
}