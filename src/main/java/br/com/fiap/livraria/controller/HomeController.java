package br.com.fiap.livraria.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    @GetMapping("/")
    public String index() {
        // Retorna uma string com o prefixo "redirect:" para fazer o redirecionamento
        return "redirect:/autores";
    }
}