package br.com.fiap.livraria;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

//http://localhost:8080/livros
//http://localhost:8080/autores
//http://localhost:8080/editoras
//http://localhost:8080/h2-console
@SpringBootApplication
public class LivrariaApplication {

	public static void main(String[] args) {
		SpringApplication.run(LivrariaApplication.class, args);
	}

}
