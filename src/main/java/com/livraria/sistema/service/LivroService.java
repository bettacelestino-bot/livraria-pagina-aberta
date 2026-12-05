package com.livraria.sistema.service;

import com.livraria.sistema.model.Livro;
import com.livraria.sistema.repository.LivroRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class LivroService {

    @Autowired
    private LivroRepository livroRepository;

    public List<Livro> listarTodos() {
        return livroRepository.findAll();
    }

    public List<Livro> buscar(String termo) {
        if (termo == null || termo.trim().isEmpty()) {
            return listarTodos();
        }

        return livroRepository
                .findByTituloContainingIgnoreCaseOrAutorContainingIgnoreCaseOrCategoriaContainingIgnoreCase(
                        termo, termo, termo
                );
    }

    public Optional<Livro> buscarPorId(Long id) {
        return livroRepository.findById(id);
    }
}