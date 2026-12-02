package cl.mpaz.usuarios.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// sirve para comprobar que el servicio esta vivo (y para "despertarlo" en Render)
@RestController
public class HealthController {

    @GetMapping({"/", "/health"})
    public String health() {
        return "ms-usuarios OK";
    }
}
