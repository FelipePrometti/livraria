package br.com.fiap.livraria.controller;

import br.com.fiap.livraria.model.Autor;
import br.com.fiap.livraria.service.AutorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/autores")
public class AutorController {

    @Autowired
    private AutorService autorService;

    @GetMapping
    public String listarAutores(Model model) {
        model.addAttribute("autores", autorService.listarTodos());
        // Retornará a página "autores/lista.html" (que criaremos depois)
        return "autores/lista";
    }

    @GetMapping("/novo")
    public String novoAutorForm(Model model) {
        model.addAttribute("autor", new Autor());
        // Retornará a página "autores/form.html"
        return "autores/form";
    }

    @PostMapping
    public String salvarAutor(@ModelAttribute Autor autor) {
        autorService.salvar(autor);
        return "redirect:/autores";
    }

    @GetMapping("/editar/{id}")
    public String editarAutorForm(@PathVariable Long id, Model model) {
        autorService.buscarPorId(id).ifPresent(autor -> model.addAttribute("autor", autor));
        return "autores/form";
    }

    @GetMapping("/deletar/{id}")
    public String deletarAutor(@PathVariable Long id) {
        autorService.deletar(id);
        return "redirect:/autores";
    }
}
