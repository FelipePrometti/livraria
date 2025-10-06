package br.com.fiap.livraria.controller;

import br.com.fiap.livraria.model.Livro;
import br.com.fiap.livraria.service.AutorService;
import br.com.fiap.livraria.service.EditoraService;
import br.com.fiap.livraria.service.LivroService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/livros")
public class LivroController {

    @Autowired
    private LivroService livroService;

    @Autowired
    private AutorService autorService;

    @Autowired
    private EditoraService editoraService;

    @GetMapping
    public String listarLivros(Model model) {
        model.addAttribute("livros", livroService.listarTodos());
        return "livros/lista";
    }

    @GetMapping("/novo")
    public String novoLivroForm(Model model) {
        model.addAttribute("livro", new Livro());
        model.addAttribute("autores", autorService.listarTodos());
        model.addAttribute("editoras", editoraService.listarTodas());
        return "livros/form";
    }

    @PostMapping
    public String salvarLivro(@ModelAttribute Livro livro) {
        livroService.salvar(livro);
        return "redirect:/livros";
    }

    @GetMapping("/editar/{id}")
    public String editarLivroForm(@PathVariable Long id, Model model) {
        livroService.buscarPorId(id).ifPresent(livro -> model.addAttribute("livro", livro));
        model.addAttribute("autores", autorService.listarTodos());
        model.addAttribute("editoras", editoraService.listarTodas());
        return "livros/form";
    }

    @GetMapping("/deletar/{id}")
    public String deletarLivro(@PathVariable Long id) {
        livroService.deletar(id);
        return "redirect:/livros";
    }
}
