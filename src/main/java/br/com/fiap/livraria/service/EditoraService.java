package br.com.fiap.livraria.service;

import br.com.fiap.livraria.model.Editora;
import br.com.fiap.livraria.repository.EditoraRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class EditoraService {

    @Autowired
    private EditoraRepository editoraRepository;

    public List<Editora> listarTodas() {
        return editoraRepository.findAll();
    }

    public Editora salvar(Editora editora) {
        return editoraRepository.save(editora);
    }

    public Optional<Editora> buscarPorId(Long id) {
        return editoraRepository.findById(id);
    }

    public void deletar(Long id) {
        editoraRepository.deleteById(id);
    }
}