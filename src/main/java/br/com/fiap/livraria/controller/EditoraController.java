package br.com.fiap.livraria.controller;


import br.com.fiap.livraria.model.Editora;
import br.com.fiap.livraria.service.EditoraService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/editoras")
public class EditoraController {

    @Autowired
    private EditoraService editoraService;

    @GetMapping
    public String listarEditoras(Model model) {
        model.addAttribute("editoras", editoraService.listarTodas());
        return "editoras/lista";
    }

    @GetMapping("/novo")
    public String novaEditoraForm(Model model) {
        model.addAttribute("editora", new Editora());
        return "editoras/form";
    }

    @PostMapping
    public String salvarEditora(@ModelAttribute Editora editora) {
        editoraService.salvar(editora);
        return "redirect:/editoras";
    }

    @GetMapping("/editar/{id}")
    public String editarEditoraForm(@PathVariable Long id, Model model) {
        editoraService.buscarPorId(id).ifPresent(editora -> model.addAttribute("editora", editora));
        return "editoras/form";
    }

    @GetMapping("/deletar/{id}")
    public String deletarEditora(@PathVariable Long id) {
        editoraService.deletar(id);
        return "redirect:/editoras";
    }
}